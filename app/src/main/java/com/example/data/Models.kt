package com.example.data

enum class AppTab(val labelRes: Int) {
    MUSHAF(com.example.R.string.nav_mushaf),
    RECITATION(com.example.R.string.nav_recitation),
    WIRD(com.example.R.string.nav_wird),
    LIBRARY(com.example.R.string.nav_library)
}

/**
 * Only verified/supported riwayat are allowed:
 * - Hafs 'an 'Asim (Madinah Mushaf 1421 AH, 15-line layout bundled in assets)
 * - Qalun 'an Nafi' (with An-Naml 27:30 basmallah isolation and reverse ayah-count conversion)
 */
enum class Riwayah(
    val id: String,
    val displayName: String,
    val shortName: String,
    val editionName: String,
    val officialReference: String,
    val scriptNote: String,
    val defaultReciterId: String
) {
    HAFS_1421(
        id = "hafs_1421",
        displayName = "حفص عن عاصم (مصحف المدينة ١٤٢١هـ)",
        shortName = "حفص ١٤٢١هـ",
        editionName = "مصحف المدينة النبوية ١٤٢١هـ (15 سطراً)",
        officialReference = "مجمع الملك فهد لطباعة المصحف الشريف — طبعة المدينة ١٤٢١هـ",
        scriptNote = "الرسم والتخطيط العثماني المطابق لمصحف المدينة النبوية ١٤٢١هـ.",
        defaultReciterId = "husary"
    ),
    QALUN_NAFI(
        id = "qalun_nafi",
        displayName = "قالون عن نافع (عزل بسملة النمل وعدّ عكسي)",
        shortName = "قالون - نافع",
        editionName = "قالون عن نافع (محوّل العدّ الآي)",
        officialReference = "العدّ المدني الأخير لقالون مع عزل بسملة النمل (٢٧:٣٠) — النص المعروض حالياً برسم حفص لعدم توفر نسخة خط قالون منفصلة",
        scriptNote = "تُعزل بسملة النمل (٢٧:٣٠) ويُطبَّق تحويل العدّ العكسي بين قالون وحفص في التلاوة والمرجع.",
        defaultReciterId = "dukali"
    )
}

data class AudioReciter(
    val id: String,
    val name: String,
    val riwayah: Riwayah,
    val riwayahLabel: String,
    val everyAyahFolder: String,
    val style: String,
    val note: String? = null
)

data class SurahInfo(
    val number: Int,
    val nameArabic: String,
    val nameTransliteration: String,
    val ayahCount: Int,
    val revelationType: String,
    val startPage: Int,
    val startJuz: Int,
    val startHizb: Int,
    val startQuarter: Int
)

enum class TajweedRule {
    NORMAL,
    MADD,
    GHUNNAH,
    QALQALAH,
    SILENT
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

/**
 * Single-word meaning (غريب القرآن).
 * When no verified source file exists, [meaning] must be "لا يوجد معنى موثق" and [source] must be null.
 */
data class WordMeaning(
    val normalizedWord: String,
    val displayWord: String,
    val meaning: String,
    val source: String? = null
) {
    companion object {
        const val UNDOCUMENTED_TEXT = "لا يوجد معنى موثق"

        fun undocumented(displayWord: String, normalized: String): WordMeaning {
            return WordMeaning(
                normalizedWord = normalized,
                displayWord = displayWord,
                meaning = UNDOCUMENTED_TEXT,
                source = null
            )
        }
    }
}

data class TafsirBook(
    val id: String,
    val title: String,
    val author: String,
    val assetFileName: String,
    val description: String
)

data class LibraryBookItem(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val externalHttpsUrl: String,
    val description: String
)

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
    data class Success(val layout: MushafPageLayout) : PageLoadState
    data class Error(val message: String) : PageLoadState
}

fun Int.toEasternArabicDigits(): String {
    val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { ch ->
        if (ch in '0'..'9') eastern[ch - '0'] else ch
    }.joinToString("")
}
