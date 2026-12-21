package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MushafScreen
import com.example.ui.screens.RecitationScreen
import com.example.ui.screens.WirdScreen
import com.example.ui.theme.WahyTarteelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()

            WahyTarteelTheme(darkTheme = userPrefs.darkMode) {
                WahyTarteelAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun WahyTarteelAppRoot(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val mushafState by viewModel.mushafState.collectAsStateWithLifecycle()
    val recitationState by viewModel.recitationState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val reflections by viewModel.reflections.collectAsStateWithLifecycle()
    val recitationErrors by viewModel.recitationErrors.collectAsStateWithLifecycle()
    val wirdGoals by viewModel.wirdGoals.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyStats.collectAsStateWithLifecycle()
    val downloadedItems by viewModel.downloadedItems.collectAsStateWithLifecycle()

    val hideBottomBar = (currentTab == AppTab.MUSHAF && mushafState.fullScreenReading) ||
        (currentTab == AppTab.LIBRARY && (libraryState.activeWebUrl != null || libraryState.activePdfUri != null))

    // Return to Mushaf tab when pressing back on other primary tabs
    BackHandler(enabled = currentTab != AppTab.MUSHAF && !hideBottomBar) {
        viewModel.selectTab(AppTab.MUSHAF)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            AnimatedVisibility(
                visible = !hideBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val icon = when (tab) {
                            AppTab.MUSHAF -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
                            AppTab.RECITATION -> if (selected) Icons.Filled.Mic else Icons.Outlined.Mic
                            AppTab.WIRD -> if (selected) Icons.Filled.CalendarToday else Icons.Outlined.CalendarToday
                            AppTab.LIBRARY -> if (selected) Icons.AutoMirrored.Filled.LibraryBooks else Icons.AutoMirrored.Outlined.LibraryBooks
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = stringResource(tab.labelRes)) },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.MUSHAF -> MushafScreen(
                    uiState = mushafState,
                    userPrefs = userPrefs,
                    audioState = audioState,
                    bookmarks = bookmarks,
                    reflections = reflections,
                    onToggleFullScreen = viewModel::toggleFullScreenReading,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onToggleTajweed = viewModel::toggleTajweed,
                    onCycleFontScale = {
                        val next = when {
                            userPrefs.fontScale < 1.05f -> 1.15f
                            userPrefs.fontScale < 1.25f -> 1.3f
                            else -> 0.92f
                        }
                        viewModel.setFontScale(next)
                    },
                    onPageChange = viewModel::loadMushafPage,
                    onWordTap = viewModel::onWordTapped,
                    onAyahTap = viewModel::openAyahActions,
                    onOpenMindMap = viewModel::openSurahMindMap,
                    onOpenIndex = { viewModel.setShowIndexSheet(!mushafState.showIndexSheet) },
                    onOpenRiwayahPicker = { viewModel.setShowRiwayahSheet(!mushafState.showRiwayahSheet) },
                    onDismissWordMeaning = viewModel::dismissWordMeaning,
                    onDismissAyahActions = viewModel::dismissAyahActions,
                    onDismissMindMap = viewModel::dismissMindMap,
                    onOpenMutashabihat = viewModel::openMutashabihat,
                    onDismissMutashabihat = viewModel::dismissMutashabihat,
                    onOpenMutashabihatDictionary = { viewModel.setShowMutashabihatDictionary(true) },
                    onDismissMutashabihatDictionary = { viewModel.setShowMutashabihatDictionary(false) },
                    onOpenTafsir = { ayah -> viewModel.openTafsir(ayah) },
                    onOpenTafsirWithBook = viewModel::openTafsir,
                    onDismissTafsir = viewModel::dismissTafsir,
                    onOpenReflection = viewModel::openReflectionDialog,
                    onDismissReflection = viewModel::dismissReflectionDialog,
                    onSaveReflection = viewModel::saveReflection,
                    onSaveLastRead = viewModel::saveLastReadBookmark,
                    onAddBookmark = viewModel::addBookmark,
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onDeleteReflection = viewModel::deleteReflection,
                    onOpenShare = viewModel::openShareDialog,
                    onDismissShare = viewModel::dismissShareDialog,
                    onShareText = viewModel::shareAyahAsText,
                    onPlayAyah = viewModel::playAyah,
                    onOpenRepeatDialog = viewModel::openRepeatRangeDialog,
                    onDismissRepeatDialog = viewModel::dismissRepeatRangeDialog,
                    onToggleAudioPause = viewModel::toggleAudioPause,
                    onStopAudio = viewModel::stopAudio,
                    onSelectRiwayah = viewModel::selectRiwayah,
                    onSelectSurah = viewModel::navigateToSurah,
                    onSelectJuz = viewModel::navigateToJuz,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onVoiceSearchStart = viewModel::startVoiceSearch,
                    onClearToast = viewModel::clearStatusToast
                )

                AppTab.RECITATION -> RecitationScreen(
                    uiState = recitationState,
                    speechState = speechState,
                    userPrefs = userPrefs,
                    errors = recitationErrors,
                    onSelectPage = viewModel::loadRecitationPage,
                    onToggleHideAyahs = viewModel::toggleHideAyahs,
                    onPeekAyah = viewModel::setPeekAyah,
                    onToggleVoiceRecitation = viewModel::toggleVoiceRecitation,
                    onSimulateNextWord = viewModel::simulateNextWord,
                    onRevealHint = viewModel::revealHintWord,
                    onManualCheckText = viewModel::processSpokenTranscript,
                    onDismissMutashabihaAlert = viewModel::dismissMutashabihaAlert,
                    onShowMistakesReport = viewModel::setShowMistakesReport,
                    onShowSttSettings = viewModel::setShowSttSettings,
                    onSetSttMode = viewModel::setSttMode,
                    onSaveGroqKey = viewModel::saveGroqApiKey,
                    onStartDrill = viewModel::startDrillFromMistake,
                    onResolveMistake = viewModel::resolveMistake,
                    onClearMistakes = viewModel::clearAllMistakes
                )

                AppTab.WIRD -> WirdScreen(
                    goals = wirdGoals,
                    dailyStats = dailyStats,
                    reflections = reflections,
                    onUpdateGoal = viewModel::updateWirdGoal,
                    onStartRecitation = { viewModel.selectTab(AppTab.RECITATION) }
                )

                AppTab.LIBRARY -> LibraryScreen(
                    uiState = libraryState,
                    downloadedItems = downloadedItems,
                    onDownloadItem = viewModel::startDownloadItem,
                    onDeleteDownload = viewModel::deleteDownloadItem,
                    onOpenShamela = viewModel::openShamelaBrowser,
                    onCloseShamela = viewModel::closeShamelaBrowser,
                    onOpenPdf = viewModel::openPdfDocument,
                    onClosePdf = viewModel::closePdfDocument,
                    onClearMessage = viewModel::clearLibraryMessage
                )
            }
        }
    }
}
