package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRecitationPlayer
import com.example.audio.MissedWordEvent
import com.example.audio.RealTimeRecitationTracker
import com.example.audio.SpeechEngineState
import com.example.audio.SpeechRecitationEngine
import com.example.data.AppDatabase
import com.example.data.AppTab
import com.example.data.AssetDatabaseHelper
import com.example.data.AudioReciter
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.DailyStatEntity
import com.example.data.DownloadedItemEntity
import com.example.data.IndexedMutashabihaEntry
import com.example.data.MutashabihatRepository
import com.example.data.PageLoadState
import com.example.data.PreferencesManager
import com.example.data.QalunAyahMapper
import com.example.data.QuranCatalogData
import com.example.data.QuranRepository
import com.example.data.RecitationErrorEntity
import com.example.data.RecitationWordState
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.SafeUrls
import com.example.data.TafsirBook
import com.example.data.TafsirLookupResult
import com.example.data.UserPrefs
import com.example.data.WirdGoalEntity
import com.example.data.WordMeaning
import com.example.data.toEasternArabicDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class MushafUiState(
    val currentPage: Int = 1,
    val pageLoadState: PageLoadState = PageLoadState.Loading,
    val mutashabihatAyahKeys: Set<String> = emptySet(),
    val highlightedAyahKey: String? = null,
    val autoJumpListening: Boolean = false,
    val fullScreenReading: Boolean = false,
    val showOverflowSheet: Boolean = false,
    val showQuickReviewSheet: Boolean = false,
    val selectedWordMeaning: WordMeaning? = null,
    val selectedAyahForActions: AyahItem? = null,
    val activeMutashabihat: Pair<AyahItem, List<IndexedMutashabihaEntry>>? = null,
    val showMutashabihatDictionary: Boolean = false,
    val mutashabihatTotalCount: Int = 0,
    val mutashabihatDictResults: List<IndexedMutashabihaEntry> = emptyList(),
    val mutashabihatDictLoading: Boolean = false,
    val activeTafsirAyah: AyahItem? = null,
    val activeTafsirResult: TafsirLookupResult? = null,
    val activeTafsirLoading: Boolean = false,
    val activeReflectionAyah: AyahItem? = null,
    val activeShareAyah: AyahItem? = null,
    val showIndexSheet: Boolean = false,
    val showRiwayahSheet: Boolean = false,
    val showRepeatRangeDialog: AyahItem? = null,
    val searchQuery: String = "",
    val searchResults: List<AyahItem> = emptyList(),
    val statusToast: String? = null
)

data class RecitationUiState(
    val selectedPage: Int = 1,
    val ayahs: List<AyahItem> = emptyList(),
    val words: List<RecitationWordState> = emptyList(),
    val cursorIndex: Int = 0,
    val hideAyahs: Boolean = true,
    val peekAyahNumber: Int? = null,
    val firstLetterHintIndex: Int? = null,
    val correctFirstTryCount: Int = 0,
    val mistakesCount: Int = 0,
    val hintsCount: Int = 0,
    val sessionCompleted: Boolean = false,
    val activeMutashabihaAlert: IndexedMutashabihaEntry? = null,
    val lastSpokenFeedback: String = "",
    val drillModeActive: Boolean = false,
    val reviewMistakesMode: Boolean = false,
    val autoJumpEnabled: Boolean = false,
    val showMistakesReport: Boolean = false,
    val hapticPulseId: Int = 0,
    val hapticErrorPulseId: Int = 0
)

data class LibraryUiState(
    val activePdfUri: Uri? = null,
    val activePdfTitle: String? = null,
    val libraryMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val assetDb = AssetDatabaseHelper.getInstance(application)
    private val mutashabihatRepo = MutashabihatRepository(application, assetDb)
    private val repository = QuranRepository(db, assetDb, mutashabihatRepo)
    private val prefsManager = PreferencesManager(application)
    private val audioPlayer = AudioRecitationPlayer()
    private val speechEngine = SpeechRecitationEngine(application)

    private val matcherMutex = Mutex()
    private var recitationTracker: RealTimeRecitationTracker = RealTimeRecitationTracker(emptyList())

    val userPrefs: StateFlow<UserPrefs> = prefsManager.userPrefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPrefs()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val reflections: StateFlow<List<ReflectionEntity>> = repository.reflections.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recitationErrors: StateFlow<List<RecitationErrorEntity>> = repository.recitationErrors.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val weakAyahKeys: StateFlow<Set<String>> = recitationErrors
        .map { list ->
            list.filter { !it.resolved }
                .map { "${it.surahNumber}:${it.ayahNumber}" }
                .toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val wirdGoals: StateFlow<List<WirdGoalEntity>> = repository.wirdGoals.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val dailyStats: StateFlow<List<DailyStatEntity>> = repository.dailyStats.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val downloadedItems: StateFlow<List<DownloadedItemEntity>> = repository.downloadedItems.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val speechState: StateFlow<SpeechEngineState> = speechEngine.state

    private val _currentTab = MutableStateFlow(AppTab.MUSHAF)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _mushafState = MutableStateFlow(MushafUiState())
    val mushafState: StateFlow<MushafUiState> = _mushafState.asStateFlow()

    private val _recitationState = MutableStateFlow(RecitationUiState())
    val recitationState: StateFlow<RecitationUiState> = _recitationState.asStateFlow()

    private val _libraryState = MutableStateFlow(LibraryUiState())
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialData()
            val totalPhrases = repository.getTotalMutashabihatCount()
            _mushafState.update { it.copy(mutashabihatTotalCount = totalPhrases) }
            val prefs = prefsManager.userPrefs.first()
            loadMushafPage(prefs.lastPage)
            loadRecitationPage(prefs.lastPage)
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.RECITATION) {
            speechEngine.stopListening()
        }
        _currentTab.value = tab
    }

    fun toggleDarkMode() = viewModelScope.launch {
        prefsManager.setDarkMode(!userPrefs.value.darkMode)
    }

    fun toggleTajweed() = viewModelScope.launch {
        prefsManager.setTajweedEnabled(!userPrefs.value.tajweedEnabled)
    }

    fun setFontScale(scale: Float) = viewModelScope.launch {
        prefsManager.setFontScale(scale)
    }

    fun selectRiwayah(riwayah: Riwayah) = viewModelScope.launch {
        prefsManager.setRiwayah(riwayah)
        _mushafState.update {
            it.copy(
                showRiwayahSheet = false,
                statusToast = "تم التبديل إلى: ${riwayah.shortName}"
            )
        }
        loadMushafPage(_mushafState.value.currentPage)
    }

    fun selectReciter(reciter: AudioReciter) = viewModelScope.launch {
        prefsManager.setReciter(reciter.id)
        _mushafState.update { it.copy(statusToast = "القارئ: ${reciter.name}") }
    }

    fun toggleFullScreenReading() {
        _mushafState.update { it.copy(fullScreenReading = !it.fullScreenReading) }
    }

    fun setShowOverflowSheet(show: Boolean) {
        _mushafState.update { it.copy(showOverflowSheet = show) }
    }

    fun setShowQuickReviewSheet(show: Boolean) {
        _mushafState.update { it.copy(showQuickReviewSheet = show, showOverflowSheet = false) }
    }

    fun loadMushafPage(page: Int, preserveHighlight: Boolean = false) {
        val safePage = page.coerceIn(1, 604)
        _mushafState.update {
            it.copy(
                currentPage = safePage,
                pageLoadState = PageLoadState.Loading,
                highlightedAyahKey = if (preserveHighlight) it.highlightedAyahKey else null,
                showOverflowSheet = false
            )
        }
        viewModelScope.launch {
            prefsManager.setLastPage(safePage)
            val result = repository.loadPage(safePage)
            val mutashabihatKeys = if (result is PageLoadState.Success) {
                repository.getMutashabihatKeysForPage(result.layout.ayahs)
            } else {
                emptySet()
            }
            _mushafState.update {
                it.copy(
                    pageLoadState = result,
                    mutashabihatAyahKeys = mutashabihatKeys
                )
            }
        }
    }

    fun navigateToSurah(surahNumber: Int) = viewModelScope.launch {
        val startPage = repository.loadSurahStartPage(surahNumber)
        _mushafState.update { it.copy(showIndexSheet = false) }
        loadMushafPage(startPage)
    }

    fun navigateToJuz(juzNumber: Int) {
        val page = QuranCatalogData.juzStartPages.getOrElse(juzNumber - 1) { 1 }
        _mushafState.update { it.copy(showIndexSheet = false) }
        loadMushafPage(page)
    }

    fun currentRiwayah(): Riwayah {
        val id = userPrefs.value.riwayahId
        return Riwayah.entries.firstOrNull { it.id == id } ?: Riwayah.HAFS_1421
    }

    fun currentReciter(): AudioReciter = QuranCatalogData.reciterById(userPrefs.value.reciterId)

    /**
     * Single-word meaning (غريب القرآن).
     * Because no verified word-meaning file is bundled in app/src/main/assets/,
     * we strictly display ONLY "لا يوجد معنى موثق" with NO reference name underneath.
     */
    fun onWordTapped(rawWord: String) {
        val norm = ArabicFuzzyMatcher.normalize(rawWord)
        val meaning = WordMeaning.undocumented(displayWord = rawWord, normalized = norm)
        _mushafState.update { it.copy(selectedWordMeaning = meaning) }
    }

    fun dismissWordMeaning() = _mushafState.update { it.copy(selectedWordMeaning = null) }

    fun openAyahActions(ayah: AyahItem) = _mushafState.update { it.copy(selectedAyahForActions = ayah) }
    fun dismissAyahActions() = _mushafState.update { it.copy(selectedAyahForActions = null) }

    fun openMutashabihat(ayah: AyahItem) {
        _mushafState.update { it.copy(selectedAyahForActions = null) }
        viewModelScope.launch {
            val found = repository.getMutashabihatForAyah(ayah.surahNumber, ayah.ayahNumber)
            _mushafState.update { it.copy(activeMutashabihat = ayah to found) }
        }
    }

    fun dismissMutashabihat() = _mushafState.update { it.copy(activeMutashabihat = null) }

    fun setShowMutashabihatDictionary(show: Boolean) {
        _mushafState.update {
            it.copy(
                showMutashabihatDictionary = show,
                showOverflowSheet = false
            )
        }
        if (show) {
            searchMutashabihatDictionary("", null)
        }
    }

    fun searchMutashabihatDictionary(query: String, surahFilter: Int?) {
        _mushafState.update { it.copy(mutashabihatDictLoading = true) }
        viewModelScope.launch {
            val results = repository.searchMutashabihat(query, surahFilter)
            _mushafState.update {
                it.copy(
                    mutashabihatDictResults = results,
                    mutashabihatDictLoading = false
                )
            }
        }
    }

    fun openTafsir(ayah: AyahItem, tafsirBook: TafsirBook? = null) {
        val book = tafsirBook
            ?: QuranCatalogData.tafsirBooks.firstOrNull { it.id == userPrefs.value.selectedTafsirId }
            ?: QuranCatalogData.tafsirBooks.first()
        _mushafState.update {
            it.copy(
                selectedAyahForActions = null,
                activeTafsirAyah = ayah,
                activeTafsirLoading = true,
                activeTafsirResult = null
            )
        }
        viewModelScope.launch {
            prefsManager.setSelectedTafsir(book.id)
            val result = repository.loadTafsir(book, ayah.surahNumber, ayah.ayahNumber)
            _mushafState.update { it.copy(activeTafsirResult = result, activeTafsirLoading = false) }
        }
    }

    fun dismissTafsir() = _mushafState.update { it.copy(activeTafsirAyah = null) }

    fun openReflectionDialog(ayah: AyahItem) {
        _mushafState.update { it.copy(selectedAyahForActions = null, activeReflectionAyah = ayah) }
    }

    fun dismissReflectionDialog() = _mushafState.update { it.copy(activeReflectionAyah = null) }

    fun saveReflection(ayah: AyahItem, note: String) {
        if (note.isBlank()) return
        viewModelScope.launch {
            repository.saveReflection(ayah.surahNumber, ayah.ayahNumber, ayah.textUthmani, note)
            _mushafState.update { it.copy(activeReflectionAyah = null, statusToast = "تم حفظ الخاطرة التدبرية") }
        }
    }

    fun deleteReflection(id: Int) = viewModelScope.launch {
        repository.deleteReflection(id)
    }

    fun saveLastReadBookmark(ayah: AyahItem) {
        viewModelScope.launch {
            repository.saveLastRead(ayah.surahNumber, ayah.ayahNumber, ayah.pageNumber)
            _mushafState.update { it.copy(selectedAyahForActions = null, statusToast = "تم حفظ فاصل آخر قراءة") }
        }
    }

    fun addBookmark(ayah: AyahItem) {
        viewModelScope.launch {
            repository.toggleBookmark(ayah.surahNumber, ayah.ayahNumber, ayah.pageNumber)
            _mushafState.update { it.copy(statusToast = "أُضيفت الآية إلى الفواصل") }
        }
    }

    fun deleteBookmark(id: Int) = viewModelScope.launch {
        repository.deleteBookmark(id)
    }

    fun openShareDialog(ayah: AyahItem) {
        _mushafState.update { it.copy(selectedAyahForActions = null, activeShareAyah = ayah) }
    }

    fun dismissShareDialog() = _mushafState.update { it.copy(activeShareAyah = null) }

    fun shareAyahAsText(ayah: AyahItem) {
        val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
        val content = "﴿${ayah.textUthmani}﴾\n[سورة $surahName: ${ayah.ayahNumber.toEasternArabicDigits()}]\nعبر تطبيق وحي ترتيل"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة الآية الكريمة").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(chooser)
        dismissShareDialog()
    }

    fun openRepeatRangeDialog(ayah: AyahItem) {
        _mushafState.update { it.copy(selectedAyahForActions = null, showRepeatRangeDialog = ayah) }
    }

    fun dismissRepeatRangeDialog() = _mushafState.update { it.copy(showRepeatRangeDialog = null) }

    fun playAyah(ayah: AyahItem, repeatStart: Int = ayah.ayahNumber, repeatEnd: Int = ayah.ayahNumber, repeats: Int = 1) {
        val reciter = currentReciter()
        val displayStart = if (reciter.riwayah == Riwayah.QALUN_NAFI) {
            QalunAyahMapper.qalunToHafsAyahNumber(ayah.surahNumber, repeatStart)
        } else {
            repeatStart
        }
        val toastMsg = if (QalunAyahMapper.isAnNamlEmbeddedBasmallah(ayah.surahNumber, ayah.ayahNumber) && reciter.riwayah == Riwayah.QALUN_NAFI) {
            "تم عزل بسملة النمل (٢٧:٣٠) وفق ضابط رواية قالون"
        } else {
            null
        }
        _mushafState.update {
            it.copy(
                selectedAyahForActions = null,
                showRepeatRangeDialog = null,
                statusToast = toastMsg ?: it.statusToast
            )
        }
        audioPlayer.playAyah(ayah.surahNumber, repeatStart, reciter, displayStart, repeatEnd.coerceAtLeast(displayStart), repeats)
    }

    fun toggleAudioPause() = audioPlayer.togglePause()
    fun stopAudio() = audioPlayer.stop()

    fun setShowIndexSheet(show: Boolean) = _mushafState.update { it.copy(showIndexSheet = show, showOverflowSheet = false) }
    fun setShowRiwayahSheet(show: Boolean) = _mushafState.update { it.copy(showRiwayahSheet = show, showOverflowSheet = false) }
    fun clearStatusToast() = _mushafState.update { it.copy(statusToast = null) }

    fun updateSearchQuery(query: String) {
        _mushafState.update { it.copy(searchQuery = query) }
        if (query.trim().length < 2) {
            _mushafState.update { it.copy(searchResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            val results = repository.searchQuran(query)
            _mushafState.update { it.copy(searchResults = results) }
        }
    }

    fun startVoiceSearch() {
        speechEngine.startListening(
            continuous = false,
            onWords = { text, isFinal ->
                updateSearchQuery(text)
                if (isFinal) {
                    viewModelScope.launch {
                        val results = repository.searchQuran(text)
                        if (results.isNotEmpty()) {
                            _mushafState.update { it.copy(statusToast = "تم العثور على ${results.size} نتائج صوتية") }
                        }
                    }
                }
            }
        )
    }

    /**
     * Voice Auto-Jump: user speaks 3+ consecutive words from any surah,
     * searches the bundled word index on Dispatchers.Default, jumps directly
     * to that page and highlights the matched ayah.
     */
    fun startVoiceAutoJump(fromMushaf: Boolean) {
        if (_mushafState.value.autoJumpListening) {
            speechEngine.stopListening()
            _mushafState.update { it.copy(autoJumpListening = false) }
            return
        }
        var jumped = false
        _mushafState.update {
            it.copy(
                showOverflowSheet = false,
                autoJumpListening = true,
                statusToast = if (fromMushaf) "انطق ٣ كلمات من أي آية للانتقال إليها..." else null
            )
        }
        if (!fromMushaf) {
            _recitationState.update { it.copy(lastSpokenFeedback = "انطق ٣ كلمات من أي آية للانتقال إليها تلقائياً...") }
        }
        speechEngine.startListening(
            continuous = false,
            onWords = { transcript, isFinal ->
                if (jumped) return@startListening
                viewModelScope.launch {
                    val hit = withContext(Dispatchers.Default) {
                        if (ArabicFuzzyMatcher.normalizeSpokenTokens(transcript).size < 3) null
                        else assetDb.findAyahBySpokenPhrase(transcript)
                    }
                    if (hit != null && !jumped) {
                        jumped = true
                        speechEngine.stopListening()
                        val surahName = QuranCatalogData.surahByNumber(hit.surahNumber).nameArabic
                        val ayahKey = "${hit.surahNumber}:${hit.ayahNumber}"
                        _mushafState.update {
                            it.copy(
                                autoJumpListening = false,
                                highlightedAyahKey = ayahKey,
                                statusToast = "انتقال تلقائي: سورة $surahName • آية ${hit.ayahNumber.toEasternArabicDigits()}"
                            )
                        }
                        if (fromMushaf) {
                            loadMushafPage(hit.pageNumber, preserveHighlight = true)
                        } else {
                            loadRecitationPage(hit.pageNumber, focusSurah = hit.surahNumber, focusAyah = hit.ayahNumber)
                            _recitationState.update {
                                it.copy(lastSpokenFeedback = "انتقلنا إلى سورة $surahName • آية ${hit.ayahNumber.toEasternArabicDigits()}")
                            }
                        }
                    } else if (isFinal && !jumped) {
                        _mushafState.update {
                            it.copy(
                                autoJumpListening = false,
                                statusToast = if (fromMushaf) "لم يُعثر على موضع مطابق — انطق ٣ كلمات متتالية" else it.statusToast
                            )
                        }
                        if (!fromMushaf) {
                            _recitationState.update {
                                it.copy(lastSpokenFeedback = "لم يُعثر على موضع مطابق — انطق ٣ كلمات متتالية")
                            }
                        }
                    }
                }
            }
        )
    }

    // ==================== RECITATION ENGINE (DEVICE SPEECHRECOGNIZER ONLY) ====================

    fun loadRecitationPage(page: Int, focusSurah: Int? = null, focusAyah: Int? = null) {
        val safePage = page.coerceIn(1, 604)
        viewModelScope.launch {
            val loaded = repository.loadPage(safePage)
            val ayahs = when (loaded) {
                is PageLoadState.Success -> loaded.layout.ayahs
                else -> emptyList()
            }
            val startTargetIdx = if (focusSurah != null && focusAyah != null) {
                ayahs.indexOfFirst { it.surahNumber == focusSurah && it.ayahNumber == focusAyah }
                    .coerceAtLeast(0)
            } else {
                0
            }
            val trimmedAyahs = if (startTargetIdx > 0) ayahs.drop(startTargetIdx) else ayahs
            var idx = 0
            val words = trimmedAyahs.flatMap { ayah ->
                ArabicFuzzyMatcher.splitWords(ayah.textUthmani).map { w ->
                    RecitationWordState(
                        word = w,
                        normalized = ArabicFuzzyMatcher.normalize(w),
                        ayahNumber = ayah.ayahNumber,
                        surahNumber = ayah.surahNumber,
                        globalIndex = idx++,
                        revealed = false
                    )
                }
            }
            recitationTracker = RealTimeRecitationTracker(words)
            val firstMutashabiha = trimmedAyahs.firstOrNull()?.let {
                repository.getMutashabihatForAyah(it.surahNumber, it.ayahNumber).firstOrNull()
            }
            _recitationState.value = RecitationUiState(
                selectedPage = safePage,
                ayahs = trimmedAyahs,
                words = words,
                cursorIndex = 0,
                hideAyahs = true,
                activeMutashabihaAlert = firstMutashabiha,
                autoJumpEnabled = _recitationState.value.autoJumpEnabled
            )
        }
    }

    /**
     * Dedicated "مراجعة أخطائي" mode: tests the user ONLY on unresolved weak ayahs
     * saved locally from previous skipped words, hints, or pauses.
     */
    fun loadMistakesReviewSession() {
        val unresolved = recitationErrors.value.filter { !it.resolved }
        if (unresolved.isEmpty()) {
            _recitationState.update {
                it.copy(lastSpokenFeedback = "سجلك خالٍ من الأخطاء حالياً")
            }
            return
        }
        viewModelScope.launch {
            val uniquePairs = unresolved
                .map { it.surahNumber to it.ayahNumber }
                .distinct()
                .take(10)
            val builtAyahs = withContext(Dispatchers.IO) {
                uniquePairs.mapNotNull { (s, a) ->
                    val txt = assetDb.getAyahText(s, a)
                    if (txt.isBlank()) null else {
                        val pg = assetDb.getPageForAyah(s, a) ?: 1
                        AyahItem(
                            surahNumber = s,
                            ayahNumber = a,
                            textUthmani = txt,
                            pageNumber = pg,
                            juzNumber = QuranCatalogData.juzForPage(pg),
                            hizbNumber = QuranCatalogData.hizbForPage(pg)
                        )
                    }
                }
            }
            if (builtAyahs.isEmpty()) return@launch
            var idx = 0
            val words = builtAyahs.flatMap { ayah ->
                ArabicFuzzyMatcher.splitWords(ayah.textUthmani).map { w ->
                    RecitationWordState(
                        word = w,
                        normalized = ArabicFuzzyMatcher.normalize(w),
                        ayahNumber = ayah.ayahNumber,
                        surahNumber = ayah.surahNumber,
                        globalIndex = idx++,
                        revealed = false
                    )
                }
            }
            recitationTracker = RealTimeRecitationTracker(words)
            _recitationState.value = RecitationUiState(
                selectedPage = builtAyahs.first().pageNumber,
                ayahs = builtAyahs,
                words = words,
                cursorIndex = 0,
                hideAyahs = true,
                drillModeActive = true,
                reviewMistakesMode = true,
                autoJumpEnabled = _recitationState.value.autoJumpEnabled,
                lastSpokenFeedback = "مراجعة ${builtAyahs.size.toEasternArabicDigits()} آيات من أخطائك السابقة"
            )
        }
    }

    fun toggleHideAyahs() {
        _recitationState.update { it.copy(hideAyahs = !it.hideAyahs) }
    }

    fun toggleFirstLetterHint() {
        _recitationState.update { state ->
            if (state.sessionCompleted || state.words.isEmpty()) state
            else state.copy(
                firstLetterHintIndex = if (state.firstLetterHintIndex == state.cursorIndex) null else state.cursorIndex
            )
        }
    }

    fun toggleAutoJumpMode() {
        _recitationState.update { it.copy(autoJumpEnabled = !it.autoJumpEnabled) }
    }

    fun setPeekAyah(ayahNumber: Int?) {
        _recitationState.update { it.copy(peekAyahNumber = ayahNumber) }
    }

    fun toggleVoiceRecitation() {
        if (speechState.value.isListening) {
            speechEngine.stopListening()
        } else {
            speechEngine.startListening(
                continuous = true,
                onWords = { transcript, _ ->
                    processPartialTranscript(transcript)
                },
                onSilence = {
                    viewModelScope.launch {
                        val event = withContext(Dispatchers.Default) {
                            matcherMutex.withLock { recitationTracker.onSilenceForgetfulness() }
                        }
                        if (event != null) {
                            logMissedEvent(event)
                            _recitationState.update {
                                it.copy(
                                    words = recitationTracker.currentWords(),
                                    mistakesCount = recitationTracker.mistakesCount,
                                    hapticErrorPulseId = it.hapticErrorPulseId + 1,
                                    lastSpokenFeedback = "موضع توقف: «${event.expectedWord}»"
                                )
                            }
                        }
                    }
                }
            )
        }
    }

    fun simulateNextWord() {
        viewModelScope.launch {
            val update = withContext(Dispatchers.Default) {
                matcherMutex.withLock { recitationTracker.revealCurrentForSimulation() }
            }
            applyTrackerUpdate(update)
        }
    }

    fun processPartialTranscript(rawTranscript: String) {
        if (rawTranscript.isBlank()) return
        viewModelScope.launch {
            val update = withContext(Dispatchers.Default) {
                matcherMutex.withLock { recitationTracker.onPartialResult(rawTranscript) }
            }
            if (_recitationState.value.autoJumpEnabled &&
                !_recitationState.value.reviewMistakesMode &&
                update.newlyRevealedCount == 0 &&
                !update.backtracked &&
                !update.completed
            ) {
                val jumpedHit = withContext(Dispatchers.Default) {
                    if (ArabicFuzzyMatcher.normalizeSpokenTokens(rawTranscript).size < 3) null
                    else assetDb.findAyahBySpokenPhrase(rawTranscript)
                }
                val currentAyah = _recitationState.value.words.getOrNull(_recitationState.value.cursorIndex)
                if (jumpedHit != null && (jumpedHit.surahNumber != currentAyah?.surahNumber || jumpedHit.ayahNumber != currentAyah.ayahNumber)) {
                    val sName = QuranCatalogData.surahByNumber(jumpedHit.surahNumber).nameArabic
                    _mushafState.update { it.copy(highlightedAyahKey = "${jumpedHit.surahNumber}:${jumpedHit.ayahNumber}") }
                    loadRecitationPage(jumpedHit.pageNumber, focusSurah = jumpedHit.surahNumber, focusAyah = jumpedHit.ayahNumber)
                    _recitationState.update {
                        it.copy(lastSpokenFeedback = "انتقال تلقائي: سورة $sName • آية ${jumpedHit.ayahNumber.toEasternArabicDigits()}")
                    }
                    return@launch
                }
            }
            applyTrackerUpdate(update)
        }
    }

    fun revealHintWord() {
        viewModelScope.launch {
            val update = withContext(Dispatchers.Default) {
                matcherMutex.withLock { recitationTracker.revealCurrentAsHint() }
            }
            applyTrackerUpdate(update, incrementHint = true)
        }
    }

    private fun applyTrackerUpdate(
        update: com.example.audio.RecitationStepUpdate,
        incrementHint: Boolean = false
    ) {
        update.missedEvents.forEach { logMissedEvent(it) }
        val activeWord = update.words.getOrNull(update.cursorIndex)
        val hints = _recitationState.value.hintsCount + if (incrementHint) 1 else 0
        val advanced = update.newlyConfirmedIndices.isNotEmpty() || update.backtracked

        _recitationState.update {
            it.copy(
                words = update.words,
                cursorIndex = update.cursorIndex,
                firstLetterHintIndex = if (advanced) null else it.firstLetterHintIndex,
                correctFirstTryCount = recitationTracker.correctFirstTryCount,
                mistakesCount = recitationTracker.mistakesCount,
                hintsCount = hints,
                sessionCompleted = update.completed,
                lastSpokenFeedback = update.feedback.ifBlank { it.lastSpokenFeedback },
                hapticPulseId = if (advanced && !update.hadSkipError) it.hapticPulseId + 1 else it.hapticPulseId,
                hapticErrorPulseId = if (update.hadSkipError) it.hapticErrorPulseId + 1 else it.hapticErrorPulseId
            )
        }

        if (activeWord != null && update.newlyRevealedCount > 0) {
            viewModelScope.launch {
                val alert = repository.getMutashabihatForAyah(activeWord.surahNumber, activeWord.ayahNumber).firstOrNull()
                _recitationState.update { it.copy(activeMutashabihaAlert = alert) }
            }
        }

        if (update.completed && update.words.isNotEmpty()) {
            speechEngine.stopListening()
            viewModelScope.launch {
                repository.recordSessionCompletion(
                    pagesDone = 1,
                    correctFirstTry = recitationTracker.correctFirstTryCount,
                    mistakes = recitationTracker.mistakesCount,
                    hints = hints
                )
                val targetGoal = wirdGoals.value.firstOrNull { it.goalType == "new_hifz" }
                if (targetGoal != null) {
                    repository.updateWirdGoal(targetGoal.copy(completedPages = targetGoal.completedPages + 1))
                }
            }
        }
    }

    private fun logMissedEvent(event: MissedWordEvent) {
        viewModelScope.launch {
            repository.logRecitationError(
                surahNumber = event.surahNumber,
                ayahNumber = event.ayahNumber,
                wordText = event.expectedWord,
                spokenText = event.spokenText,
                errorType = event.errorType
            )
        }
    }

    fun startDrillFromMistake(error: RecitationErrorEntity) {
        viewModelScope.launch {
            val page = assetDb.getPageForAyah(error.surahNumber, error.ayahNumber)
                ?: repository.loadSurahStartPage(error.surahNumber)
            _recitationState.update { it.copy(showMistakesReport = false, drillModeActive = true, reviewMistakesMode = false) }
            loadRecitationPage(page, focusSurah = error.surahNumber, focusAyah = error.ayahNumber)
        }
    }

    fun setShowMistakesReport(show: Boolean) = _recitationState.update { it.copy(showMistakesReport = show) }
    fun dismissMutashabihaAlert() = _recitationState.update { it.copy(activeMutashabihaAlert = null) }
    fun resolveMistake(id: Int) = viewModelScope.launch { repository.resolveRecitationError(id) }
    fun clearAllMistakes() = viewModelScope.launch { repository.clearRecitationErrors() }

    // ==================== WIRD GOALS ====================

    fun updateWirdGoal(goal: WirdGoalEntity) = viewModelScope.launch {
        repository.updateWirdGoal(goal)
    }

    // ==================== LIBRARY (NO WEBVIEW, HTTPS EXTERNAL BROWSER ONLY) ====================

    fun openExternalHttpsBook(url: String, title: String) {
        val opened = SafeUrls.openInExternalBrowser(getApplication(), url)
        _libraryState.update {
            it.copy(
                libraryMessage = if (opened) {
                    "تم فتح «$title» في المتصفح الخارجي الآمن."
                } else {
                    "تعذر فتح الرابط: يجب أن يكون رابطاً آمناً وموثقاً."
                }
            )
        }
    }

    fun openPdfDocument(uri: Uri, title: String) {
        _libraryState.update { it.copy(activePdfUri = uri, activePdfTitle = title) }
    }

    fun closePdfDocument() {
        _libraryState.update { it.copy(activePdfUri = null, activePdfTitle = null) }
    }

    fun clearLibraryMessage() = _libraryState.update { it.copy(libraryMessage = null) }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
        speechEngine.destroy()
    }
}
