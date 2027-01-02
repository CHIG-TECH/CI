package com.example.data.model

object ToolsCatalog {
    val dailyReminders: List<DailyReminder> = listOf(
        DailyReminder(
            id = "dr1",
            title = "Start With Wisdom & Mercy",
            arabic = "ادْعُ إِلَىٰ سَبِيلِ رَبِّكَ بِالْحِكْمَةِ",
            message = "Invite to the way of your Lord with wisdom and good instruction, and argue with them in a way that is best.",
            sourceNote = "Qur’an — Surah An-Nahl (16:125)",
        ),
        DailyReminder(
            id = "dr2",
            title = "With Hardship Comes Ease",
            arabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
            message = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
            sourceNote = "Qur’an — Surah Ash-Sharh (94:5–6)",
        ),
        DailyReminder(
            id = "dr3",
            title = "Allāh Is Near",
            arabic = "فَإِنِّي قَرِيبٌ",
            message = "When My servants ask you concerning Me — indeed I am near. I respond to the invocation of the supplicant when he calls upon Me.",
            sourceNote = "Qur’an — Surah Al-Baqarah (2:186)",
        ),
        DailyReminder(
            id = "dr4",
            title = "Speak Gently",
            arabic = "وَقُولُوا لِلنَّاسِ حُسْنًا",
            message = "And speak to people good words — kindness opens hearts far wider than harshness.",
            sourceNote = "Qur’an — Surah Al-Baqarah (2:83)",
        ),
        DailyReminder(
            id = "dr5",
            title = "Gratitude Multiplies Good",
            arabic = "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
            message = "If you are grateful, I will surely increase you in favor.",
            sourceNote = "Qur’an — Surah Ibrahim (14:7)",
        ),
    )

    val tasbihPhrases: List<Pair<String, String>> = listOf(
        "سُبْحَانَ اللَّهِ" to "SubhanAllah — Glory be to Allāh",
        "الْحَمْدُ لِلَّهِ" to "Alhamdulillah — All praise is due to Allāh",
        "اللَّهُ أَكْبَرُ" to "Allahu Akbar — Allāh is the Greatest",
        "أَسْتَغْفِرُ اللَّهَ" to "Astaghfirullah — I seek Allāh’s forgiveness",
        "لَا إِلَٰهَ إِلَّا اللَّهُ" to "La ilaha illallah — None is worthy of worship except Allāh",
    )

    val wuduSteps: List<StepGuideItem> = listOf(
        StepGuideItem(1, "Intention & Bismillah", "بِسْمِ اللَّهِ", "Bismillah", "Set the silent intention in your heart to purify yourself for Allāh, then say 'Bismillah'."),
        StepGuideItem(2, "Wash Hands (3x)", null, null, "Wash both hands cleanly up to the wrists, including between the fingers."),
        StepGuideItem(3, "Rinse Mouth (3x)", null, null, "Swirl clean water gently in the mouth and spit it out."),
        StepGuideItem(4, "Rinse Nose (3x)", null, null, "Gently draw a little water into the nostrils with the right hand and clear with the left."),
        StepGuideItem(5, "Wash Face (3x)", null, null, "Wash the entire face from hairline to chin, and ear to ear."),
        StepGuideItem(6, "Wash Arms to Elbows (3x)", null, null, "Wash the right arm thoroughly from fingertips through the elbow, then the left arm."),
        StepGuideItem(7, "Wipe Head & Ears (1x)", null, null, "With damp hands, wipe gently over the head once, then wipe inside and behind the ears."),
        StepGuideItem(8, "Wash Feet to Ankles (3x)", null, null, "Wash the right foot thoroughly including ankles and between toes, then the left foot."),
    )

    val salahSteps: List<StepGuideItem> = listOf(
        StepGuideItem(1, "Intention & Facing Qiblah", null, null, "Stand calmly facing the Qiblah (direction of Makkah) with a sincere heart."),
        StepGuideItem(2, "Opening Takbir", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Raise both hands toward ears/shoulders to enter the prayer, then place right hand over left on chest/navel area."),
        StepGuideItem(3, "Recite Surah Al-Fatihah", "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "Alhamdulillahi Rabbil-‘Alamin", "Recite Surah Al-Fatihah quietly or aloud according to the prayer, followed by a short Surah in the first two units."),
        StepGuideItem(4, "Ruku (Bowing)", "سُبْحَانَ رَبِّيَ الْعَظِيمِ", "Subhana Rabbiyal-‘Azim (3x)", "Bow with a level back, hands resting on knees, calmly saying glory to your Almighty Lord."),
        StepGuideItem(5, "Stand Back Up", "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ", "Sami‘Allahu liman hamidah", "Rise upright saying 'Allāh hears those who praise Him', then 'Rabbana walakal-hamd'."),
        StepGuideItem(6, "Sujud (Prostration)", "سُبْحَانَ رَبِّيَ الْأَعْلَىٰ", "Subhana Rabbiyal-A‘la (3x)", "Prostrate calmly with forehead, nose, palms, knees, and toes grounded, saying glory to your Lord Most High."),
        StepGuideItem(7, "Sitting & Second Sujud", "رَبِّ اغْفِرْ لِي", "Rabbighfir li", "Sit briefly asking forgiveness, then perform a second peaceful prostration."),
        StepGuideItem(8, "Tashahhud & Tasleem", "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ", "Assalamu Alaikum wa Rahmatullah", "In the final sitting recite Tashahhud and salutations on the Prophet ﷺ, then turn head right and left concluding with peace."),
    )

    val generalQuiz: List<QuizQuestion> = listOf(
        QuizQuestion("gq1", "What does the acronym ATAW-HID stand for?", listOf(
            "Allāh, Tawheed, Ayat, Wahy, Hidayah, Itiba’a, Dawa’ah",
            "Adhan, Tafsir, Aql, Wudu, Hajj, Iman, Dua",
            "Arabic, Truth, Angels, World, History, Islam, Dhikr",
            "None of the above"
        ), 0, "ATAW-HID is COAP’s 7-stage structured learning framework."),
        QuizQuestion("gq2", "Where are COAP’s headquarters located?", listOf(
            "Zomba, Malawi", "Cairo, Egypt", "Kuala Lumpur, Malaysia", "London, UK"
        ), 0, "COAP was founded by Ibrahim Muhammad Chigono in 2023 in Zomba, Malawi."),
        QuizQuestion("gq3", "How many Pillars of Islam are there?", listOf("Three", "Five", "Six", "Seven"), 1,
            "The Five Pillars are Shahadah, Salah, Zakat, Sawm, and Hajj."),
        QuizQuestion("gq4", "How many Articles of Faith (Iman) are there?", listOf("Four", "Five", "Six", "Eight"), 2,
            "Belief in Allāh, Angels, Books, Prophets, Day of Judgment, and Divine Decree."),
        QuizQuestion("gq5", "Which Surah opens every Salah (prayer)?", listOf(
            "Surah Al-Fatihah (1)", "Surah Al-Falaq (113)", "Surah An-Nas (114)", "Surah Al-Kawthar (108)"
        ), 0, "Surah Al-Fatihah is the opening chapter recited in every unit (rak‘ah) of Salah."),
        QuizQuestion("gq6", "Which approach reflects COAP’s Da’wah ethics?", listOf(
            "Pressure and debate winning", "Wisdom, good character, honesty, and respect", "Hiding sources", "Refusing questions"
        ), 1, "Guided by Surah An-Nahl (16:125), Da’wah is always shared with wisdom and respect."),
    )

    val starterSurahs: List<LibrarySurahItem> = listOf(
        LibrarySurahItem(1, "Al-Fatihah", "الفاتحة", 7, "Makkan"),
        LibrarySurahItem(36, "Ya-Sin", "يس", 83, "Makkan"),
        LibrarySurahItem(55, "Ar-Rahman", "الرحمن", 78, "Madinan"),
        LibrarySurahItem(67, "Al-Mulk", "الملك", 30, "Makkan"),
        LibrarySurahItem(93, "Ad-Duhaa", "الضحى", 11, "Makkan"),
        LibrarySurahItem(94, "Ash-Sharh", "الشرح", 8, "Makkan"),
        LibrarySurahItem(95, "At-Tin", "التين", 8, "Makkan"),
        LibrarySurahItem(97, "Al-Qadr", "القدر", 5, "Makkan"),
        LibrarySurahItem(103, "Al-Asr", "العصر", 3, "Makkan"),
        LibrarySurahItem(105, "Al-Fil", "الفيل", 5, "Makkan"),
        LibrarySurahItem(108, "Al-Kawthar", "الكوثر", 3, "Makkan"),
        LibrarySurahItem(109, "Al-Kafirun", "الكافرون", 6, "Makkan"),
        LibrarySurahItem(110, "An-Nasr", "النصر", 3, "Madinan"),
        LibrarySurahItem(112, "Al-Ikhlas", "الإخلاص", 4, "Makkan"),
        LibrarySurahItem(113, "Al-Falaq", "الفلق", 5, "Makkan"),
        LibrarySurahItem(114, "An-Nas", "الناس", 6, "Makkan"),
    )
}
