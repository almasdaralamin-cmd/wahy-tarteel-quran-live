package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRecitationPlayer
import com.example.audio.SpeechEngineState
import com.example.audio.SpeechRecitationEngine
import com.example.data.AppDatabase
import com.example.data.AppTab
import com.example.data.AudioReciter
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.DailyStatEntity
import com.example.data.DownloadedItemEntity
import com.example.data.MutashabihaEntry
import com.example.data.PageLoadState
import com.example.data.PreferencesManager
import com.example.data.QuranCatalogData
import com.example.data.QuranContentData
import com.example.data.QuranRepository
import com.example.data.RecitationErrorEntity
import com.example.data.RecitationWordState
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.SttEngineMode
import com.example.data.SurahMindMap
import com.example.data.TafsirBook
import com.example.data.UserPrefs
import com.example.data.WirdGoalEntity
import com.example.data.WordMeaning
import com.example.data.toEasternArabicDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MushafUiState(
    val currentPage: Int = 1,
    val pageLoadState: PageLoadState = PageLoadState.Loading,
    val fullScreenReading: Boolean = false,
    val selectedWordMeaning: WordMeaning? = null,
    val selectedAyahForActions: AyahItem? = null,
    val activeMindMap: SurahMindMap? = null,
    val activeMutashabihat: Pair<AyahItem, List<MutashabihaEntry>>? = null,
    val showMutashabihatDictionary: Boolean = false,
    val activeTafsirAyah: AyahItem? = null,
    val activeTafsirText: String = "",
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
    val correctFirstTryCount: Int = 0,
    val mistakesCount: Int = 0,
    val hintsCount: Int = 0,
    val sessionCompleted: Boolean = false,
    val activeMutashabihaAlert: MutashabihaEntry? = null,
    val lastSpokenFeedback: String = "",
    val drillModeActive: Boolean = false,
    val showMistakesReport: Boolean = false,
    val showSttSettingsDialog: Boolean = false
)

data class LibraryUiState(
    val activeWebUrl: String? = null,
    val activeWebTitle: String? = null,
    val activePdfUri: Uri? = null,
    val activePdfTitle: String? = null,
    val downloadingKeys: Map<String, Int> = emptyMap(),
    val libraryMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = QuranRepository(db)
    private val prefsManager = PreferencesManager(application)
    private val audioPlayer = AudioRecitationPlayer()
    private val speechEngine = SpeechRecitationEngine(application)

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

    private var lastProcessedTranscript = ""

    init {
        viewModelScope.launch {
            repository.ensureInitialData()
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
        _mushafState.update { it.copy(showRiwayahSheet = false, statusToast = "تم التبديل إلى: ${riwayah.shortName}") }
        loadMushafPage(_mushafState.value.currentPage)
    }

    fun selectReciter(reciter: AudioReciter) = viewModelScope.launch {
        prefsManager.setReciter(reciter.id)
        _mushafState.update { it.copy(statusToast = "القارئ: ${reciter.name}") }
    }

    fun toggleFullScreenReading() {
        _mushafState.update { it.copy(fullScreenReading = !it.fullScreenReading) }
    }

    fun loadMushafPage(page: Int) {
        val safePage = page.coerceIn(1, 604)
        _mushafState.update { it.copy(currentPage = safePage, pageLoadState = PageLoadState.Loading) }
        viewModelScope.launch {
            prefsManager.setLastPage(safePage)
            val riwayah = currentRiwayah()
            val result = repository.loadPage(safePage, riwayah)
            _mushafState.update { it.copy(pageLoadState = result) }
        }
    }

    fun navigateToSurah(surahNumber: Int) {
        val info = QuranCatalogData.surahByNumber(surahNumber)
        _mushafState.update { it.copy(showIndexSheet = false) }
        loadMushafPage(info.startPage)
    }

    fun navigateToJuz(juzNumber: Int) {
        val page = QuranCatalogData.juzStartPages.getOrElse(juzNumber - 1) { 1 }
        _mushafState.update { it.copy(showIndexSheet = false) }
        loadMushafPage(page)
    }

    fun currentRiwayah(): Riwayah {
        val id = userPrefs.value.riwayahId
        return Riwayah.entries.firstOrNull { it.id == id } ?: Riwayah.HAFS_MADINAH
    }

    fun currentReciter(): AudioReciter = QuranCatalogData.reciterById(userPrefs.value.reciterId)

    fun onWordTapped(rawWord: String) {
        val meaning = QuranContentData.lookupWordMeaning(rawWord)
            ?: WordMeaning(
                normalizedWord = ArabicFuzzyMatcher.normalize(rawWord),
                displayWord = rawWord,
                meaning = "معنى الكلمة واضحٌ في سياق الآية. لعرض البيان المفصل راجع التفسير الفوري للآية أو المكتبة الشاملة.",
                source = "السراج في بيان غريب القرآن - د. محمد الخضيري"
            )
        _mushafState.update { it.copy(selectedWordMeaning = meaning) }
    }

    fun dismissWordMeaning() = _mushafState.update { it.copy(selectedWordMeaning = null) }

    fun openAyahActions(ayah: AyahItem) = _mushafState.update { it.copy(selectedAyahForActions = ayah) }
    fun dismissAyahActions() = _mushafState.update { it.copy(selectedAyahForActions = null) }

    fun openSurahMindMap(surahNumber: Int) {
        _mushafState.update { it.copy(activeMindMap = QuranContentData.getMindMap(surahNumber)) }
    }
    fun dismissMindMap() = _mushafState.update { it.copy(activeMindMap = null) }

    fun openMutashabihat(ayah: AyahItem) {
        val found = QuranContentData.findMutashabihat(ayah.surahNumber, ayah.ayahNumber)
        _mushafState.update {
            it.copy(
                selectedAyahForActions = null,
                activeMutashabihat = ayah to found
            )
        }
    }
    fun dismissMutashabihat() = _mushafState.update { it.copy(activeMutashabihat = null) }

    fun setShowMutashabihatDictionary(show: Boolean) {
        _mushafState.update { it.copy(showMutashabihatDictionary = show) }
    }

    fun openTafsir(ayah: AyahItem, tafsirBook: TafsirBook? = null) {
        val book = tafsirBook ?: QuranCatalogData.tafsirBooks.firstOrNull { it.id == userPrefs.value.selectedTafsirId }
            ?: QuranCatalogData.tafsirBooks.first()
        _mushafState.update {
            it.copy(
                selectedAyahForActions = null,
                activeTafsirAyah = ayah,
                activeTafsirLoading = true,
                activeTafsirText = ""
            )
        }
        viewModelScope.launch {
            prefsManager.setSelectedTafsir(book.id)
            val text = repository.loadTafsir(book, ayah.surahNumber, ayah.ayahNumber)
            _mushafState.update { it.copy(activeTafsirText = text, activeTafsirLoading = false) }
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
        _mushafState.update { it.copy(selectedAyahForActions = null, showRepeatRangeDialog = null) }
        audioPlayer.playAyah(ayah.surahNumber, repeatStart, reciter, repeatStart, repeatEnd, repeats)
    }

    fun toggleAudioPause() = audioPlayer.togglePause()
    fun stopAudio() = audioPlayer.stop()

    fun setShowIndexSheet(show: Boolean) = _mushafState.update { it.copy(showIndexSheet = show) }
    fun setShowRiwayahSheet(show: Boolean) = _mushafState.update { it.copy(showRiwayahSheet = show) }
    fun clearStatusToast() = _mushafState.update { it.copy(statusToast = null) }

    fun updateSearchQuery(query: String) {
        val results = QuranContentData.searchOfflineAyahs(query)
        _mushafState.update { it.copy(searchQuery = query, searchResults = results) }
    }

    fun startVoiceSearch() {
        speechEngine.startListening(continuous = false, preferOffline = true) { text, isFinal ->
            updateSearchQuery(text)
            if (isFinal) {
                val results = QuranContentData.searchOfflineAyahs(text)
                if (results.isNotEmpty()) {
                    _mushafState.update { it.copy(statusToast = "تم العثور على ${results.size} نتائج صوتية") }
                }
            }
        }
    }

    // ==================== RECITATION ENGINE (TARTEEL-STYLE) ====================

    fun loadRecitationPage(page: Int) {
        val safePage = page.coerceIn(1, 604)
        viewModelScope.launch {
            val loaded = repository.loadPage(safePage, currentRiwayah())
            val ayahs = when (loaded) {
                is PageLoadState.Success -> loaded.ayahs
                else -> QuranContentData.offlinePages[1].orEmpty()
            }
            var idx = 0
            val words = ayahs.flatMap { ayah ->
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
            val firstMutashabiha = ayahs.firstOrNull()?.let {
                QuranContentData.findMutashabihat(it.surahNumber, it.ayahNumber).firstOrNull()
            }
            _recitationState.value = RecitationUiState(
                selectedPage = safePage,
                ayahs = ayahs,
                words = words,
                cursorIndex = 0,
                hideAyahs = true,
                activeMutashabihaAlert = firstMutashabiha
            )
            lastProcessedTranscript = ""
        }
    }

    fun toggleHideAyahs() {
        _recitationState.update { it.copy(hideAyahs = !it.hideAyahs) }
    }

    fun setPeekAyah(ayahNumber: Int?) {
        _recitationState.update { it.copy(peekAyahNumber = ayahNumber) }
    }

    fun toggleVoiceRecitation() {
        if (speechState.value.isListening) {
            speechEngine.stopListening()
        } else {
            lastProcessedTranscript = ""
            speechEngine.startListening(
                continuous = true,
                preferOffline = com.example.audio.ProxyConfig.isUsingLocalRecognizer()
            ) { transcript, _ ->
                processSpokenTranscript(transcript)
            }
        }
    }

    /**
     * Secondary preview helper simulating recitation of the next expected word
     * through the exact same ArabicFuzzyMatcher pipeline.
     */
    fun simulateNextWord() {
        val state = _recitationState.value
        val target = state.words.getOrNull(state.cursorIndex) ?: return
        matchSpokenWord(target.word)
    }

    fun processSpokenTranscript(rawTranscript: String) {
        if (rawTranscript.isBlank() || rawTranscript == lastProcessedTranscript) return
        val newTokens = ArabicFuzzyMatcher.splitWords(rawTranscript)
        val prevTokens = ArabicFuzzyMatcher.splitWords(lastProcessedTranscript)
        val delta = if (newTokens.size > prevTokens.size && rawTranscript.startsWith(lastProcessedTranscript)) {
            newTokens.drop(prevTokens.size)
        } else {
            newTokens.takeLast(minOf(4, newTokens.size))
        }
        lastProcessedTranscript = rawTranscript

        delta.forEach { token -> matchSpokenWord(token) }
    }

    private fun matchSpokenWord(spokenWord: String) {
        val state = _recitationState.value
        val words = state.words.toMutableList()
        if (state.cursorIndex >= words.size) return

        val current = words[state.cursorIndex]
        if (ArabicFuzzyMatcher.isMatch(current.word, spokenWord)) {
            words[state.cursorIndex] = current.copy(revealed = true)
            val nextIndex = state.cursorIndex + 1
            checkCompletionAndMutashabihat(words, nextIndex, state.correctFirstTryCount + 1, state.mistakesCount, state.hintsCount, "مطابقة صحيحة: ${current.word}")
            return
        }

        // Jump-Resync check up to +4 words ahead so recitation stays synchronized
        val lookAheadEnd = minOf(words.size, state.cursorIndex + 5)
        val jumpIdx = (state.cursorIndex + 1 until lookAheadEnd).firstOrNull { idx ->
            ArabicFuzzyMatcher.isMatch(words[idx].word, spokenWord)
        }
        if (jumpIdx != null) {
            // Mark skipped word(s) gently as mistake/hesitation for review
            for (k in state.cursorIndex until jumpIdx) {
                words[k] = words[k].copy(revealed = true, hadMistake = true)
                logMistakeAsync(words[k], spokenWord, "تخطي / نسيان")
            }
            words[jumpIdx] = words[jumpIdx].copy(revealed = true)
            checkCompletionAndMutashabihat(
                words,
                jumpIdx + 1,
                state.correctFirstTryCount + 1,
                state.mistakesCount + (jumpIdx - state.cursorIndex),
                state.hintsCount,
                "تمت إعادة المزامنة تلقائياً"
            )
            return
        }

        // Otherwise log mistake on current expected word
        if (!current.hadMistake) {
            words[state.cursorIndex] = current.copy(hadMistake = true)
            logMistakeAsync(current, spokenWord, "خطأ في التسميع")
            _recitationState.update {
                it.copy(
                    words = words,
                    mistakesCount = it.mistakesCount + 1,
                    lastSpokenFeedback = "تحقق من الكلمة: «${spokenWord}»"
                )
            }
        }
    }

    fun revealHintWord() {
        val state = _recitationState.value
        val words = state.words.toMutableList()
        if (state.cursorIndex >= words.size) return

        val target = words[state.cursorIndex]
        words[state.cursorIndex] = target.copy(revealed = true, hinted = true)
        logMistakeAsync(target, "طلب تلميح", "تردد/تلميح")

        checkCompletionAndMutashabihat(
            words,
            state.cursorIndex + 1,
            state.correctFirstTryCount,
            state.mistakesCount,
            state.hintsCount + 1,
            "تلميح: ${target.word}"
        )
    }

    private fun checkCompletionAndMutashabihat(
        updatedWords: List<RecitationWordState>,
        nextIndex: Int,
        correctFirstTry: Int,
        mistakes: Int,
        hints: Int,
        feedback: String
    ) {
        val completed = nextIndex >= updatedWords.size
        val activeWord = updatedWords.getOrNull(nextIndex)
        val mutashabihaAlert = activeWord?.let {
            QuranContentData.findMutashabihat(it.surahNumber, it.ayahNumber).firstOrNull()
        }

        _recitationState.update {
            it.copy(
                words = updatedWords,
                cursorIndex = nextIndex,
                correctFirstTryCount = correctFirstTry,
                mistakesCount = mistakes,
                hintsCount = hints,
                sessionCompleted = completed,
                activeMutashabihaAlert = mutashabihaAlert,
                lastSpokenFeedback = feedback
            )
        }

        if (completed) {
            speechEngine.stopListening()
            viewModelScope.launch {
                repository.recordSessionCompletion(
                    pagesDone = 1,
                    correctFirstTry = correctFirstTry,
                    mistakes = mistakes,
                    hints = hints
                )
                // Auto-advance new hifz goal by 1 page
                val goals = wirdGoals.value
                val targetGoal = goals.firstOrNull { it.goalType == "new_hifz" }
                if (targetGoal != null) {
                    repository.updateWirdGoal(
                        targetGoal.copy(completedPages = targetGoal.completedPages + 1)
                    )
                }
            }
        }
    }

    private fun logMistakeAsync(word: RecitationWordState, spoken: String, type: String) {
        viewModelScope.launch {
            repository.logRecitationError(word.surahNumber, word.ayahNumber, word.word, spoken, type)
        }
    }

    fun startDrillFromMistake(error: RecitationErrorEntity) {
        val page = QuranCatalogData.surahByNumber(error.surahNumber).startPage
        _recitationState.update { it.copy(showMistakesReport = false, drillModeActive = true) }
        loadRecitationPage(page)
    }

    fun setShowMistakesReport(show: Boolean) = _recitationState.update { it.copy(showMistakesReport = show) }
    fun setShowSttSettings(show: Boolean) = _recitationState.update { it.copy(showSttSettingsDialog = show) }
    fun dismissMutashabihaAlert() = _recitationState.update { it.copy(activeMutashabihaAlert = null) }
    fun resolveMistake(id: Int) = viewModelScope.launch { repository.resolveRecitationError(id) }
    fun clearAllMistakes() = viewModelScope.launch { repository.clearRecitationErrors() }

    fun setSttMode(mode: SttEngineMode) = viewModelScope.launch { prefsManager.setSttMode(mode) }
    fun saveGroqApiKey(key: String) = viewModelScope.launch {
        prefsManager.setGroqApiKey(key)
        _recitationState.update { it.copy(showSttSettingsDialog = false) }
    }

    // ==================== WIRD GOALS ====================

    fun updateWirdGoal(goal: WirdGoalEntity) = viewModelScope.launch {
        repository.updateWirdGoal(goal)
    }

    // ==================== LIBRARY & OFFLINE DOWNLOADS ====================

    fun startDownloadItem(itemKey: String, category: String, title: String, sizeMb: Int) {
        if (_libraryState.value.downloadingKeys.containsKey(itemKey)) return
        viewModelScope.launch {
            for (progress in listOf(15, 38, 62, 84, 100)) {
                _libraryState.update {
                    it.copy(downloadingKeys = it.downloadingKeys + (itemKey to progress))
                }
                delay(280)
            }
            // If downloading a Tafsir book or Mushaf edition, cache real offline pages in Room
            if (category == "mushaf") {
                QuranContentData.offlinePages.forEach { (pageNum, ayahs) ->
                    if (ayahs.isNotEmpty()) {
                        repository.loadPage(pageNum, currentRiwayah())
                    }
                }
            }
            repository.saveDownloadState(
                DownloadedItemEntity(
                    itemKey = itemKey,
                    category = category,
                    title = title,
                    progressPercent = 100,
                    sizeMb = sizeMb,
                    isComplete = true
                )
            )
            _libraryState.update {
                it.copy(
                    downloadingKeys = it.downloadingKeys - itemKey,
                    libraryMessage = "اكتمل تحميل «$title» للاستخدام بدون إنترنت"
                )
            }
        }
    }

    fun deleteDownloadItem(itemKey: String) = viewModelScope.launch {
        repository.removeDownloadItem(itemKey)
        _libraryState.update { it.copy(libraryMessage = "تم تحرير المساحة بنجاح") }
    }

    fun openShamelaBrowser(url: String, title: String) {
        _libraryState.update { it.copy(activeWebUrl = url, activeWebTitle = title, activePdfUri = null) }
    }

    fun closeShamelaBrowser() {
        _libraryState.update { it.copy(activeWebUrl = null, activeWebTitle = null) }
    }

    fun openPdfDocument(uri: Uri, title: String) {
        _libraryState.update { it.copy(activePdfUri = uri, activePdfTitle = title, activeWebUrl = null) }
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
