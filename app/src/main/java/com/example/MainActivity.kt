package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ScanResultDialog
import com.example.ui.components.UrlVerificationDialog
import com.example.ui.screens.CustomQrScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.QRCodeOfflineTheme
import com.example.ui.theme.ThemeMode
import com.example.util.ExportAndShareUtils
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            QRCodeOfflineTheme(themeMode = themeMode) {
                var showSplash by rememberSaveable { mutableStateOf(true) }

                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "splash_transition"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        QRCodeOfflineApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QRCodeOfflineApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.scanHistory.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val hapticOnScan by viewModel.hapticOnScan.collectAsStateWithLifecycle()

    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.activeOverlay) {
            ActiveOverlay.HISTORY -> {
                HistoryScreen(
                    items = history,
                    onBack = { viewModel.setOverlay(ActiveOverlay.NONE) },
                    onSelectItem = { item -> viewModel.openHistoryItem(item) },
                    onDeleteItem = { id -> viewModel.deleteHistoryItem(id) },
                    onClearAll = { viewModel.clearAllHistory() },
                    onNotify = { viewModel.showMessage(it) }
                )
            }

            ActiveOverlay.SETTINGS -> {
                SettingsScreen(
                    themeMode = themeMode,
                    hapticOnScan = hapticOnScan,
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetHapticOnScan = { viewModel.setHapticOnScan(it) },
                    onBack = { viewModel.setOverlay(ActiveOverlay.NONE) },
                    onNotify = { viewModel.showMessage(it) }
                )
            }

            ActiveOverlay.NONE -> {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_qr_foreground_1798130669650),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = stringResource(R.string.app_tagline),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.setOverlay(ActiveOverlay.HISTORY) },
                                    modifier = Modifier.testTag("top_history_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (history.isNotEmpty()) {
                                                Badge {
                                                    Text(
                                                        if (history.size > 99) "99+" else history.size.toString()
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = stringResource(R.string.nav_history)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        ExportAndShareUtils.shareApp(context)
                                            .onFailure { viewModel.showMessage("Unable to open share menu.") }
                                    },
                                    modifier = Modifier.testTag("top_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share App"
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
                                    modifier = Modifier.testTag("top_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = stringResource(R.string.nav_settings)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = pagerState.currentPage == 0,
                                onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                                icon = {
                                    Icon(
                                        imageVector = if (pagerState.currentPage == 0) Icons.Filled.QrCodeScanner else Icons.Outlined.QrCodeScanner,
                                        contentDescription = stringResource(R.string.nav_scanner)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_scanner)) },
                                modifier = Modifier.testTag("nav_scanner_tab")
                            )
                            NavigationBarItem(
                                selected = pagerState.currentPage == 1,
                                onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                                icon = {
                                    Icon(
                                        imageVector = if (pagerState.currentPage == 1) Icons.Filled.QrCode2 else Icons.Outlined.QrCode2,
                                        contentDescription = stringResource(R.string.nav_generator)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_generator)) },
                                modifier = Modifier.testTag("nav_generator_tab")
                            )
                            NavigationBarItem(
                                selected = pagerState.currentPage == 2,
                                onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                                icon = {
                                    Icon(
                                        imageVector = if (pagerState.currentPage == 2) Icons.Filled.Tune else Icons.Outlined.Tune,
                                        contentDescription = stringResource(R.string.nav_custom_qr)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_custom_qr)) },
                                modifier = Modifier.testTag("nav_custom_qr_tab")
                            )
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) { page ->
                        when (page) {
                            0 -> ScannerScreen(
                                isScanningPaused = uiState.isScanningPaused || uiState.activeScanResult != null,
                                isDecodingGallery = uiState.isDecodingGallery,
                                hapticOnScan = hapticOnScan,
                                isActivePage = pagerState.currentPage == 0 && uiState.activeOverlay == ActiveOverlay.NONE,
                                onBarcodeScanned = { viewModel.onBarcodeScanned(it) },
                                onGalleryImageSelected = { viewModel.scanFromGalleryUri(it) },
                                onNotify = { viewModel.showMessage(it) }
                            )

                            1 -> GeneratorScreen(
                                selectedCategory = uiState.selectedCategory,
                                output = uiState.generatorOutput,
                                customization = uiState.generatorCustomization,
                                errorMessage = uiState.generatorError,
                                onSelectCategory = { viewModel.selectCategory(it) },
                                onGeneratePayload = { payload ->
                                    viewModel.generateQrFromPayload(payload, isCustomScreen = false)
                                },
                                onError = { viewModel.setGeneratorError(it) },
                                onClearOutput = { viewModel.clearGeneratorOutput() },
                                onCustomizationChange = { viewModel.updateGeneratorCustomization(it) },
                                onPickCustomLogo = { uri ->
                                    viewModel.setGeneratorLogoFromUri(uri, isCustomScreen = false)
                                },
                                onNotify = { viewModel.showMessage(it) }
                            )

                            2 -> CustomQrScreen(
                                fields = uiState.customFields,
                                outputFormat = uiState.customOutputFormat,
                                output = uiState.customQrOutput,
                                customization = uiState.customQrCustomization,
                                errorMessage = uiState.customQrError,
                                onAddField = { viewModel.addCustomField() },
                                onUpdateField = { id, t, v -> viewModel.updateCustomField(id, t, v) },
                                onDeleteField = { id -> viewModel.deleteCustomField(id) },
                                onMoveField = { id, dir -> viewModel.moveCustomField(id, dir) },
                                onSelectFormat = { viewModel.setCustomOutputFormat(it) },
                                onGenerate = { viewModel.generateCustomQr() },
                                onClearOutput = { viewModel.clearCustomQrOutput() },
                                onCustomizationChange = { viewModel.updateCustomQrCustomization(it) },
                                onPickCustomLogo = { uri ->
                                    viewModel.setGeneratorLogoFromUri(uri, isCustomScreen = true)
                                },
                                onNotify = { viewModel.showMessage(it) }
                            )
                        }
                    }
                }
            }
        }

        // Scan Result Dialog (shown on live scan, gallery scan, or history click)
        val activeResult = uiState.activeScanResult
        if (activeResult != null && !uiState.showVerifyDialog) {
            ScanResultDialog(
                result = activeResult,
                onCheckAndVerify = { viewModel.openVerifyDialog() },
                onScanAgain = { viewModel.dismissScanResult() },
                onNotify = { viewModel.showMessage(it) }
            )
        }

        // Offline URL Check & Verify Confirmation Dialog
        if (activeResult != null && uiState.showVerifyDialog) {
            UrlVerificationDialog(
                content = activeResult.content,
                isDarkTheme = isDarkTheme,
                onDismiss = { viewModel.closeVerifyDialog() },
                onOpenConfirmed = { url ->
                    viewModel.closeVerifyDialog()
                    ExportAndShareUtils.openExternalUrl(context, url)
                        .onFailure { viewModel.showMessage("No browser app found to open this link.") }
                }
            )
        }

        // Shared Snackbar host across main tabs, History, and Settings
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (uiState.activeOverlay == ActiveOverlay.NONE) 88.dp else 16.dp,
                    start = 12.dp,
                    end = 12.dp
                )
        )
    }
}
