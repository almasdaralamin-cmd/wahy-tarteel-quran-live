package com.example.data

enum class AppTab(val labelRes: Int) {
    MUSHAF(com.example.R.string.nav_mushaf),
    RECITATION(com.example.R.string.nav_recitation),
    WIRD(com.example.R.string.nav_wird),
    LIBRARY(com.example.R.string.nav_library)
}

enum class Riwayah(
    val id: String,
    val displayName: String,
    val shortName: String,
    val editionName: String,
    val officialReference: String,
    val scriptNote: String,
    val useMaghrebiFont: Boolean,
    val defaultReciterId: String
) {
    HAFS_MADINAH(
        id = "hafs_madinah",
        displayName = "حفص عن عاصم (مصحف المدينة)",
        shortName = "حفص - المدينة",
        editionName = "مصحف المدينة النبوية (15 سطراً)",
        officialReference = "مجمع الملك فهد لطباعة المصحف الشريف بالمدينة المنورة",
        scriptNote = "الرسم العثماني برواية حفص من طريق الشاطبية، تخطيط 15 سطراً.",
        useMaghrebiFont = false,
        defaultReciterId = "husary"
    ),
    HAFS_AZHAR(
        id = "hafs_azhar",
        displayName = "حفص عن عاصم (مصحف الأزهر)",
        shortName = "حفص - الأزهر",
        editionName = "مصحف الأزهر الشريف",
        officialReference = "مجمع البحوث الإسلامية بالأزهر الشريف - القاهرة",
        scriptNote = "ضبط المصحف الشريف وفق لجنة مراجعة المصاحف بالأزهر.",
        useMaghrebiFont = false,
        defaultReciterId = "minshawi"
    ),
    QALUN_LIBYA(
        id = "qalun_libya",
        displayName = "قالون عن نافع (الأوقاف الليبية)",
        shortName = "قالون - نافع",
        editionName = "مصحف قالون المعتمد الليبي",
        officialReference = "الهيئة العامة للأوقاف والشؤون الإسلامية - ليبيا (خط الضبط المغاربي)",
        scriptNote = "ضبط الداني وأبي داود المغاربي مع إظهار النقطة المدورة للإمالة والتسهيل.",
        useMaghrebiFont = true,
        defaultReciterId = "dukali"
    ),
    WARSH_NAFI(
        id = "warsh_nafi",
        displayName = "ورش عن نافع (طريق الأزرق)",
        shortName = "ورش - نافع",
        editionName = "مصحف ورش برسم الضبط المغاربي",
        officialReference = "وزارة الأوقاف والشؤون الإسلامية المغربية ومجمع الملك فهد",
        scriptNote = "نقط الفاء تحتها والقاف بواحدة فوقها، وإظهار علامة الإمالة (التقليل) والتسهيل.",
        useMaghrebiFont = true,
        defaultReciterId = "husary_warsh"
    ),
    DURI_ABU_AMR(
        id = "duri_abu_amr",
        displayName = "الدوري عن أبي عمرو البصري",
        shortName = "الدوري",
        editionName = "مصحف الدوري عن أبي عمرو",
        officialReference = "مجمع الملك فهد لطباعة المصحف الشريف - مصحف الدوري",
        scriptNote = "إظهار الإمالات والأصول المعتمدة لرواية الدوري عن أبي عمرو البصري.",
        useMaghrebiFont = false,
        defaultReciterId = "husary"
    ),
    SUSI_ABU_AMR(
        id = "susi_abu_amr",
        displayName = "السوسي عن أبي عمرو البصري",
        shortName = "السوسي",
        editionName = "مصحف السوسي (الإدغام الكبير)",
        officialReference = "مجمع الملك فهد / دار الصحابة في القراءات العشر",
        scriptNote = "مراعاة أصول السوسي في الإدغام الكبير وإبدال الهمز الساكن.",
        useMaghrebiFont = false,
        defaultReciterId = "minshawi"
    ),
    SHUBA_ASIM(
        id = "shuba_asim",
        displayName = "شعبة عن عاصم الكوفي",
        shortName = "شعبة - عاصم",
        editionName = "مصحف شعبة عن عاصم",
        officialReference = "مجمع الملك فهد / لجنة المصحف للقراءات المتواترة",
        scriptNote = "مراعاة فُرش شعبة وإمالاته المخصوصة عن الإمام عاصم.",
        useMaghrebiFont = false,
        defaultReciterId = "husary"
    )
}

data class AudioReciter(
    val id: String,
    val name: String,
    val riwayahLabel: String,
    val everyAyahFolder: String,
    val style: String
)

data class SurahInfo(
    val number: Int,
    val nameArabic: String,
    val nameTransliteration: String,
    val ayahCount: Int,
    val revelationType: String, // مكية / مدنية
    val startPage: Int,
    val startJuz: Int,
    val startHizb: Int,
    val startQuarter: Int
)

enum class TajweedRule {
    NORMAL,
    MADD,      // المدود - Soft Crimson
    GHUNNAH,   // الغنة والإدغام والإخفاء - Emerald Green
    QALQALAH,  // القلقلة - Royal Blue
    SILENT     // حروف لا تُنطق - Gray
}

data class AyahWord(
    val text: String,
    val normalized: String,
    val tajweedRule: TajweedRule = TajweedRule.NORMAL
)

data class AyahItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val pageNumber: Int,
    val juzNumber: Int,
    val hizbNumber: Int,
    val tajweedHtml: String? = null,
    val riwayahNote: String? = null
)

data class WordMeaning(
    val normalizedWord: String,
    val displayWord: String,
    val meaning: String,
    val source: String = "السراج في بيان غريب القرآن - د. محمد الخضيري"
)

data class MindMapSection(
    val title: String,
    val ayahRange: String,
    val summary: String
)

data class SurahMindMap(
    val surahNumber: Int,
    val surahName: String,
    val mainPurpose: String,
    val revelationReason: String?,
    val sections: List<MindMapSection>,
    val referenceSource: String
)

data class MutashabihaVerse(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahText: String,
    val highlightDiff: String
)

data class MutashabihaEntry(
    val id: String,
    val primarySurah: Int,
    val primaryAyah: Int,
    val similarVerses: List<MutashabihaVerse>,
    val ruleExplanation: String,
    val referenceSource: String
)

data class TafsirBook(
    val id: String,
    val title: String,
    val author: String,
    val sizeMb: Int,
    val apiTafsirId: Int,
    val description: String
)

data class LibraryBookItem(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val shamelaUrl: String,
    val description: String
)

enum class SttEngineMode(val label: String) {
    LOCAL_ANDROID("محرك محلي فوري (Offline / Android STT)"),
    GROQ_WHISPER("سحابي عالي الدقة (Groq Whisper large-v3)")
}

data class RecitationWordState(
    val word: String,
    val normalized: String,
    val ayahNumber: Int,
    val surahNumber: Int,
    val globalIndex: Int,
    val revealed: Boolean = false,
    val hinted: Boolean = false,
    val hadMistake: Boolean = false
)

sealed interface PageLoadState {
    data object Loading : PageLoadState
    data class Success(val ayahs: List<AyahItem>, val isFromCache: Boolean) : PageLoadState
    data class Error(val message: String) : PageLoadState
}

fun Int.toEasternArabicDigits(): String {
    val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { ch ->
        if (ch in '0'..'9') eastern[ch - '0'] else ch
    }.joinToString("")
}
