package com.example.data

/**
 * Qalun 'an Nafi' (Madani count) audio & ayah-numbering adapter.
 * - Isolates the embedded Basmallah inside An-Naml (27:30) from surah-opening basmallahs.
 * - Provides explicit reverse ayah-count conversion between Hafs (Kufi) and Qalun (Madani)
 *   for documented numbering differences without modifying any Quranic text.
 */
object QalunAyahMapper {

    const val AN_NAML_SURAH = 27
    const val AN_NAML_BASMALLAH_AYAH = 30
    private val embeddedBasmallahStartWordIndex = 4 // 0-based index of "بِسْمِ" inside 27:30

    data class IsolatedBasmallah(
        val prefixText: String,
        val basmallahText: String
    )

    /**
     * Splits An-Naml 27:30 into prefix ("إِنَّهُۥ مِن سُلَيْمَٰنَ وَإِنَّهُۥ") and
     * the embedded Basmallah ("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ") so Qalun audio
     * and layout logic never treat it as a surah header basmallah.
     */
    fun isolateAnNamlBasmallah(surah: Int, ayah: Int, words: List<String>): IsolatedBasmallah? {
        if (surah != AN_NAML_SURAH || ayah != AN_NAML_BASMALLAH_AYAH) return null
        val nonMarkers = words.filterNot { it.startsWith('\u06dd') }
        if (nonMarkers.size < 8) return null
        return IsolatedBasmallah(
            prefixText = nonMarkers.take(embeddedBasmallahStartWordIndex).joinToString(" "),
            basmallahText = nonMarkers.drop(embeddedBasmallahStartWordIndex).joinToString(" ")
        )
    }

    /**
     * Returns true if the given (surah, ayah) contains the embedded Basmallah in An-Naml 27:30.
     */
    fun isAnNamlEmbeddedBasmallah(surah: Int, ayah: Int): Boolean {
        return surah == AN_NAML_SURAH && ayah == AN_NAML_BASMALLAH_AYAH
    }

    /**
     * Reverse ayah-count conversion from Qalun (Madani Akhir) ayah number to Hafs (Kufi)
     * ayah number for audio lookup against Kufi-indexed tracks.
     *
     * Key documented difference handled cleanly:
     * - Surah Al-Fatiha (1): Hafs counts Basmallah as ayah 1; Qalun starts ayah 1 at "الحمد لله"
     *   and splits the last ayah into two ("أنعمت عليهم" = 6, "غير المغضوب عليهم..." = 7).
     *   Thus Qalun ayahs 1..5 -> Hafs 2..6; Qalun 6..7 -> Hafs 7.
     * - Surahs where Hafs counts Muqatta'at as ayah 1 and Qalun merges them into the next ayah
     *   (e.g., Al-Baqarah 2, Ali 'Imran 3, Al-A'raf 7, Maryam 19, Ta-Ha 20, Ash-Shu'ara 26,
     *   Al-Qasas 28, Al-'Ankabut 29, Ar-Rum 30, Luqman 31, As-Sajdah 32, Ya-Sin 36, Ghafir 40,
     *   Fussilat 41, Ash-Shuraa 42, Az-Zukhruf 43, Ad-Dukhan 44, Al-Jathiyah 45, Al-Ahqaf 46):
     *   Qalun ayah N corresponds to Hafs ayah N + 1 (reverse offset +1).
     */
    private val muqattaatUnmergedInHafs: Set<Int> = setOf(
        2, 3, 7, 19, 20, 26, 28, 29, 30, 31, 32, 36, 40, 41, 42, 43, 44, 45, 46
    )

    fun qalunToHafsAyahNumber(surah: Int, qalunAyah: Int): Int {
        if (qalunAyah <= 0) return 1
        return when {
            surah == 1 -> when {
                qalunAyah in 1..5 -> qalunAyah + 1
                qalunAyah == 6 || qalunAyah == 7 -> 7
                else -> qalunAyah
            }
            surah in muqattaatUnmergedInHafs -> qalunAyah + 1
            else -> qalunAyah
        }
    }

    /**
     * Converts Hafs (Kufi) ayah number to Qalun (Madani Akhir) ayah number for display/alignment.
     */
    fun hafsToQalunAyahNumber(surah: Int, hafsAyah: Int): Int {
        if (hafsAyah <= 0) return 1
        return when {
            surah == 1 -> when {
                hafsAyah == 1 -> 0 // Basmallah is not counted as an ayah in Qalun
                hafsAyah in 2..6 -> hafsAyah - 1
                hafsAyah == 7 -> 6
                else -> hafsAyah
            }
            surah in muqattaatUnmergedInHafs -> (hafsAyah - 1).coerceAtLeast(1)
            else -> hafsAyah
        }
    }
}
