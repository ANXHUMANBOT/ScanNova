package com.rebelroot.docscannerpro.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scanovaSettingsDataStore by preferencesDataStore(name = "scanova_settings")

object OcrLanguages {
    const val ENGLISH = "eng"
    const val HINDI = "hin"
    const val ENGLISH_AND_HINDI = "eng+hin"

    val all = listOf(ENGLISH, HINDI, ENGLISH_AND_HINDI)

    fun label(language: String): String = when (language) {
        HINDI -> "Hindi"
        ENGLISH_AND_HINDI -> "English+Hindi"
        else -> "English"
    }

    fun isAllowed(language: String): Boolean = language in all
}

class AppSettings(private val context: Context) {
    private val ocrLanguageKey = stringPreferencesKey("ocr_language")

    val ocrLanguage: Flow<String> = context.scanovaSettingsDataStore.data.map { preferences ->
        val saved = preferences[ocrLanguageKey] ?: OcrLanguages.ENGLISH
        if (OcrLanguages.isAllowed(saved)) saved else OcrLanguages.ENGLISH
    }

    suspend fun setOcrLanguage(language: String) {
        val safeLanguage = if (OcrLanguages.isAllowed(language)) language else OcrLanguages.ENGLISH
        context.scanovaSettingsDataStore.edit { preferences ->
            preferences[ocrLanguageKey] = safeLanguage
        }
    }
}
