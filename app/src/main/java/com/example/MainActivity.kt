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
    val weakAyahKeys by viewModel.weakAyahKeys.collectAsStateWithLifecycle()
    val wirdGoals by viewModel.wirdGoals.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyStats.collectAsStateWithLifecycle()

    val hideBottomBar = (currentTab == AppTab.MUSHAF && mushafState.fullScreenReading) ||
        (currentTab == AppTab.LIBRARY && libraryState.activePdfUri != null)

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
                    weakAyahKeys = weakAyahKeys,
                    onToggleFullScreen = viewModel::toggleFullScreenReading,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onToggleTajweed = viewModel::toggleTajweed,
                    onCycleFontScale = {
                        val next = when {
                            userPrefs.fontScale < 1.02f -> 1.12f
                            userPrefs.fontScale < 1.18f -> 1.24f
                            else -> 0.92f
                        }
                        viewModel.setFontScale(next)
                    },
                    onPageChange = { p -> viewModel.loadMushafPage(p) },
                    onWordTap = viewModel::onWordTapped,
                    onAyahTap = viewModel::openAyahActions,
                    onShowOverflowSheet = viewModel::setShowOverflowSheet,
                    onShowQuickReviewSheet = viewModel::setShowQuickReviewSheet,
                    onOpenIndex = { viewModel.setShowIndexSheet(!mushafState.showIndexSheet) },
                    onOpenRiwayahPicker = { viewModel.setShowRiwayahSheet(!mushafState.showRiwayahSheet) },
                    onSelectReciter = viewModel::selectReciter,
                    onDismissWordMeaning = viewModel::dismissWordMeaning,
                    onDismissAyahActions = viewModel::dismissAyahActions,
                    onOpenMutashabihat = viewModel::openMutashabihat,
                    onDismissMutashabihat = viewModel::dismissMutashabihat,
                    onOpenMutashabihatDictionary = { viewModel.setShowMutashabihatDictionary(true) },
                    onDismissMutashabihatDictionary = { viewModel.setShowMutashabihatDictionary(false) },
                    onSearchMutashabihatDictionary = viewModel::searchMutashabihatDictionary,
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
                    onStartVoiceAutoJump = { viewModel.startVoiceAutoJump(fromMushaf = true) },
                    onClearToast = viewModel::clearStatusToast
                )

                AppTab.RECITATION -> RecitationScreen(
                    uiState = recitationState,
                    speechState = speechState,
                    errors = recitationErrors,
                    onSelectPage = { p -> viewModel.loadRecitationPage(p) },
                    onStartMistakesReview = viewModel::loadMistakesReviewSession,
                    onToggleAutoJump = viewModel::toggleAutoJumpMode,
                    onStartVoiceAutoJump = { viewModel.startVoiceAutoJump(fromMushaf = false) },
                    onToggleHideAyahs = viewModel::toggleHideAyahs,
                    onPeekAyah = viewModel::setPeekAyah,
                    onToggleVoiceRecitation = viewModel::toggleVoiceRecitation,
                    onSimulateNextWord = viewModel::simulateNextWord,
                    onToggleFirstLetterHint = viewModel::toggleFirstLetterHint,
                    onRevealHint = viewModel::revealHintWord,
                    onManualCheckText = viewModel::processPartialTranscript,
                    onDismissMutashabihaAlert = viewModel::dismissMutashabihaAlert,
                    onShowMistakesReport = viewModel::setShowMistakesReport,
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
                    totalMutashabihatPhrases = mushafState.mutashabihatTotalCount,
                    onOpenExternalBook = viewModel::openExternalHttpsBook,
                    onOpenPdf = viewModel::openPdfDocument,
                    onClosePdf = viewModel::closePdfDocument,
                    onClearMessage = viewModel::clearLibraryMessage
                )
            }
        }
    }
}
