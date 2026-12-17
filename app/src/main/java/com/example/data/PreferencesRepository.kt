package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.leafPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "leafpdf_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_PAGE_SIZE = stringPreferencesKey("default_page_size")
        val DEFAULT_MARGIN = stringPreferencesKey("default_margin")
        val DEFAULT_QUALITY = intPreferencesKey("default_quality")
        val AUTO_EXPORT = booleanPreferencesKey("auto_export")
    }

    val preferencesFlow: Flow<UserPreferences> = context.leafPrefsDataStore.data.map { prefs ->
        val pageSize = prefs[Keys.DEFAULT_PAGE_SIZE]?.let { name ->
            PdfPageSize.entries.firstOrNull { it.name == name }
        } ?: PdfPageSize.A4

        val margin = prefs[Keys.DEFAULT_MARGIN]?.let { name ->
            PdfMargin.entries.firstOrNull { it.name == name }
        } ?: PdfMargin.COMPACT

        val quality = prefs[Keys.DEFAULT_QUALITY] ?: 85
        val autoExport = prefs[Keys.AUTO_EXPORT] ?: true

        UserPreferences(
            defaultPageSize = pageSize,
            defaultMargin = margin,
            defaultQuality = quality,
            autoExportToDeviceFolders = autoExport
        )
    }

    suspend fun setDefaultPageSize(size: PdfPageSize) {
        context.leafPrefsDataStore.edit { it[Keys.DEFAULT_PAGE_SIZE] = size.name }
    }

    suspend fun setDefaultMargin(margin: PdfMargin) {
        context.leafPrefsDataStore.edit { it[Keys.DEFAULT_MARGIN] = margin.name }
    }

    suspend fun setDefaultQuality(quality: Int) {
        context.leafPrefsDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.coerceIn(40, 100) }
    }

    suspend fun setAutoExport(enabled: Boolean) {
        context.leafPrefsDataStore.edit { it[Keys.AUTO_EXPORT] = enabled }
    }
}
