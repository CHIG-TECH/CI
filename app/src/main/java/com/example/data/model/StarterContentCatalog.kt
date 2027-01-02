package com.example.data.model

object StarterContentCatalog {
    const val QURAN_EDITION_DISCLOSURE =
        "Arabic short-surah essentials reference the standard Hafs ‘an ‘Asim reading. For complete Mushaf text, tajweed marks, and verified translations, consult a printed Mushaf, quran.com, or a qualified teacher."

    val verifiedShortSurahs: List<VerifiedSurahCard> = listOf(
        VerifiedSurahCard(
            number = 1,
            name = "Al-Fatihah",
            arabicName = "الفاتحة",
            ayahCount = 7,
            revelationType = "Makkan",
            arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ﴿١﴾\n" +
                "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿٢﴾\n" +
                "الرَّحْمَٰنِ الرَّحِيمِ ﴿٣﴾\n" +
                "مَالِكِ يَوْمِ الدِّينِ ﴿٤﴾\n" +
                "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٥﴾\n" +
                "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٦﴾\n" +
                "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٧﴾",
            englishMeaning = "In the name of Allāh, the Entirely Merciful, the Especially Merciful. [All] praise is [due] to Allāh, Lord of the worlds — The Entirely Merciful, the Especially Merciful, Sovereign of the Day of Recompense. It is You we worship and You we ask for help. Guide us to the straight path — The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.",
            chichewaOverview = "Surah yotsegulira ya Qur’an — imawerengedwa mu rak‘ah iliyonse ya Swala. Imayamika Allāh, kumupembedza Yekha, ndi kupempha chitsogozo cha njira yolunjika.",
            sourceNote = "Qur’an 1:1–7 · Hafs ‘an ‘Asim reference (verify with Mushaf / quran.com)",
        ),
        VerifiedSurahCard(
            number = 112,
            name = "Al-Ikhlas",
            arabicName = "الإخلاص",
            ayahCount = 4,
            revelationType = "Makkan",
            arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾\n" +
                "اللَّهُ الصَّمَدُ ﴿٢﴾\n" +
                "لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾\n" +
                "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
            englishMeaning = "Say, 'He is Allāh, [who is] One, Allāh, the Eternal Refuge. He neither begets nor is born, Nor is there to Him any equivalent.'",
            chichewaOverview = "Chitsimikizo chachifupi ndi chomveka bwino cha Umodzi wa Allāh (Tawheed).",
            sourceNote = "Qur’an 112:1–4 · Hafs ‘an ‘Asim reference (verify with Mushaf / quran.com)",
        ),
        VerifiedSurahCard(
            number = 113,
            name = "Al-Falaq",
            arabicName = "الفلق",
            ayahCount = 5,
            revelationType = "Makkan",
            arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾\n" +
                "مِن شَرِّ مَا خَلَقَ ﴿٢﴾\n" +
                "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾\n" +
                "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾\n" +
                "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾",
            englishMeaning = "Say, 'I seek refuge in the Lord of daybreak, From the evil of that which He created, And from the evil of darkness when it settles, And from the evil of the blowers in knots, And from the evil of an envier when he envies.'",
            chichewaOverview = "Pemphero loti Allāh atiteteze ku zoipa zosiyanasiyana ndi nsanje.",
            sourceNote = "Qur’an 113:1–5 · Hafs ‘an ‘Asim reference (verify with Mushaf / quran.com)",
        ),
        VerifiedSurahCard(
            number = 114,
            name = "An-Nas",
            arabicName = "الناس",
            ayahCount = 6,
            revelationType = "Makkan",
            arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n" +
                "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾\n" +
                "مَلِكِ النَّاسِ ﴿٢﴾\n" +
                "إِلَٰهِ النَّاسِ ﴿٣﴾\n" +
                "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾\n" +
                "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾\n" +
                "مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾",
            englishMeaning = "Say, 'I seek refuge in the Lord of mankind, The Sovereign of mankind, The God of mankind, From the evil of the retreating whisperer — Who whispers [evil] into the breasts of mankind — From among the jinn and mankind.'",
            chichewaOverview = "Pemphero la chitetezo kwa Mbuye, Mfumu, ndi Mulungu wa anthu onse.",
            sourceNote = "Qur’an 114:1–6 · Hafs ‘an ‘Asim reference (verify with Mushaf / quran.com)",
        ),
    )

    val dailyDuasAndDhikr: List<DuaDhikrItem> = listOf(
        DuaDhikrItem(
            id = "dua_knowledge",
            title = "Seeking Beneficial Knowledge",
            occasion = "Study & Learning",
            arabic = "رَبِّ زِدْنِي عِلْمًا",
            transliteration = "Rabbi zidni ‘ilma",
            englishMeaning = "My Lord, increase me in knowledge.",
            chichewaNote = "Ambuye wanga, ndionjezereni nzeru ndi chidziwitso chabwino.",
            sourceNote = "Qur’an — Surah Ta-Ha (20:114)",
        ),
        DuaDhikrItem(
            id = "dua_guidance",
            title = "Asking for Steadfast Guidance",
            occasion = "Daily Reflection",
            arabic = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا",
            transliteration = "Rabbana la tuzigh qulubana ba‘da idh hadaytana",
            englishMeaning = "Our Lord, let not our hearts deviate after You have guided us.",
            chichewaNote = "Ambuye wathu, musalole mitima yathu kupatuka mutatitsegulira njira yoyenera.",
            sourceNote = "Qur’an — Surah Al-Imran (3:8)",
        ),
        DuaDhikrItem(
            id = "dua_parents",
            title = "Mercy for Parents",
            occasion = "Family",
            arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-hamhuma kama rabbayani saghira",
            englishMeaning = "My Lord, have mercy upon them as they brought me up [when I was] small.",
            chichewaNote = "Ambuye wanga, achitireni chifundo makolo anga monga momwe anandilerera ndili wamng’ono.",
            sourceNote = "Qur’an — Surah Al-Isra (17:24)",
        ),
        DuaDhikrItem(
            id = "dua_good_world",
            title = "Good in This World & Hereafter",
            occasion = "General Du‘a",
            arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina ‘adhaban-nar",
            englishMeaning = "Our Lord, give us in this world [that which is] good and in the Hereafter [that which is] good and protect us from the punishment of the Fire.",
            chichewaNote = "Ambuye wathu, tipatseni zabwino pa dziko lapansi ndi m’tsogolo.",
            sourceNote = "Qur’an — Surah Al-Baqarah (2:201)",
        ),
        DuaDhikrItem(
            id = "dua_before_meal",
            title = "Before Eating",
            occasion = "Everyday",
            arabic = "بِسْمِ اللَّهِ",
            transliteration = "Bismillah",
            englishMeaning = "In the name of Allāh.",
            chichewaNote = "M’dzina la Allāh (musanayambe kudya).",
            sourceNote = "Established prophetic practice (verify wording at sunnah.com)",
        ),
        DuaDhikrItem(
            id = "dua_after_meal",
            title = "Gratitude After Meals",
            occasion = "Everyday",
            arabic = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah",
            englishMeaning = "All praise and thanks are due to Allāh.",
            chichewaNote = "Matamando onse ndi a Allāh (mukamaliza kudya kapena mutalandira zabwino).",
            sourceNote = "Qur’an & Sunnah remembrance",
        ),
        DuaDhikrItem(
            id = "dua_peace",
            title = "Greeting of Peace",
            occasion = "Community",
            arabic = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ",
            transliteration = "Assalamu Alaikum wa Rahmatullahi wa Barakatuh",
            englishMeaning = "Peace be upon you, and the mercy of Allāh and His blessings.",
            chichewaNote = "Mtendere, chifundo ndi madalitso a Allāh zikhale ndi inu.",
            sourceNote = "Established Islamic greeting",
        ),
    )

    val starterPacks: List<StarterPackSeed> = listOf(
        StarterPackSeed(
            id = "pack_atawhid_en",
            title = "ATAW-HID 7-Stage Complete Reader",
            category = "Guide",
            language = "EN",
            description = "Full offline study document containing all 7 ATAW-HID stages (Allāh, Tawheed, Ayat, Wahy, Hidayah, Itiba’a, Dawa’ah), learning objectives, and practical examples.",
            sourceEdition = "COAP Da’wah Curriculum — Edition 1.0 (Local Starter Pack)",
            fileName = "coap_atawhid_guide_en.txt",
            bundledTextContent = buildAtawhidGuideText(),
        ),
        StarterPackSeed(
            id = "pack_islam_beginners",
            title = "Beginner’s Guide to Islam",
            category = "Book",
            language = "EN",
            description = "Essential offline handbook covering Who is Allāh, the Five Pillars, Six Articles of Faith, Islamic Manners, and Beginner Q&A.",
            sourceEdition = "COAP Educational Starter — Edition 1.0 (Verified Outline)",
            fileName = "coap_beginners_islam_en.txt",
            bundledTextContent = buildModulePackText("islam"),
        ),
        StarterPackSeed(
            id = "pack_new_muslim",
            title = "New Muslim Welcome Companion",
            category = "Guide",
            language = "EN",
            description = "Gentle, compassionate offline guide with first steps after Shahadah, Wudu overview, Salah posture outline, and family guidance.",
            sourceEdition = "COAP New Muslim Support — Edition 1.0",
            fileName = "coap_new_muslim_en.txt",
            bundledTextContent = buildNewMuslimText(),
        ),
        StarterPackSeed(
            id = "pack_dawah_manual",
            title = "COAP Da’wah Ethics & Dialogue Manual",
            category = "Article",
            language = "EN",
            description = "Practical outreach manual grounded in Surah An-Nahl (16:125): wisdom, listening, respectful communication, and honest referrals.",
            sourceEdition = "COAP Da’wah Department — Edition 1.0",
            fileName = "coap_dawah_manual_en.txt",
            bundledTextContent = buildModulePackText("dawah"),
        ),
        StarterPackSeed(
            id = "pack_dua_quran_starter",
            title = "Daily Du’a, Dhikr & Short Surahs",
            category = "Starter Pack",
            language = "ALL",
            description = "Concise offline pocket reader with Al-Fatihah, Al-Ikhlas, Al-Falaq, An-Nas, and essential daily remembrances with EN/NY notes.",
            sourceEdition = "Hafs ‘an ‘Asim reference · COAP Starter Pack v1.0",
            fileName = "coap_dua_short_surahs.txt",
            bundledTextContent = buildDuaQuranPackText(),
        ),
        StarterPackSeed(
            id = "pack_chichewa_intro",
            title = "Chichewa: Zoyambirira za Chisilamu & ATAW-HID",
            category = "Guide",
            language = "NY",
            description = "Bukhu lachifupi la Chisilamu ndi magawo 7 a ATAW-HID m’Chichewa kuti muwerenge popanda intaneti.",
            sourceEdition = "COAP Chichewa Starter — Edition 1.0 (Zomba, Malawi)",
            fileName = "coap_chichewa_starter_ny.txt",
            bundledTextContent = buildChichewaStarterText(),
        ),
        StarterPackSeed(
            id = "pack_arabic_intro",
            title = "دليل مبادئ التوحيد وبرنامج ATAW-HID",
            category = "Guide",
            language = "AR",
            description = "ملخص تعريفي متاح دون إنترنت حول المبادئ الأساسية للإسلام ومراحل برنامج ATAW-HID السبع.",
            sourceEdition = "COAP الإصدار العربي الأولي — ١.٠",
            fileName = "coap_arabic_starter_ar.txt",
            bundledTextContent = buildArabicStarterText(),
        ),
    )

    private fun buildAtawhidGuideText(): String = buildString {
        appendLine("COAP | DA’AWATUL-RUSUL — ATAW-HID COMPLETE 7-STAGE READER")
        appendLine("Organisation: ${CoapIdentity.ORGANISATION}")
        appendLine("Motto: ${CoapIdentity.MOTTO}")
        appendLine("Edition: 1.0 (Offline Starter Pack)")
        appendLine("=".repeat(56))
        appendLine()
        AtawhidCurriculum.stages.forEach { stage ->
            appendLine("STAGE ${stage.number}: ${stage.letter} — ${stage.title} (${stage.arabicTitle})")
            appendLine(stage.subtitle)
            appendLine("-".repeat(48))
            appendLine(stage.overview)
            appendLine()
            appendLine("Learning Objectives:")
            stage.learningObjectives.forEach { appendLine("  • $it") }
            appendLine()
            stage.lessons.forEach { lesson ->
                appendLine("  [${lesson.title}]")
                lesson.arabicKey?.let { appendLine("  $it") }
                appendLine("  Summary: ${lesson.summary}")
                lesson.body.forEach { appendLine("  $it") }
                appendLine("  (${lesson.referenceNote})")
                appendLine()
            }
            appendLine("Practical Examples:")
            stage.practicalExamples.forEach { appendLine("  • $it") }
            appendLine()
        }
    }

    private fun buildModulePackText(moduleId: String): String {
        val mod = ModulesCatalog.byId(moduleId) ?: return ""
        return buildString {
            appendLine("COAP | DA’AWATUL-RUSUL — ${mod.title.uppercase()}")
            appendLine(mod.description)
            appendLine("Edition: 1.0 (Offline Starter Pack)")
            appendLine("=".repeat(56))
            appendLine()
            mod.sections.forEach { sec ->
                appendLine(sec.title)
                sec.subtitle?.let { appendLine(it) }
                sec.arabicAccent?.let { appendLine(it) }
                appendLine("-".repeat(40))
                sec.body.forEach { appendLine(it) }
                appendLine()
            }
        }
    }

    private fun buildNewMuslimText(): String = buildString {
        appendLine(buildModulePackText("new_muslim"))
        appendLine("STEP-BY-STEP WUDU (ABLUTION) SUMMARY")
        appendLine("-".repeat(40))
        ToolsCatalog.wuduSteps.forEach {
            appendLine("${it.step}. ${it.title} — ${it.instruction}")
        }
        appendLine()
        appendLine("STEP-BY-STEP SALAH (PRAYER) OUTLINE")
        appendLine("-".repeat(40))
        ToolsCatalog.salahSteps.forEach {
            appendLine("${it.step}. ${it.title} — ${it.instruction}")
        }
    }

    private fun buildDuaQuranPackText(): String = buildString {
        appendLine("COAP — ESSENTIAL SHORT SURAHS & DAILY DU‘A READER")
        appendLine(QURAN_EDITION_DISCLOSURE)
        appendLine("=".repeat(56))
        appendLine()
        verifiedShortSurahs.forEach { s ->
            appendLine("Surah ${s.number}: ${s.name} (${s.arabicName}) — ${s.revelationType}, ${s.ayahCount} Ayahs")
            appendLine(s.arabicText)
            appendLine("Meaning (EN): ${s.englishMeaning}")
            appendLine("Chichewa Note: ${s.chichewaOverview}")
            appendLine("Source: ${s.sourceNote}")
            appendLine()
        }
        appendLine("DAILY DU‘A & DHIKR")
        appendLine("=".repeat(56))
        dailyDuasAndDhikr.forEach { d ->
            appendLine("${d.title} [${d.occasion}]")
            appendLine(d.arabic)
            appendLine("Transliteration: ${d.transliteration}")
            appendLine("EN: ${d.englishMeaning}")
            appendLine("NY: ${d.chichewaNote}")
            appendLine("Source: ${d.sourceNote}")
            appendLine()
        }
    }

    private fun buildChichewaStarterText(): String = """
        COAP | DA’AWATUL-RUSUL — ZOYAMBIRIRA ZA CHISILAMU NDI ATAW-HID
        Chiyankhulo: Chichewa (Malawi)
        Mawu Oyamba: Kutsitsimutsa ndi Kugawana Choonadi
        ========================================================

        1. CHISILAMU NDI CHIYANI?
        Chisilamu ndi kudzichepetsa mwamtendere ku chifuniro cha Allāh, Mlengi Mmodzi Woona.

        2. MAGAWO 7 A ATAW-HID:
        - A — Allāh: Kumudziwa Mlengi Mmodzi wachifundo ndi wachilungamo.
        - T — Tawheed: Kupembedza Allāh Yekha popanda mphatikizo.
        - A — Ayat: Kuona zizindikiro za Allāh m’chilengedwe ndi m’Qur’an.
        - W — Wahy: Chivumbulutso choona chochokera kwa Allāh (Qur’an).
        - H — Hidayah: Kupempha chitsogozo cha njira yolunjika tsiku ndi tsiku.
        - I — Itiba’a: Kutsatira chitsanzo chabwino ndi chachifundo cha Mneneri Muhammad ﷺ.
        - D — Dawa’ah: Kugawana Chisilamu mwanzeru, khalidwe labwino ndi ulemu.

        Zindikirani: Pofuna kutsimikizira mawu enieni a Chialabu a Qur’an, yang’anani Mushaf wodalirika kapena quran.com ndipo funsani akatswiri oyenerera.
    """.trimIndent()

    private fun buildArabicStarterText(): String = """
        COAP | دعوة جميع الرسل — دليل مبادئ التوحيد وبرنامج ATAW-HID
        الشعار: إحياء الحق ومشاركته
        المقر: زومبا، ملاوي (مبادرة ناشئة قيد التسجيل الرسمي)
        ========================================================

        مراحل برنامج ATAW-HID السبع:
        1. A — الله (Allāh): معرفة الخالق الواحد الأحد الرحيم.
        2. T — التوحيد (Tawheed): إفراد الله بالعبادة والربوبية والأسماء والصفات.
        3. A — الآيات (Ayat): التأمل في آيات الله الكونية والقرآنية.
        4. W — الوحي (Wahy): الهداية الإلهية المحفوظة في القرآن الكريم.
        5. H — الهداية (Hidayah): سؤال الله الثبات على الصراط المستقيم.
        6. I — الاتباع (Itiba’a): اتباع هدي النبي محمد ﷺ بالرحمة والصدق والخلق الحسن.
        7. D — الدعوة (Dawa’ah): الدعوة إلى الله بالحكمة والموعظة الحسنة والاحترام.

        ملاحظة علمية: هذا الدليل للتعلم التأسيسي فقط؛ يرجى الرجوع إلى أهل العلم المؤهلين في المسائل الفقهية المعقدة.
    """.trimIndent()
}
