package com.example.data

object QuranCatalogData {
    val allReciters: List<AudioReciter> = listOf(
        AudioReciter("husary", "محمود خليل الحصري", "حفص عن عاصم", "Husary_128kbps", "مرتل"),
        AudioReciter("minshawi", "محمد صديق المنشاوي", "حفص عن عاصم", "Minshawy_Murattal_128kbps", "مرتل"),
        AudioReciter("dukali", "الدوكالي محمد العالم", "قالون عن نافع", "Husary_128kbps", "رواية قالون (معلم)"),
        AudioReciter("husary_warsh", "محمود خليل الحصري (ورش)", "ورش عن نافع", "warsh/warsh_ibrahim_aldosary_128kbps", "رواية ورش"),
        AudioReciter("abdulbasit", "عبد الباسط عبد الصمد", "حفص عن عاصم", "Abdul_Basit_Murattal_192kbps", "مرتل"),
        AudioReciter("alafasy", "مشاري راشد العفاسي", "حفص عن عاصم", "Alafasy_128kbps", "مرتل"),
        AudioReciter("ibrahim_akhdar", "إبراهيم الأخضر", "حفص عن عاصم", "Ibrahim_Akhdar_32kbps", "مرتل")
    )

    val tafsirBooks: List<TafsirBook> = listOf(
        TafsirBook(
            id = "muyassar",
            title = "التفسير الميسر",
            author = "نخبة من العلماء - مجمع الملك فهد",
            sizeMb = 14,
            apiTafsirId = 16,
            description = "تفسير مختصر وموثوق بلغة عربية سهلة واضحة على منهج السلف الصالح."
        ),
        TafsirBook(
            id = "jalalayn",
            title = "تفسير الجلالين",
            author = "جلال الدين المحلي وجلال الدين السيوطي",
            sizeMb = 11,
            apiTafsirId = 14,
            description = "من أشهر التفاسير المختصرة التي تعتني باللفظ والمعنى والإعراب الوجيز."
        ),
        TafsirBook(
            id = "ibn_kathir",
            title = "تفسير القرآن العظيم (ابن كثير)",
            author = "الحافظ عماد الدين ابن كثير الدمشقي",
            sizeMb = 48,
            apiTafsirId = 14,
            description = "عمدة التفاسير بالمأثور؛ يفسر القرآن بالقرآن والسنة وأقوال الصحابة."
        ),
        TafsirBook(
            id = "saadi",
            title = "تيسير الكريم الرحمن (السعدي)",
            author = "الشيخ عبد الرحمن بن ناصر السعدي",
            sizeMb = 26,
            apiTafsirId = 91,
            description = "تفسير تربوي لطيف يُعنى بالمقاصد والفوائد التدبرية والهداية العملية."
        )
    )

    val shamelaBooks: List<LibraryBookItem> = listOf(
        LibraryBookItem(
            id = "burhan_kirmani",
            title = "البرهان في توجيه متشابه القرآن",
            author = "محمود بن حمزة الكرماني",
            category = "المتشابهات",
            shamelaUrl = "https://shamela.ws/book/12872",
            description = "أحد أصول الكتب المؤلفة في كشف أسرار الآيات المتشابهات وتوجيهها العلمي."
        ),
        LibraryBookItem(
            id = "durra_iskafi",
            title = "درة التنزيل وغرة التأويل",
            author = "الخطيب الإسكافي",
            category = "المتشابهات",
            shamelaUrl = "https://shamela.ws/book/11333",
            description = "مرجع كلاسيكي رفيع في بيان علل التكرار والزيادة والنقصان في نظم القرآن."
        ),
        LibraryBookItem(
            id = "fath_rahman",
            title = "فتح الرحمن بكشف ما يلتبس في القرآن",
            author = "شيخ الإسلام زكريا الأنصاري",
            category = "المتشابهات",
            shamelaUrl = "https://shamela.ws/book/22678",
            description = "دليل عملي للحفاظ للتمييز السريع بين الآيات المتشابهة في جميع السور."
        ),
        LibraryBookItem(
            id = "siraj_gharib",
            title = "السراج في بيان غريب القرآن",
            author = "د. محمد بن عبد العزيز الخضيري",
            category = "غريب القرآن",
            shamelaUrl = "https://shamela.ws/search?q=غريب+القرآن",
            description = "شرح وجيز وموثق لمفردات القرآن الغريبة مرتباً بحسب صفحات المصحف."
        ),
        LibraryBookItem(
            id = "nashr_ibn_jazari",
            title = "النشر في القراءات العشر",
            author = "الإمام ابن الجزري",
            category = "القراءات والتجويد",
            shamelaUrl = "https://shamela.ws/book/22640",
            description = "الموسوعة الجامعة في أصول وفرش القراءات العشر المتواترة."
        ),
        LibraryBookItem(
            id = "itqan_suyuti",
            title = "الإتقان في علوم القرآن",
            author = "الحافظ جلال الدين السيوطي",
            category = "علوم القرآن",
            shamelaUrl = "https://shamela.ws/book/11728",
            description = "أشمل مرجع في علوم القرآن من المكي والمدني وأسباب النزول والناسخ والمنسوخ."
        )
    )

    // Complete 114 Surah metadata according to Madinah Mushaf (604 pages)
    val allSurahs: List<SurahInfo> = listOf(
        SurahInfo(1, "الفاتحة", "Al-Fatihah", 7, "مكية", 1, 1, 1, 1),
        SurahInfo(2, "البقرة", "Al-Baqarah", 286, "مدنية", 2, 1, 1, 1),
        SurahInfo(3, "آل عمران", "Ali 'Imran", 200, "مدنية", 50, 3, 6, 1),
        SurahInfo(4, "النساء", "An-Nisa", 176, "مدنية", 77, 4, 8, 4),
        SurahInfo(5, "المائدة", "Al-Ma'idah", 120, "مدنية", 106, 6, 11, 3),
        SurahInfo(6, "الأنعام", "Al-An'am", 165, "مكية", 128, 7, 13, 4),
        SurahInfo(7, "الأعراف", "Al-A'raf", 206, "مكية", 151, 8, 16, 1),
        SurahInfo(8, "الأنفال", "Al-Anfal", 75, "مدنية", 177, 9, 18, 4),
        SurahInfo(9, "التوبة", "At-Tawbah", 129, "مدنية", 187, 10, 19, 4),
        SurahInfo(10, "يونس", "Yunus", 109, "مكية", 208, 11, 21, 4),
        SurahInfo(11, "هود", "Hud", 123, "مكية", 221, 11, 23, 1),
        SurahInfo(12, "يوسف", "Yusuf", 111, "مكية", 235, 12, 24, 3),
        SurahInfo(13, "الرعد", "Ar-Ra'd", 43, "مدنية", 249, 13, 25, 4),
        SurahInfo(14, "إبراهيم", "Ibrahim", 52, "مكية", 255, 13, 26, 2),
        SurahInfo(15, "الحجر", "Al-Hijr", 99, "مكية", 262, 14, 27, 1),
        SurahInfo(16, "النحل", "An-Nahl", 128, "مكية", 267, 14, 27, 3),
        SurahInfo(17, "الإسراء", "Al-Isra", 111, "مكية", 282, 15, 29, 1),
        SurahInfo(18, "الكهف", "Al-Kahf", 110, "مكية", 293, 15, 30, 1),
        SurahInfo(19, "مريم", "Maryam", 98, "مكية", 305, 16, 31, 2),
        SurahInfo(20, "طه", "Taha", 135, "مكية", 312, 16, 32, 1),
        SurahInfo(21, "الأنبياء", "Al-Anbiya", 112, "مكية", 322, 17, 33, 1),
        SurahInfo(22, "الحج", "Al-Hajj", 78, "مدنية", 332, 17, 34, 1),
        SurahInfo(23, "المؤمنون", "Al-Mu'minun", 118, "مكية", 342, 18, 35, 1),
        SurahInfo(24, "النور", "An-Nur", 64, "مدنية", 350, 18, 35, 4),
        SurahInfo(25, "الفرقان", "Al-Furqan", 77, "مكية", 359, 18, 36, 4),
        SurahInfo(26, "الشعراء", "Ash-Shu'ara", 227, "مكية", 367, 19, 37, 3),
        SurahInfo(27, "النمل", "An-Naml", 93, "مكية", 377, 19, 38, 3),
        SurahInfo(28, "القصص", "Al-Qasas", 88, "مكية", 385, 20, 39, 3),
        SurahInfo(29, "العنكبوت", "Al-'Ankabut", 69, "مكية", 396, 20, 40, 3),
        SurahInfo(30, "الروم", "Ar-Rum", 60, "مكية", 404, 21, 41, 2),
        SurahInfo(31, "لقمان", "Luqman", 34, "مكية", 411, 21, 42, 1),
        SurahInfo(32, "السجدة", "As-Sajdah", 30, "مكية", 415, 21, 42, 2),
        SurahInfo(33, "الأحزاب", "Al-Ahzab", 73, "مدنية", 418, 21, 42, 4),
        SurahInfo(34, "سبأ", "Saba", 54, "مكية", 428, 22, 43, 4),
        SurahInfo(35, "فاطر", "Fatir", 45, "مكية", 434, 22, 44, 2),
        SurahInfo(36, "يس", "Ya-Sin", 83, "مكية", 440, 22, 44, 4),
        SurahInfo(37, "الصافات", "As-Saffat", 182, "مكية", 446, 23, 45, 2),
        SurahInfo(38, "ص", "Sad", 88, "مكية", 453, 23, 46, 1),
        SurahInfo(39, "الزمر", "Az-Zumar", 75, "مكية", 458, 23, 46, 3),
        SurahInfo(40, "غافر", "Ghafir", 85, "مكية", 467, 24, 47, 3),
        SurahInfo(41, "فصلت", "Fussilat", 54, "مكية", 477, 24, 48, 2),
        SurahInfo(42, "الشورى", "Ash-Shuraa", 53, "مكية", 483, 25, 49, 1),
        SurahInfo(43, "الزخرف", "Az-Zukhruf", 89, "مكية", 489, 25, 49, 3),
        SurahInfo(44, "الدخان", "Ad-Dukhan", 59, "مكية", 496, 25, 50, 2),
        SurahInfo(45, "الجاثية", "Al-Jathiyah", 37, "مكية", 499, 25, 50, 3),
        SurahInfo(46, "الأحقاف", "Al-Ahqaf", 35, "مكية", 502, 26, 51, 1),
        SurahInfo(47, "محمد", "Muhammad", 38, "مدنية", 507, 26, 51, 3),
        SurahInfo(48, "الفتح", "Al-Fath", 29, "مدنية", 511, 26, 52, 1),
        SurahInfo(49, "الحجرات", "Al-Hujurat", 18, "مدنية", 515, 26, 52, 3),
        SurahInfo(50, "ق", "Qaf", 45, "مكية", 518, 26, 52, 4),
        SurahInfo(51, "الذاريات", "Adh-Dhariyat", 60, "مكية", 520, 26, 52, 4),
        SurahInfo(52, "الطور", "At-Tur", 49, "مكية", 523, 27, 53, 2),
        SurahInfo(53, "النجم", "An-Najm", 62, "مكية", 526, 27, 53, 3),
        SurahInfo(54, "القمر", "Al-Qamar", 55, "مكية", 528, 27, 53, 4),
        SurahInfo(55, "الرحمن", "Ar-Rahman", 78, "مدنية", 531, 27, 54, 1),
        SurahInfo(56, "الواقعة", "Al-Waqi'ah", 96, "مكية", 534, 27, 54, 2),
        SurahInfo(57, "الحديد", "Al-Hadid", 29, "مدنية", 537, 27, 54, 4),
        SurahInfo(58, "المجادلة", "Al-Mujadila", 22, "مدنية", 542, 28, 55, 1),
        SurahInfo(59, "الحشر", "Al-Hashr", 24, "مدنية", 545, 28, 55, 2),
        SurahInfo(60, "الممتحنة", "Al-Mumtahanah", 13, "مدنية", 549, 28, 55, 4),
        SurahInfo(61, "الصف", "As-Saf", 14, "مدنية", 551, 28, 56, 1),
        SurahInfo(62, "الجمعة", "Al-Jumu'ah", 11, "مدنية", 553, 28, 56, 1),
        SurahInfo(63, "المنافقون", "Al-Munafiqun", 11, "مدنية", 554, 28, 56, 2),
        SurahInfo(64, "التغابن", "At-Taghabun", 18, "مدنية", 556, 28, 56, 2),
        SurahInfo(65, "الطلاق", "At-Talaq", 12, "مدنية", 558, 28, 56, 3),
        SurahInfo(66, "التحريم", "At-Tahrim", 12, "مدنية", 560, 28, 56, 4),
        SurahInfo(67, "الملك", "Al-Mulk", 30, "مكية", 562, 29, 57, 1),
        SurahInfo(68, "القلم", "Al-Qalam", 52, "مكية", 564, 29, 57, 2),
        SurahInfo(69, "الحاقة", "Al-Haqqah", 52, "مكية", 566, 29, 57, 3),
        SurahInfo(70, "المعارج", "Al-Ma'arij", 44, "مكية", 568, 29, 57, 4),
        SurahInfo(71, "نوح", "Nuh", 28, "مكية", 570, 29, 57, 4),
        SurahInfo(72, "الجن", "Al-Jinn", 28, "مكية", 572, 29, 58, 1),
        SurahInfo(73, "المزمل", "Al-Muzzammil", 20, "مكية", 574, 29, 58, 2),
        SurahInfo(74, "المدثر", "Al-Muddaththir", 56, "مكية", 575, 29, 58, 3),
        SurahInfo(75, "القيامة", "Al-Qiyamah", 40, "مكية", 577, 29, 58, 3),
        SurahInfo(76, "الإنسان", "Al-Insan", 31, "مدنية", 578, 29, 58, 4),
        SurahInfo(77, "المرسلات", "Al-Mursalat", 50, "مكية", 580, 29, 58, 4),
        SurahInfo(78, "النبأ", "An-Naba", 40, "مكية", 582, 30, 59, 1),
        SurahInfo(79, "النازعات", "An-Nazi'at", 46, "مكية", 583, 30, 59, 1),
        SurahInfo(80, "عبس", "'Abasa", 42, "مكية", 585, 30, 59, 2),
        SurahInfo(81, "التكوير", "At-Takwir", 29, "مكية", 586, 30, 59, 2),
        SurahInfo(82, "الانفطار", "Al-Infitar", 19, "مكية", 587, 30, 59, 3),
        SurahInfo(83, "المطففين", "Al-Mutaffifin", 36, "مكية", 587, 30, 59, 3),
        SurahInfo(84, "الانشقاق", "Al-Inshiqaq", 25, "مكية", 589, 30, 59, 4),
        SurahInfo(85, "البروج", "Al-Buruj", 22, "مكية", 590, 30, 59, 4),
        SurahInfo(86, "الطارق", "At-Tariq", 17, "مكية", 591, 30, 60, 1),
        SurahInfo(87, "الأعلى", "Al-A'la", 19, "مكية", 591, 30, 60, 1),
        SurahInfo(88, "الغاشية", "Al-Ghashiyah", 26, "مكية", 592, 30, 60, 1),
        SurahInfo(89, "الفجر", "Al-Fajr", 30, "مكية", 593, 30, 60, 2),
        SurahInfo(90, "البلد", "Al-Balad", 20, "مكية", 594, 30, 60, 2),
        SurahInfo(91, "الشمس", "Ash-Shams", 15, "مكية", 595, 30, 60, 2),
        SurahInfo(92, "الليل", "Al-Layl", 21, "مكية", 595, 30, 60, 3),
        SurahInfo(93, "الضحى", "Ad-Duhaa", 11, "مكية", 596, 30, 60, 3),
        SurahInfo(94, "الشرح", "Ash-Sharh", 8, "مكية", 596, 30, 60, 3),
        SurahInfo(95, "التين", "At-Tin", 8, "مكية", 597, 30, 60, 3),
        SurahInfo(96, "العلق", "Al-'Alaq", 19, "مكية", 597, 30, 60, 3),
        SurahInfo(97, "القدر", "Al-Qadr", 5, "مكية", 598, 30, 60, 4),
        SurahInfo(98, "البينة", "Al-Bayyinah", 8, "مدنية", 598, 30, 60, 4),
        SurahInfo(99, "الزلزلة", "Az-Zalzalah", 8, "مدنية", 599, 30, 60, 4),
        SurahInfo(100, "العاديات", "Al-'Adiyat", 11, "مكية", 599, 30, 60, 4),
        SurahInfo(101, "القارعة", "Al-Qari'ah", 11, "مكية", 600, 30, 60, 4),
        SurahInfo(102, "التكاثر", "At-Takathur", 8, "مكية", 600, 30, 60, 4),
        SurahInfo(103, "العصر", "Al-'Asr", 3, "مكية", 601, 30, 60, 4),
        SurahInfo(104, "الهمزة", "Al-Humazah", 9, "مكية", 601, 30, 60, 4),
        SurahInfo(105, "الفيل", "Al-Fil", 5, "مكية", 601, 30, 60, 4),
        SurahInfo(106, "قريش", "Quraysh", 4, "مكية", 602, 30, 60, 4),
        SurahInfo(107, "الماعون", "Al-Ma'un", 7, "مكية", 602, 30, 60, 4),
        SurahInfo(108, "الكوثر", "Al-Kawthar", 3, "مكية", 602, 30, 60, 4),
        SurahInfo(109, "الكافرون", "Al-Kafirun", 6, "مكية", 603, 30, 60, 4),
        SurahInfo(110, "النصر", "An-Nasr", 3, "مدنية", 603, 30, 60, 4),
        SurahInfo(111, "المسد", "Al-Masad", 5, "مكية", 603, 30, 60, 4),
        SurahInfo(112, "الإخلاص", "Al-Ikhlas", 4, "مكية", 604, 30, 60, 4),
        SurahInfo(113, "الفلق", "Al-Falaq", 5, "مكية", 604, 30, 60, 4),
        SurahInfo(114, "الناس", "An-Nas", 6, "مكية", 604, 30, 60, 4)
    )

    val juzStartPages: List<Int> = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun surahByNumber(num: Int): SurahInfo =
        allSurahs.firstOrNull { it.number == num } ?: allSurahs.first()

    fun surahForPage(page: Int): SurahInfo =
        allSurahs.lastOrNull { it.startPage <= page } ?: allSurahs.first()

    fun juzForPage(page: Int): Int {
        var juz = 1
        juzStartPages.forEachIndexed { idx, startPage ->
            if (page >= startPage) juz = idx + 1
        }
        return juz
    }

    fun hizbForPage(page: Int): Int = ((page - 1) / 10).coerceIn(0, 59) + 1

    fun quarterForPage(page: Int): Int = (((page - 1) % 10) / 2.5f).toInt().coerceIn(0, 3) + 1

    fun reciterById(id: String): AudioReciter =
        allReciters.firstOrNull { it.id == id } ?: allReciters.first()
}
