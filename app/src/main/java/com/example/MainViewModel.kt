package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.ScanHistoryEntity
import com.example.data.ScanHistoryRepository
import com.example.ui.theme.ThemeMode
import com.example.util.ContentClassifier
import com.example.util.CustomFieldItem
import com.example.util.CustomOutputFormat
import com.example.util.DecodedBarcode
import com.example.util.GeneratedQrOutput
import com.example.util.QrCategory
import com.example.util.QrEngine
import com.example.util.QrErrorLevel
import com.example.util.QrPayloadBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActiveOverlay {
    NONE,
    HISTORY,
    SETTINGS
}

data class ActiveScanResult(
    val content: String,
    val contentType: String,
    val barcodeFormat: String,
    val timestamp: Long
)

data class QrCustomization(
    val foregroundColor: Int = android.graphics.Color.parseColor("#0F172A"),
    val backgroundColor: Int = android.graphics.Color.WHITE,
    val errorLevel: QrErrorLevel = QrErrorLevel.MEDIUM,
    val useAppLogo: Boolean = false,
    val customLogoBitmap: Bitmap? = null
)

data class MainUiState(
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val activeScanResult: ActiveScanResult? = null,
    val showVerifyDialog: Boolean = false,
    val isScanningPaused: Boolean = false,
    val isDecodingGallery: Boolean = false,
    val selectedCategory: QrCategory = QrCategory.URL,
    val generatorOutput: GeneratedQrOutput? = null,
    val generatorCustomization: QrCustomization = QrCustomization(),
    val generatorError: String? = null,
    val customFields: List<CustomFieldItem> = listOf(
        CustomFieldItem(id = 1L, title = "Name", value = ""),
        CustomFieldItem(id = 2L, title = "Phone", value = "")
    ),
    val nextCustomFieldId: Long = 3L,
    val customOutputFormat: CustomOutputFormat = CustomOutputFormat.STRUCTURED_TEXT,
    val customQrOutput: GeneratedQrOutput? = null,
    val customQrCustomization: QrCustomization = QrCustomization(),
    val customQrError: String? = null,
    val isGenerating: Boolean = false,
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val historyRepo = ScanHistoryRepository(database.scanHistoryDao())
    private val preferences = AppPreferences(application)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val hapticOnScan: StateFlow<Boolean> = preferences.hapticOnScan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val scanHistory: StateFlow<List<ScanHistoryEntity>> = historyRepo.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun setOverlay(overlay: ActiveOverlay) {
        _uiState.update { it.copy(activeOverlay = overlay) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setHapticOnScan(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticOnScan(enabled) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun onBarcodeScanned(decoded: DecodedBarcode) {
        val current = _uiState.value
        if (current.isScanningPaused || current.activeScanResult != null) return

        val type = ContentClassifier.detectType(decoded.content)
        val result = ActiveScanResult(
            content = decoded.content,
            contentType = type.displayName,
            barcodeFormat = decoded.formatName,
            timestamp = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                activeScanResult = result,
                isScanningPaused = true,
                showVerifyDialog = false
            )
        }
        viewModelScope.launch {
            historyRepo.recordScan(
                content = result.content,
                contentType = result.contentType,
                barcodeFormat = result.barcodeFormat
            )
        }
    }

    fun openHistoryItem(item: ScanHistoryEntity) {
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                activeScanResult = ActiveScanResult(
                    content = item.content,
                    contentType = item.contentType,
                    barcodeFormat = item.barcodeFormat,
                    timestamp = item.timestamp
                ),
                isScanningPaused = true,
                showVerifyDialog = false
            )
        }
    }

    fun dismissScanResult() {
        _uiState.update {
            it.copy(
                activeScanResult = null,
                isScanningPaused = false,
                showVerifyDialog = false
            )
        }
    }

    fun openVerifyDialog() {
        _uiState.update { it.copy(showVerifyDialog = true) }
    }

    fun closeVerifyDialog() {
        _uiState.update { it.copy(showVerifyDialog = false) }
    }

    fun scanFromGalleryUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingGallery = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = loadBitmapFromUri(uri)
                        ?: error("Could not read image.")
                    try {
                        QrEngine.decodeFromBitmap(bitmap)
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
            _uiState.update { it.copy(isDecodingGallery = false) }
            result.onSuccess { decoded ->
                if (decoded != null) {
                    val type = ContentClassifier.detectType(decoded.content)
                    val scan = ActiveScanResult(
                        content = decoded.content,
                        contentType = type.displayName,
                        barcodeFormat = decoded.formatName,
                        timestamp = System.currentTimeMillis()
                    )
                    _uiState.update {
                        it.copy(
                            activeScanResult = scan,
                            isScanningPaused = true,
                            showVerifyDialog = false
                        )
                    }
                    historyRepo.recordScan(
                        content = scan.content,
                        contentType = scan.contentType,
                        barcodeFormat = scan.barcodeFormat
                    )
                } else {
                    showMessage("No QR code or barcode found in the selected image.")
                }
            }.onFailure { err ->
                showMessage("Failed to scan image: ${err.message ?: "unsupported format"}")
            }
        }
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }

    private fun loadAppLogoBitmap(): Bitmap? {
        return runCatching {
            BitmapFactory.decodeResource(
                getApplication<Application>().resources,
                R.drawable.ic_qr_foreground_1798130669650
            )
        }.getOrNull()
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepo.deleteScan(id)
            showMessage("Scan record deleted.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.clearAll()
            showMessage("Scan history cleared.")
        }
    }

    // --- QR Generator ---
    fun selectCategory(category: QrCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                generatorError = null
            )
        }
    }

    fun updateGeneratorCustomization(transform: (QrCustomization) -> QrCustomization) {
        _uiState.update { state ->
            val updated = transform(state.generatorCustomization)
            state.copy(generatorCustomization = updated)
        }
        // Live regenerate if an output already exists
        val existingPayload = _uiState.value.generatorOutput?.payload
        if (existingPayload != null) {
            generateQrFromPayload(existingPayload, isCustomScreen = false)
        }
    }

    fun setGeneratorLogoFromUri(uri: Uri, isCustomScreen: Boolean) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { loadBitmapFromUri(uri) }.getOrNull()
            }
            if (bitmap == null) {
                showMessage("Could not load selected logo image.")
                return@launch
            }
            if (isCustomScreen) {
                updateCustomQrCustomization {
                    it.copy(customLogoBitmap = bitmap, useAppLogo = false, errorLevel = QrErrorLevel.HIGH)
                }
            } else {
                updateGeneratorCustomization {
                    it.copy(customLogoBitmap = bitmap, useAppLogo = false, errorLevel = QrErrorLevel.HIGH)
                }
            }
        }
    }

    fun generateQrFromPayload(payload: String, isCustomScreen: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isCustomScreen) it.copy(isGenerating = true, customQrError = null)
                else it.copy(isGenerating = true, generatorError = null)
            }
            val customization = if (isCustomScreen) {
                _uiState.value.customQrCustomization
            } else {
                _uiState.value.generatorCustomization
            }
            val logo = withContext(Dispatchers.IO) {
                when {
                    customization.customLogoBitmap != null -> customization.customLogoBitmap
                    customization.useAppLogo -> loadAppLogoBitmap()
                    else -> null
                }
            }
            val result = withContext(Dispatchers.Default) {
                QrEngine.generateQr(
                    payload = payload,
                    sizePx = 1024,
                    foregroundColor = customization.foregroundColor,
                    backgroundColor = customization.backgroundColor,
                    errorLevel = customization.errorLevel,
                    centerLogo = logo
                )
            }
            result.onSuccess { output ->
                _uiState.update {
                    if (isCustomScreen) {
                        it.copy(customQrOutput = output, isGenerating = false, customQrError = null)
                    } else {
                        it.copy(generatorOutput = output, isGenerating = false, generatorError = null)
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: "Failed to generate QR code."
                _uiState.update {
                    if (isCustomScreen) {
                        it.copy(isGenerating = false, customQrError = msg)
                    } else {
                        it.copy(isGenerating = false, generatorError = msg)
                    }
                }
            }
        }
    }

    fun setGeneratorError(message: String?) {
        _uiState.update { it.copy(generatorError = message) }
    }

    fun clearGeneratorOutput() {
        _uiState.update { it.copy(generatorOutput = null, generatorError = null) }
    }

    // --- Custom QR Generator ---
    fun addCustomField() {
        _uiState.update { state ->
            val next = state.nextCustomFieldId
            state.copy(
                customFields = state.customFields + CustomFieldItem(id = next, title = "", value = ""),
                nextCustomFieldId = next + 1
            )
        }
    }

    fun updateCustomField(id: Long, title: String, value: String) {
        _uiState.update { state ->
            state.copy(
                customFields = state.customFields.map {
                    if (it.id == id) it.copy(title = title, value = value) else it
                },
                customQrError = null
            )
        }
    }

    fun deleteCustomField(id: Long) {
        _uiState.update { state ->
            state.copy(
                customFields = state.customFields.filterNot { it.id == id }
            )
        }
    }

    fun moveCustomField(id: Long, direction: Int) {
        _uiState.update { state ->
            val list = state.customFields.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            val target = idx + direction
            if (idx == -1 || target !in list.indices) return@update state
            val temp = list[idx]
            list[idx] = list[target]
            list[target] = temp
            state.copy(customFields = list)
        }
    }

    fun setCustomOutputFormat(format: CustomOutputFormat) {
        _uiState.update { it.copy(customOutputFormat = format) }
    }

    fun generateCustomQr() {
        val state = _uiState.value
        QrPayloadBuilder.buildCustomQrPayload(state.customFields, state.customOutputFormat)
            .onSuccess { payload ->
                generateQrFromPayload(payload, isCustomScreen = true)
            }
            .onFailure { err ->
                _uiState.update { it.copy(customQrError = err.message) }
            }
    }

    fun updateCustomQrCustomization(transform: (QrCustomization) -> QrCustomization) {
        _uiState.update { state ->
            state.copy(customQrCustomization = transform(state.customQrCustomization))
        }
        val existing = _uiState.value.customQrOutput?.payload
        if (existing != null) {
            generateQrFromPayload(existing, isCustomScreen = true)
        }
    }

    fun clearCustomQrOutput() {
        _uiState.update { it.copy(customQrOutput = null, customQrError = null) }
    }
}
