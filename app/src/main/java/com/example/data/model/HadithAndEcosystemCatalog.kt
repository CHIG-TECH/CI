package com.example.data.model

data class HadithCollectionInfo(
    val id: String,
    val name: String,
    val arabicName: String,
    val compiler: String,
    val description: String,
)

data class HadithEntry(
    val id: String,
    val collectionId: String,
    val collectionName: String,
    val reference: String,
    val grade: String,
    val category: String,
    val arabicText: String,
    val englishText: String,
    val chichewaNote: String,
    val briefExplanation: String,
    val verificationNote: String,
)

data class IslamicEventItem(
    val id: String,
    val title: String,
    val hijriMonth: String,
    val dateStatus: String, // "Calculated Estimate" or "Official Announcement Required"
    val description: String,
    val category: String,
    val defaultTimeLabel: String,
    val guidanceNote: String,
)

data class CommunityPostSeed(
    val id: String,
    val category: String,
    val authorLabel: String,
    val title: String,
    val body: String,
    val answerNote: String,
)

data class LibraryCategoryItem(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val summary: String,
    val linkedModuleId: String,
)

data class LegalDocumentSection(
    val id: String,
    val heading: String,
    val body: String,
)

object HadithAndEcosystemCatalog {

    const val HADITH_SOURCE_DISCLOSURE =
        "Selected foundational narrations are included offline with collection references for study. Always verify full chains, numbering editions, and scholarly explanations via sunnah.com or a qualified teacher."

    val sixCanonicalCollections: List<HadithCollectionInfo> = listOf(
        HadithCollectionInfo("bukhari", "Sahih al-Bukhari", "صحيح البخاري", "Imam Muhammad ibn Isma‘il al-Bukhari", "Widely regarded as the most authentic compilation of Hadith."),
        HadithCollectionInfo("muslim", "Sahih Muslim", "صحيح مسلم", "Imam Muslim ibn al-Hajjaj", "Second of the two Sahih collections, renowned for precise arrangement."),
        HadithCollectionInfo("abudawud", "Sunan Abi Dawud", "سنن أبي داود", "Imam Abu Dawud as-Sijistani", "Major Sunan collection emphasizing rulings (fiqh) and prophetic practice."),
        HadithCollectionInfo("tirmidhi", "Jami‘ at-Tirmidhi", "جامع الترمذي", "Imam Abu ‘Isa at-Tirmidhi", "Known for grading notes and summarizing scholarly opinions."),
        HadithCollectionInfo("nasai", "Sunan an-Nasa’i", "سنن النسائي", "Imam Ahmad an-Nasa’i", "Celebrated for strict narrator criteria and chapters on worship."),
        HadithCollectionInfo("ibnmajah", "Sunan Ibn Majah", "سنن ابن ماجه", "Imam Ibn Majah al-Qazwini", "Sixth of the canonical Kutub al-Sittah compilations."),
    )

    val hadithCategories: List<String> = listOf(
        "All",
        "Sincerity",
        "Knowledge",
        "Character",
        "Brotherhood",
        "Da‘wah",
        "Mercy",
    )

    val verifiedHadiths: List<HadithEntry> = listOf(
        HadithEntry(
            id = "hd_bukhari_1",
            collectionId = "bukhari",
            collectionName = "Sahih al-Bukhari",
            reference = "Book 1, Hadith 1",
            grade = "Sahih",
            category = "Sincerity",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            englishText = "Actions are judged by intentions, and every person will have what they intended.",
            chichewaNote = "Ntchito zimayesedwa ndi zolinga za mtima, ndipo aliyense adzalandira malinga ndi chifuniro chake.",
            briefExplanation = "Every act of learning, worship, and Da‘wah begins with sincere intention (ikhlas) for Allāh alone.",
            verificationNote = "Sahih al-Bukhari 1 · Cross-check at sunnah.com",
        ),
        HadithEntry(
            id = "hd_bukhari_5027",
            collectionId = "bukhari",
            collectionName = "Sahih al-Bukhari",
            reference = "Book 66, Hadith 49 (5027)",
            grade = "Sahih",
            category = "Knowledge",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            englishText = "The best among you are those who learn the Qur’an and teach it.",
            chichewaNote = "Wabwino kwambiri pakati panu ndi amene amaphunzira Qur’an ndi kuyiphunzitsa ena.",
            briefExplanation = "Encourages lifelong study of the Qur’an and gentle, accurate sharing with others.",
            verificationNote = "Sahih al-Bukhari 5027 · Cross-check at sunnah.com",
        ),
        HadithEntry(
            id = "hd_bukhari_13",
            collectionId = "bukhari",
            collectionName = "Sahih al-Bukhari",
            reference = "Book 2, Hadith 6 (13)",
            grade = "Sahih",
            category = "Brotherhood",
            arabicText = "لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ",
            englishText = "None of you truly believes until he loves for his brother what he loves for himself.",
            chichewaNote = "Palibe amene ali ndi chikhulupiriro chokwanira mpaka atafunira m’bale wake zabwino zomwe amadzifunira yekha.",
            briefExplanation = "True faith nurtures compassion, generosity, and goodwill toward fellow community members.",
            verificationNote = "Sahih al-Bukhari 13 · Also Sahih Muslim 45",
        ),
        HadithEntry(
            id = "hd_muslim_2588",
            collectionId = "muslim",
            collectionName = "Sahih Muslim",
            reference = "Book 45, Hadith 90 (2588)",
            grade = "Sahih",
            category = "Character",
            arabicText = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلَّا عِزًّا",
            englishText = "Charity does not decrease wealth, and Allāh increases a servant who forgives only in honor.",
            chichewaNote = "Sadaqah sichichepetsa chuma, ndipo Allāh amakulitsa ulemu wa kapolo amene amakhululukira ena.",
            briefExplanation = "Highlights generosity, forgiveness, and humility as lasting sources of dignity.",
            verificationNote = "Sahih Muslim 2588 · Cross-check at sunnah.com",
        ),
        HadithEntry(
            id = "hd_muslim_2699",
            collectionId = "muslim",
            collectionName = "Sahih Muslim",
            reference = "Book 48, Hadith 50 (2699)",
            grade = "Sahih",
            category = "Knowledge",
            arabicText = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
            englishText = "Whoever follows a path in pursuit of knowledge, Allāh makes easy for him a path to Paradise.",
            chichewaNote = "Aliyense amene atsatira njira yofuna chidziwitso, Allāh amamupeputsa njira yopita ku Jannah.",
            briefExplanation = "Encourages consistent, humble learning at every age — including offline self-study.",
            verificationNote = "Sahih Muslim 2699 · Cross-check at sunnah.com",
        ),
        HadithEntry(
            id = "hd_bukhari_69",
            collectionId = "bukhari",
            collectionName = "Sahih al-Bukhari",
            reference = "Book 3, Hadith 11 (69)",
            grade = "Sahih",
            category = "Da‘wah",
            arabicText = "يَسِّرُوا وَلَا تُعَسِّرُوا، وَبَشِّرُوا وَلَا تُنَفِّرُوا",
            englishText = "Make things easy and do not make them difficult; give glad tidings and do not drive people away.",
            chichewaNote = "Peputsani zinthu osati kuzivutitsa; lenzani nkhani zolimbikitsa osati kuthamangitsa anthu.",
            briefExplanation = "Core prophetic principle for Da‘wah, teaching beginners, and supporting new Muslims.",
            verificationNote = "Sahih al-Bukhari 69 · Also Sahih Muslim 1734",
        ),
        HadithEntry(
            id = "hd_tirmidhi_1924",
            collectionId = "tirmidhi",
            collectionName = "Jami‘ at-Tirmidhi",
            reference = "Book 27, Hadith 30 (1924)",
            grade = "Hasan Sahih",
            category = "Mercy",
            arabicText = "الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَنُ، ارْحَمُوا مَنْ فِي الْأَرْضِ يَرْحَمْكُمْ مَنْ فِي السَّمَاءِ",
            englishText = "The merciful are shown mercy by the Most Merciful. Show mercy to those on earth, and the One in the heavens will show mercy to you.",
            chichewaNote = "Anthu achifundo amaonetsedwa chifundo ndi Allāh Wachifundo. Chitani chifundo pa dziko lapansi.",
            briefExplanation = "Mercy toward family, neighbors, and all creation is a hallmark of prophetic character.",
            verificationNote = "Jami‘ at-Tirmidhi 1924 · Also Sunan Abi Dawud 4941",
        ),
        HadithEntry(
            id = "hd_abudawud_4941",
            collectionId = "abudawud",
            collectionName = "Sunan Abi Dawud",
            reference = "Book 43, Hadith 169 (4941)",
            grade = "Sahih",
            category = "Mercy",
            arabicText = "لَا يَرْحَمُ اللَّهُ مَنْ لَا يَرْحَمُ النَّاسَ",
            englishText = "Allāh does not show mercy to the one who does not show mercy to people.",
            chichewaNote = "Allāh samachitira chifundo munthu amene sachitira chifundo anthu ena.",
            briefExplanation = "Calls believers to kindness in speech, leadership, and community service.",
            verificationNote = "Sunan Abi Dawud 4941 (parallel Sahih al-Bukhari 7376)",
        ),
        HadithEntry(
            id = "hd_nasai_4995",
            collectionId = "nasai",
            collectionName = "Sunan an-Nasa’i",
            reference = "Book 47, Hadith 11 (4995)",
            grade = "Sahih",
            category = "Character",
            arabicText = "الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ",
            englishText = "A Muslim is the one from whose tongue and hand the Muslims are safe.",
            chichewaNote = "Msilamu woona ndi amene anthu ena amakhala otetezeka ku mawu ake ndi ntchito zake.",
            briefExplanation = "Practical guidance for peaceful speech both in person and in online communities.",
            verificationNote = "Sunan an-Nasa’i 4995 · Cross-check at sunnah.com",
        ),
        HadithEntry(
            id = "hd_ibnmajah_224",
            collectionId = "ibnmajah",
            collectionName = "Sunan Ibn Majah",
            reference = "Introduction, Hadith 224",
            grade = "Sahih (chain debated; graded Sahih by al-Albani)",
            category = "Knowledge",
            arabicText = "طَلَبُ الْعِلْمِ فَرِيضَةٌ عَلَى كُلِّ مُسْلِمٍ",
            englishText = "Seeking knowledge is an obligation upon every Muslim.",
            chichewaNote = "Kufuna chidziwitso choyenera ndi udindo pa Msilamu aliyense.",
            briefExplanation = "Reminds both women and men of their shared duty to learn core beliefs and worship.",
            verificationNote = "Sunan Ibn Majah 224 · Cross-check scholarly grading at sunnah.com",
        ),
    )

    val hijriMonths: List<String> = listOf(
        "1. Muharram", "2. Safar", "3. Rabi‘ al-Awwal", "4. Rabi‘ al-Thani",
        "5. Jumada al-Ula", "6. Jumada al-Thani", "7. Rajab", "8. Sha‘ban",
        "9. Ramadan", "10. Shawwal", "11. Dhu al-Qi‘dah", "12. Dhu al-Hijjah",
    )

    val upcomingEvents: List<IslamicEventItem> = listOf(
        IslamicEventItem(
            id = "evt_ramadan",
            title = "Month of Ramadan — Fasting & Qur’an Reflection",
            hijriMonth = "9. Ramadan",
            dateStatus = "Official Announcement Required",
            description = "Prepare spiritually with daily Qur’an reading goals, Charity reminders, and Tarawih study checklists. Exact start date follows confirmed local moon sighting / official Islamic authority announcement.",
            category = "Seasonal",
            defaultTimeLabel = "05:00",
            guidanceNote = "Calculated Hijri calendars may differ by 1–2 days from official sighting.",
        ),
        IslamicEventItem(
            id = "evt_eid_fitr",
            title = "Eid al-Fitr Community Greeting & Gratitude",
            hijriMonth = "10. Shawwal (1st)",
            dateStatus = "Official Announcement Required",
            description = "Celebration concluding Ramadan. Give Zakat al-Fitr before Eid prayer and connect with family and neighbors.",
            category = "Eid",
            defaultTimeLabel = "07:30",
            guidanceNote = "Confirm exact prayer time and venue with your local masjid.",
        ),
        IslamicEventItem(
            id = "evt_dhul_hijjah",
            title = "First 10 Days of Dhu al-Hijjah & Day of ‘Arafah",
            hijriMonth = "12. Dhu al-Hijjah",
            dateStatus = "Official Announcement Required",
            description = "Days of heightened remembrance, charity, and Hajj reflection followed by Eid al-Adha.",
            category = "Hajj",
            defaultTimeLabel = "06:00",
            guidanceNote = "Verify exact dates via official announcements in your region.",
        ),
        IslamicEventItem(
            id = "evt_atawhid_circle",
            title = "Weekly ATAW-HID Study Reflection Circle",
            hijriMonth = "Every Week (Self-Paced)",
            dateStatus = "Calculated Estimate",
            description = "Review one ATAW-HID stage lesson, write a short personal reflection note, and complete the self-check quiz.",
            category = "Learning",
            defaultTimeLabel = "19:00",
            guidanceNote = "Offline-friendly personal study reminder saved on your device.",
        ),
        IslamicEventItem(
            id = "evt_friday_kahf",
            title = "Friday Sunnah Reminder: Salawat & Surah Al-Kahf",
            hijriMonth = "Every Friday (Jumu‘ah)",
            dateStatus = "Calculated Estimate",
            description = "Set a gentle weekly reminder for Jumu‘ah preparation, sending peace upon the Prophet ﷺ, and reading Surah Al-Kahf.",
            category = "Weekly",
            defaultTimeLabel = "09:00",
            guidanceNote = "Adjust reminder timing to match your local Jumu‘ah schedule.",
        ),
    )

    val libraryCategories: List<LibraryCategoryItem> = listOf(
        LibraryCategoryItem("lib_quran", "Qur’an", "القرآن", "Short Surahs, 114-Surah index, and tafsir references", "education"),
        LibraryCategoryItem("lib_hadith", "Hadith", "الحديث", "Six canonical collections with graded foundational narrations", "education"),
        LibraryCategoryItem("lib_aqeedah", "Aqeedah", "العقيدة", "Core Tawheed & Articles of Faith via ATAW-HID", "islam"),
        LibraryCategoryItem("lib_fiqh", "Fiqh", "الفقه", "Wudu, Salah, fasting, and everyday worship outlines", "islam"),
        LibraryCategoryItem("lib_seerah", "Seerah", "السيرة", "Merciful character & prophetic mission overview", "islam"),
        LibraryCategoryItem("lib_dawah", "Da‘wah", "الدعوة", "Wisdom, dialogue ethics, and outreach brochures", "dawah"),
        LibraryCategoryItem("lib_new_muslim", "New Muslim", "المسلم الجديد", "Gentle welcome guide, Shahadah steps & FAQs", "new_muslim"),
        LibraryCategoryItem("lib_family", "Family & Youth", "الأسرة والشباب", "Respecting parents, youth manners & community care", "community"),
        LibraryCategoryItem("lib_arabic", "Arabic", "اللغة العربية", "Essential phrases, script reading & key terms", "education"),
        LibraryCategoryItem("lib_children", "Children", "الأطفال", "Simple beginner stories and daily du‘a reminders", "education"),
    )

    val communityGuidelines: List<String> = listOf(
        "Speak with wisdom, kindness, and mutual respect (Surah An-Nahl 16:125).",
        "Never alter or fabricate Qur’anic verses or Hadith narrations; always include citations.",
        "Respect beginners and New Muslims — avoid harshness, ridicule, or sectarian insults.",
        "Protect personal privacy: do not share phone numbers, addresses, or private family disputes publicly.",
        "Flag inaccurate, harmful, or disrespectful posts for moderator review.",
    )

    val communityFaqs: List<CommunityPostSeed> = listOf(
        CommunityPostSeed(
            id = "cm_1",
            category = "Beginner Q&A",
            authorLabel = "COAP Learning Team",
            title = "How do I start learning Islam step by step?",
            body = "Begin with the ATAW-HID 7-stage pathway, then practice Al-Fatihah, Wudu, and one daily du‘a consistently.",
            answerNote = "Verified offline guide · Open Modules → New Muslim or ATAW-HID tab.",
        ),
        CommunityPostSeed(
            id = "cm_2",
            category = "Study Groups",
            authorLabel = "Zomba Study Circle",
            title = "Reading together with family or youth",
            body = "Use the Offline Download Centre to share starter packs and discuss one daily reminder after Maghrib or on weekends.",
            answerNote = "Note: Live multi-user chat requires an online cloud backend (currently offline/local mode).",
        ),
        CommunityPostSeed(
            id = "cm_3",
            category = "Arabic & Qur’an",
            authorLabel = "Qur’an Centre",
            title = "Which Mushaf reading does this app reference?",
            body = "All bundled short-Surah references follow Hafs ‘an ‘Asim. Always confirm recitation with a printed Mushaf and qualified teacher.",
            answerNote = "Source attribution verified · No AI-generated scripture.",
        ),
    )

    val newMuslimChecklist: List<String> = listOf(
        "Take things gently — Islam is learned step by step without overwhelming pressure.",
        "Practice the meaning and pronunciation of the Shahadah in your own time.",
        "Learn Wudu (ablution) and the basic movements of the five daily prayers (Salah).",
        "Memorize Surah Al-Fatihah and short Surahs (Al-Ikhlas, Al-Falaq, An-Nas).",
        "Connect safely with trusted local mentors or COAP support via email/WhatsApp — participation is always voluntary.",
    )

    val prayerCalcMethods: List<String> = listOf(
        "Muslim World League (MWL)",
        "ISNA (North America)",
        "Umm al-Qura (Makkah)",
        "Egyptian General Authority",
        "Local Masjid Timetable (Recommended)",
    )

    val privacyPolicySections: List<LegalDocumentSection> = listOf(
        LegalDocumentSection(
            "pp_1",
            "1. Local-First Data Storage",
            "Your learning progress, bookmarks, notes, reminders, downloads, and account records are stored privately inside your device's encrypted app sandbox (Room SQLite + DataStore). COAP does not sell personal data or request broad photo/storage permissions.",
        ),
        LegalDocumentSection(
            "pp_2",
            "2. Optional Online Sync & Admin Portal",
            "Because cloud backend provisioning is optional and not currently connected, synchronization between Android and the Web Admin Portal uses user-initiated JSON bundles (coap-ecosystem-bundle-v1) stripped of password hashes and recovery secrets.",
        ),
        LegalDocumentSection(
            "pp_3",
            "3. Account Security & Deletion",
            "Accounts use salted multi-round SHA-256 passphrase hashing and one-time recovery codes. You may permanently delete your personal account from My Account after passphrase confirmation (last active Super Administrator is protected).",
        ),
        LegalDocumentSection(
            "pp_4",
            "4. Religious Text Integrity",
            "Qur’anic references and cited Hadith are strictly curated from verified printed/standard editions. AI features never substitute for scholarly fatwa or Mushaf verification.",
        ),
    )

    val termsSections: List<LegalDocumentSection> = listOf(
        LegalDocumentSection(
            "tm_1",
            "1. Educational Purpose",
            "COAP | DA’AWATUL-RUSUL provides authentic introductory Islamic education, Da‘wah materials, and personal study tools. Complex legal, medical, or family rulings should always be referred to qualified scholars and professionals.",
        ),
        LegalDocumentSection(
            "tm_2",
            "2. Respectful Use & Community Standards",
            "Users agree to use COAP resources respectfully, refrain from misrepresenting scripture, and uphold dignity toward learners, youth, and New Muslims.",
        ),
        LegalDocumentSection(
            "tm_3",
            "3. Organisational Status Disclosure",
            CoapIdentity.STATUS_DISCLOSURE,
        ),
        LegalDocumentSection(
            "tm_4",
            "4. Contact & Support",
            "Questions, feedback, or deletion/correction requests: ${CoapIdentity.EMAIL} · WhatsApp: ${CoapIdentity.WHATSAPP_DISPLAY} · ${CoapIdentity.HEADQUARTERS}.",
        ),
    )

    fun dailyHadithForDay(dayOfYear: Int): HadithEntry =
        verifiedHadiths[((dayOfYear % verifiedHadiths.size) + verifiedHadiths.size) % verifiedHadiths.size]
}
