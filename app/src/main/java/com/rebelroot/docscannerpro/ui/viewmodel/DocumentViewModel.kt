package com.rebelroot.docscannerpro.ui.viewmodel
import android.app.Application
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rebelroot.docscannerpro.core.cv.FileStorageManager
import com.rebelroot.docscannerpro.core.database.AppDatabase
import com.rebelroot.docscannerpro.core.database.DocumentRepository
import com.rebelroot.docscannerpro.core.export.DocxExporter
import com.rebelroot.docscannerpro.core.export.PdfExportConfig
import com.rebelroot.docscannerpro.core.export.PdfExporter
import com.rebelroot.docscannerpro.core.export.PdfPageSize
import com.rebelroot.docscannerpro.core.export.PdfQuality
import com.rebelroot.docscannerpro.core.export.TextExporter
import com.rebelroot.docscannerpro.core.model.ChecklistItem
import com.rebelroot.docscannerpro.core.model.Document
import com.rebelroot.docscannerpro.core.model.DocumentNote
import com.rebelroot.docscannerpro.core.model.DocumentPage
import com.rebelroot.docscannerpro.core.model.DocumentType
import com.rebelroot.docscannerpro.core.model.StructuredReceipt
import com.rebelroot.docscannerpro.core.ocr.DocumentUnderstanding
import com.rebelroot.docscannerpro.core.ocr.OcrEngineProvider
import com.rebelroot.docscannerpro.core.security.VaultManager
import com.rebelroot.docscannerpro.core.AppSettings
import com.rebelroot.docscannerpro.core.OcrLanguages
import com.rebelroot.docscannerpro.core.model.Folder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
enum class CategoryFilter {
    ALL,
    DOCUMENTS,
    RECEIPTS,
    ID_CARDS,
    BOOKS,
    FAVORITES,
    VAULT
}
private data class SearchFilters(
    val query: String,
    val matches: List<Document>,
    val category: CategoryFilter,
    val folderId: String?
)
class DocumentViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DocumentRepository(AppDatabase.getInstance(application))
    private val storageManager = FileStorageManager(application)
    private val pdfExporter = PdfExporter(application)
    private val docxExporter = DocxExporter()
    private val textExporter = TextExporter()
    private val ocrEngine = OcrEngineProvider.get(application)
    private val appSettings = AppSettings(application)
    private val ocrJobs = mutableMapOf<String, kotlinx.coroutines.Job>()
    private var searchJob: Job? = null
    val vaultManager = VaultManager(application)
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow(CategoryFilter.ALL)
    val selectedFolderId = MutableStateFlow<String?>(null)
    val folders = repository.getAllFolders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val searchResults = MutableStateFlow<List<Document>>(emptyList())
    val ocrLanguage = appSettings.ocrLanguage.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        OcrLanguages.ENGLISH
    )
    val isExporting = MutableStateFlow(false)
    val exportProgress = MutableStateFlow(0f)
    val lastExportedUri = MutableStateFlow<Uri?>(null)
    val storageBytes = MutableStateFlow(0L)
    private val rawPublicDocs = repository.getPublicDocuments()
    private val rawVaultDocs = repository.getVaultDocuments()
    val allNotes = repository.getAllNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val documents: StateFlow<List<Document>> = combine(
        combine(rawPublicDocs, rawVaultDocs, vaultManager.isUnlocked) { pubDocs, vDocs, unlocked ->
            pubDocs to if (unlocked) vDocs else emptyList()
        },
        combine(searchQuery, searchResults, selectedCategory, selectedFolderId) { query, matches, cat, folderId ->
            SearchFilters(query, matches, cat, folderId)
        }
    ) { source, filters ->
        val sourceList = if (filters.category == CategoryFilter.VAULT) {
            source.second
        } else {
            source.first
        }
        var filtered = when (filters.category) {
            CategoryFilter.ALL -> sourceList
            CategoryFilter.DOCUMENTS -> sourceList.filter { it.type == DocumentType.DOCUMENT || it.type == DocumentType.WHITEBOARD }
            CategoryFilter.RECEIPTS -> sourceList.filter { it.type == DocumentType.RECEIPT }
            CategoryFilter.ID_CARDS -> sourceList.filter { it.type == DocumentType.ID_CARD || it.type == DocumentType.BUSINESS_CARD }
            CategoryFilter.BOOKS -> sourceList.filter { it.type == DocumentType.BOOK }
            CategoryFilter.FAVORITES -> sourceList.filter { it.isFavorite }
            CategoryFilter.VAULT -> sourceList
        }
        if (filters.query.isNotBlank()) {
            val matchIds = filters.matches.map { it.id }.toSet()
            filtered = filtered.filter { it.id in matchIds }
        }
        if (filters.folderId != null) {
            filtered = filtered.filter { it.folderId == filters.folderId }
        }
        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val currentDocument = MutableStateFlow<Document?>(null)
    val currentPages = MutableStateFlow<List<DocumentPage>>(emptyList())
    init {
        refreshStorageUsage()
    }
    fun setCategory(category: CategoryFilter) {
        selectedCategory.value = category
    }
    fun setSearchQuery(query: String) {
        searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            searchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(200)
            val matches = repository.searchDocumentsAndPages(query.trim())
            searchResults.value = matches
        }
    }
    fun setOcrLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            appSettings.setOcrLanguage(language)
        }
    }
    fun setFolderFilter(folderId: String?) {
        selectedFolderId.value = folderId
    }
    fun createFolder(name: String, colorHex: String = "#0284C7", iconName: String = "folder") {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertFolder(
                Folder(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    colorHex = colorHex,
                    iconName = iconName
                )
            )
        }
    }
    fun createFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) { repository.insertFolder(folder) }
    }
    fun updateFolder(folder: Folder) {
        viewModelScope.launch(Dispatchers.IO) { repository.updateFolder(folder) }
    }
    fun updateFolder(documentId: String, folderId: String?) {
        viewModelScope.launch(Dispatchers.IO) { repository.updateFolder(documentId, folderId) }
    }
    fun deleteFolder(folderId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteFolder(folderId) }
        if (selectedFolderId.value == folderId) selectedFolderId.value = null
    }
    fun assignFolder(documentId: String, folderId: String?) {
        viewModelScope.launch(Dispatchers.IO) { repository.assignFolder(documentId, folderId) }
    }
    fun updateTags(documentId: String, tags: List<String>) {
        viewModelScope.launch(Dispatchers.IO) { repository.updateDocumentTags(documentId, tags) }
    }
    fun clearFolderAssignments(folderId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.clearFolderAssignments(folderId) }
    }
    fun loadDocument(docId: String) {
        viewModelScope.launch {
            val doc = repository.getDocument(docId)
            val pages = repository.getPagesList(docId)
            currentDocument.value = doc
            currentPages.value = pages
            schedulePendingOcr(docId, doc?.type ?: DocumentType.DOCUMENT, pages)
        }
    }

    /**
     * Pages saved by the scanner start without OCR (saving must be instant).
     * Recognize the missing text in the background and publish each result as
     * it lands, so the document opens immediately and text appears shortly after.
     */
    private fun schedulePendingOcr(docId: String, docType: DocumentType, pages: List<DocumentPage>) {
        val pending = pages.filter { it.ocrText.isNullOrBlank() }
        if (pending.isEmpty()) return
        ocrJobs.remove(docId)?.cancel()
        ocrJobs[docId] = viewModelScope.launch {
            val language = appSettings.ocrLanguage.first()
            for (page in pending) {
                val bitmap = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(page.processedPath)
                } ?: continue
                val result = try {
                    ocrEngine.recognizeText(bitmap, language)
                } catch (_: Throwable) {
                    bitmap.recycle()
                    continue
                }
                bitmap.recycle()
                val structuredJson = when (docType) {
                    DocumentType.RECEIPT -> {
                        val r = DocumentUnderstanding.extractReceipt(result.fullText)
                        org.json.JSONObject().apply {
                            put("merchant", r.merchant)
                            put("total", r.total)
                            put("date", r.date)
                        }.toString()
                    }
                    DocumentType.BUSINESS_CARD -> {
                        val c = DocumentUnderstanding.extractContact(result.fullText)
                        org.json.JSONObject().apply {
                            put("name", c.name)
                            put("company", c.company)
                            put("phone", c.phone)
                            put("email", c.email)
                        }.toString()
                    }
                    else -> null
                }
                val updated = page.copy(
                    ocrText = result.fullText,
                    ocrConfidence = result.confidence,
                    structuredJson = structuredJson ?: page.structuredJson
                )
                repository.updatePage(updated)
                if (currentDocument.value?.id == docId) {
                    currentPages.value = currentPages.value.map { if (it.id == page.id) updated else it }
                }
            }
        }
    }
    fun updateTitle(docId: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateDocumentTitle(docId, newTitle.trim())
            currentDocument.value = currentDocument.value?.copy(title = newTitle.trim())
        }
    }
    fun toggleFavorite(doc: Document) {
        viewModelScope.launch {
            repository.toggleFavorite(doc.id, doc.isFavorite)
            if (currentDocument.value?.id == doc.id) {
                currentDocument.value = currentDocument.value?.copy(isFavorite = !doc.isFavorite)
            }
        }
    }
    fun togglePinned(doc: Document) {
        viewModelScope.launch {
            repository.togglePinned(doc.id, doc.isPinned)
            if (currentDocument.value?.id == doc.id) {
                currentDocument.value = currentDocument.value?.copy(isPinned = !doc.isPinned)
            }
        }
    }
    fun toggleVault(doc: Document) {
        viewModelScope.launch {
            repository.toggleVault(doc.id, doc.isVaultLocked)
            if (currentDocument.value?.id == doc.id) {
                currentDocument.value = currentDocument.value?.copy(isVaultLocked = !doc.isVaultLocked)
            }
        }
    }
    fun deleteDocument(docId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
            storageManager.deleteDocumentFiles(docId)
            refreshStorageUsage()
            onDeleted()
        }
    }
    fun deletePage(pageId: String) {
        val docId = currentDocument.value?.id ?: return
        viewModelScope.launch {
            repository.deletePage(pageId, docId)
            loadDocument(docId)
        }
    }
    fun updatePageOcr(pageId: String, newText: String) {
        val page = currentPages.value.find { it.id == pageId } ?: return
        val updated = page.copy(ocrText = newText)
        viewModelScope.launch {
            repository.updatePage(updated)
            currentPages.value = currentPages.value.map { if (it.id == pageId) updated else it }
        }
    }
    fun rerunPageOcr(pageId: String) {
        val page = currentPages.value.find { it.id == pageId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = BitmapFactory.decodeFile(page.processedPath) ?: return@launch
            try {
                val language = appSettings.ocrLanguage.first()
                val result = ocrEngine.recognizeText(bitmap, language)
                val updated = page.copy(
                    ocrText = result.fullText,
                    ocrConfidence = result.confidence
                )
                repository.updatePage(updated)
                withContext(Dispatchers.Main) {
                    currentPages.value = currentPages.value.map {
                        if (it.id == pageId) updated else it
                    }
                }
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }
    fun exportPdf(
        pageSize: PdfPageSize = PdfPageSize.A4,
        isSearchable: Boolean = true,
        quality: PdfQuality = PdfQuality.HIGH,
        onReady: (uri: Uri, file: File) -> Unit
    ) {
        val doc = currentDocument.value ?: return
        val pages = currentPages.value
        if (pages.isEmpty()) return
        isExporting.value = true
        exportProgress.value = 0f
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = doc.title.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val outFile = storageManager.getExportFile("${sanitizedName}.pdf")
            pdfExporter.exportToPdf(
                pages = pages,
                outputFile = outFile,
                config = PdfExportConfig(
                    pageSize = pageSize,
                    isSearchable = isSearchable,
                    quality = quality
                ),
                onProgress = { cur, tot ->
                    exportProgress.value = cur.toFloat() / tot.toFloat()
                }
            )
            val uri = storageManager.getUriForFile(outFile)
            lastExportedUri.value = uri
            withContext(Dispatchers.Main) {
                isExporting.value = false
                refreshStorageUsage()
                onReady(uri, outFile)
            }
        }
    }
    fun exportDocx(onReady: (uri: Uri, file: File) -> Unit) {
        val doc = currentDocument.value ?: return
        val pages = currentPages.value
        if (pages.isEmpty()) return
        isExporting.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = doc.title.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val outFile = storageManager.getExportFile("${sanitizedName}.docx")
            docxExporter.exportToDocx(doc.title, pages, outFile)
            val uri = storageManager.getUriForFile(outFile)
            withContext(Dispatchers.Main) {
                isExporting.value = false
                refreshStorageUsage()
                onReady(uri, outFile)
            }
        }
    }
    fun exportMarkdown(onReady: (uri: Uri, file: File) -> Unit) {
        val doc = currentDocument.value ?: return
        val pages = currentPages.value
        isExporting.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = doc.title.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val outFile = storageManager.getExportFile("${sanitizedName}.md")
            textExporter.exportToMarkdown(doc, pages, emptyList(), outFile)
            val uri = storageManager.getUriForFile(outFile)
            withContext(Dispatchers.Main) {
                isExporting.value = false
                refreshStorageUsage()
                onReady(uri, outFile)
            }
        }
    }
    fun exportPlainText(onReady: (uri: Uri, file: File) -> Unit) {
        val doc = currentDocument.value ?: return
        val pages = currentPages.value
        isExporting.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = doc.title.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val outFile = storageManager.getExportFile("${sanitizedName}.txt")
            textExporter.exportToPlainText(pages, outFile)
            val uri = storageManager.getUriForFile(outFile)
            withContext(Dispatchers.Main) {
                isExporting.value = false
                refreshStorageUsage()
                onReady(uri, outFile)
            }
        }
    }
    fun exportReceiptCsv(receipt: StructuredReceipt, onReady: (uri: Uri, file: File) -> Unit) {
        val doc = currentDocument.value ?: return
        isExporting.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val sanitizedName = doc.title.replace(Regex("[^a-zA-Z0-9_.-]"), "_")
            val outFile = storageManager.getExportFile("${sanitizedName}.csv")
            textExporter.exportReceiptToCsv(receipt, outFile)
            val uri = storageManager.getUriForFile(outFile)
            withContext(Dispatchers.Main) {
                isExporting.value = false
                refreshStorageUsage()
                onReady(uri, outFile)
            }
        }
    }
    fun saveNote(
        id: String? = null,
        title: String,
        content: String,
        isChecklist: Boolean = false,
        checklistItems: List<ChecklistItem> = emptyList(),
        tags: List<String> = emptyList(),
        documentId: String? = null
    ) {
        if (title.isBlank() && content.isBlank()) return
        val note = DocumentNote(
            id = id ?: UUID.randomUUID().toString(),
            documentId = documentId,
            title = if (title.isBlank()) "Untitled Note" else title,
            content = content,
            isChecklist = isChecklist,
            checklistItems = checklistItems,
            tags = tags
        )
        viewModelScope.launch {
            repository.insertNote(note)
        }
    }
    fun deleteNote(id: String) {
        viewModelScope.launch {
            repository.deleteNote(id)
        }
    }
    fun refreshStorageUsage() {
        viewModelScope.launch {
            storageBytes.value = storageManager.calculateStorageUsage()
        }
    }
    fun clearCache() {
        viewModelScope.launch {
            storageManager.clearExports()
            refreshStorageUsage()
        }
    }
}
