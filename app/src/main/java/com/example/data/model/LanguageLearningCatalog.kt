package com.example.data.model

/**
 * Original COAP Language Learning Centre curriculum covering:
 * - Arabic (Beginner, Intermediate, Advanced)
 * - English (Beginner, Intermediate, Advanced)
 * - Chichewa / Nyanja (Beginner, Intermediate, Advanced)
 * - Islamic Arabic Programme (Alphabet, Pronunciation, Expressions, Qur'anic Vocabulary, Verified Reading)
 *
 * Authentic Arabic Qur'anic and Islamic phrases are preserved accurately with verified source notes.
 */
enum class ExerciseType(val label: String) {
    MULTIPLE_CHOICE("Multiple Choice"),
    FILL_IN_GAP("Fill in the Gap"),
    WORD_MATCH("Word Matching"),
    SENTENCE_ORDER("Sentence Arrangement"),
    TRANSLATION("Translation"),
    SPELLING("Spelling"),
    LISTENING("Listening & Pronunciation"),
    READING_COMPREHENSION("Reading Comprehension"),
    GRAMMAR("Grammar"),
    CONVERSATION("Conversation Practice"),
}

data class MatchPair(val prompt: String, val answer: String)

data class LanguageExercise(
    val id: String,
    val type: ExerciseType,
    val prompt: String,
    val promptArabic: String? = null,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val wordBank: List<String> = emptyList(),
    val expectedOrder: List<String> = emptyList(),
    val matchPairs: List<MatchPair> = emptyList(),
    val speakText: String? = null,
    val speakLangCode: String = "ar",
    val explanation: String,
)

data class LanguageLesson(
    val id: String,
    val programmeCode: String,
    val level: LearningLevel,
    val title: String,
    val summary: String,
    val objective: String,
    val xpReward: Int = 15,
    val isVerifiedSource: Boolean = false,
    val sourceNote: String = "",
    val vocabList: List<Pair<String, String>> = emptyList(),
    val exercises: List<LanguageExercise> = emptyList(),
)

data class LanguageProgramme(
    val code: String,
    val title: String,
    val nativeTitle: String,
    val subtitle: String,
    val badge: String,
    val isRtl: Boolean,
    val isIslamicTrack: Boolean = false,
)

data class LearningBadge(
    val id: String,
    val title: String,
    val description: String,
    val requiredCondition: (totalXp: Int, lessonsDone: Int, streak: Int, islamicDone: Int) -> Boolean,
)

object LanguageLearningCatalog {
    val programmes: List<LanguageProgramme> = listOf(
        LanguageProgramme(
            code = "islamic_ar",
            title = "Islamic Arabic",
            nativeTitle = "العربية الإسلامية",
            subtitle = "Alphabet, Harakat, core expressions, Qur’anic vocabulary & terminology",
            badge = "Verified Track",
            isRtl = true,
            isIslamicTrack = true,
        ),
        LanguageProgramme(
            code = "ar",
            title = "Arabic",
            nativeTitle = "العربية",
            subtitle = "Greetings, daily conversation, grammar, reading & Da’wah fluency",
            badge = "RTL Language",
            isRtl = true,
        ),
        LanguageProgramme(
            code = "en",
            title = "English",
            nativeTitle = "English",
            subtitle = "Foundations, clear expression, reading comprehension & respectful dialogue",
            badge = "Global",
            isRtl = false,
        ),
        LanguageProgramme(
            code = "ny",
            title = "Chichewa (Nyanja)",
            nativeTitle = "Chichewa",
            subtitle = "Everyday Malawi greetings, grammar, Islamic terms & community Da’wah",
            badge = "Malawi",
            isRtl = false,
        ),
    )

    val badges: List<LearningBadge> = listOf(
        LearningBadge("first_step", "First Step", "Complete your first language lesson") { _, done, _, _ -> done >= 1 },
        LearningBadge("xp_50", "Dedicated Learner", "Earn 50 XP across any language programme") { xp, _, _, _ -> xp >= 50 },
        LearningBadge("xp_150", "Knowledge Seeker", "Earn 150 XP through practice and quizzes") { xp, _, _, _ -> xp >= 150 },
        LearningBadge("streak_3", "Steady Rhythm", "Maintain a 3-day learning streak") { _, _, streak, _ -> streak >= 3 },
        LearningBadge("islamic_starter", "Sacred Script Starter", "Complete 2 Islamic Arabic lessons") { _, _, _, islamic -> islamic >= 2 },
        LearningBadge("polyglot_5", "Bridge Builder", "Complete 5 total language lessons") { _, done, _, _ -> done >= 5 },
    )

    val lessons: List<LanguageLesson> = listOf(
        // === ISLAMIC ARABIC PROGRAMME ===
        LanguageLesson(
            id = "iar_beg_1",
            programmeCode = "islamic_ar",
            level = LearningLevel.BEGINNER,
            title = "Arabic Alphabet & Vowel Marks (Harakat)",
            summary = "Recognize foundational letters and Fathah, Kasrah, and Dammah pronunciation.",
            objective = "Identify key Arabic letters and short vowel markings accurately.",
            xpReward = 20,
            isVerifiedSource = true,
            sourceNote = "Standard classical Arabic orthography (verified classroom baseline).",
            vocabList = listOf("أ" to "Alif — /a/", "ب" to "Bā’ — /b/", "ت" to "Tā’ — /t/", "بَ" to "Fathah — 'ba'", "بِ" to "Kasrah — 'bi'", "بُ" to "Dammah — 'bu'"),
            exercises = listOf(
                LanguageExercise(
                    id = "iar_1_q1",
                    type = ExerciseType.LISTENING,
                    prompt = "Listen to the Arabic vowel sound and choose the matching mark placed ABOVE a letter for the short 'a' sound.",
                    promptArabic = "بَ",
                    options = listOf("Fathah (ـَ)", "Kasrah (ـِ)", "Dammah (ـُ)", "Sukun (ـْ)"),
                    correctAnswer = "Fathah (ـَ)",
                    speakText = "بَ",
                    speakLangCode = "ar",
                    explanation = "Fathah (ـَ) is a short diagonal stroke written above a letter producing a short 'a' sound, as in 'ba'.",
                ),
                LanguageExercise(
                    id = "iar_1_q2",
                    type = ExerciseType.WORD_MATCH,
                    prompt = "Match each Arabic letter or mark with its correct name.",
                    matchPairs = listOf(
                        MatchPair("أ", "Alif"),
                        MatchPair("ب", "Bā’"),
                        MatchPair("ـِ", "Kasrah (short 'i')"),
                    ),
                    explanation = "Matching letters with their phonetic names builds accurate Qur’anic reading fluency.",
                ),
                LanguageExercise(
                    id = "iar_1_q3",
                    type = ExerciseType.MULTIPLE_CHOICE,
                    prompt = "Which direction is Arabic written and read?",
                    options = listOf("Right to Left (RTL)", "Left to Right (LTR)", "Top to Bottom only", "Either direction"),
                    correctAnswer = "Right to Left (RTL)",
                    explanation = "Arabic script flows naturally from right to left across the line.",
                ),
            ),
        ),
        LanguageLesson(
            id = "iar_beg_2",
            programmeCode = "islamic_ar",
            level = LearningLevel.BEGINNER,
            title = "Core Islamic Expressions",
            summary = "Understand and pronounce everyday blessed expressions accurately.",
            objective = "Use Bismillah, Alhamdulillah, SubhanAllah, and Assalamu Alaikum with understanding.",
            xpReward = 20,
            isVerifiedSource = true,
            sourceNote = "Verified authentic Prophetic greetings and adhkar.",
            vocabList = listOf(
                "بِسْمِ اللّٰهِ" to "In the name of Allāh",
                "الْحَمْدُ لِلّٰهِ" to "All praise is due to Allāh",
                "سُبْحَانَ اللّٰهِ" to "Glory be to Allāh",
                "السَّلَامُ عَلَيْكُمْ" to "Peace be upon you",
            ),
            exercises = listOf(
                LanguageExercise(
                    id = "iar_2_q1",
                    type = ExerciseType.TRANSLATION,
                    prompt = "What is the meaning of this authentic Islamic greeting?",
                    promptArabic = "السَّلَامُ عَلَيْكُمْ",
                    options = listOf("Peace be upon you", "Good night", "Thank you very much", "See you tomorrow"),
                    correctAnswer = "Peace be upon you",
                    speakText = "السلام عليكم",
                    speakLangCode = "ar",
                    explanation = "Assalamu Alaikum literally conveys a prayer for peace upon the one you greet.",
                ),
                LanguageExercise(
                    id = "iar_2_q2",
                    type = ExerciseType.FILL_IN_GAP,
                    prompt = "Complete the Islamic reply to 'Assalamu Alaikum': Wa Alaikum ____",
                    options = listOf("as-Salam", "al-Kitab", "ad-Dunya", "al-Qalam"),
                    correctAnswer = "as-Salam",
                    explanation = "We reply 'Wa Alaikum as-Salam' (And upon you be peace), or the fuller Sunnah greeting.",
                ),
                LanguageExercise(
                    id = "iar_2_q3",
                    type = ExerciseType.WORD_MATCH,
                    prompt = "Match each Arabic expression to its accurate meaning.",
                    matchPairs = listOf(
                        MatchPair("بِسْمِ اللّٰهِ", "In the name of Allāh"),
                        MatchPair("الْحَمْدُ لِلّٰهِ", "All praise is due to Allāh"),
                        MatchPair("سُبْحَانَ اللّٰهِ", "Glory be to Allāh"),
                    ),
                    explanation = "Remembering Allāh with these phrases anchors daily speech in gratitude and mindfulness.",
                ),
            ),
        ),
        LanguageLesson(
            id = "iar_int_1",
            programmeCode = "islamic_ar",
            level = LearningLevel.INTERMEDIATE,
            title = "High-Frequency Qur’anic Vocabulary",
            summary = "Learn recurring words in Surah Al-Fatihah with authentic preserved Arabic.",
            objective = "Recognize Rabb, Rahmah, Hidayah, and Sirat in context.",
            xpReward = 25,
            isVerifiedSource = true,
            sourceNote = "Verified vocabulary from Surah Al-Fatihah (1:1–7); Arabic text preserved intact.",
            vocabList = listOf("رَبّ" to "Lord / Sustainer", "الرَّحْمَٰن" to "The Most Merciful", "الصِّرَاط" to "The Path", "هِدَايَة" to "Guidance"),
            exercises = listOf(
                LanguageExercise(
                    id = "iar_int_q1",
                    type = ExerciseType.READING_COMPREHENSION,
                    prompt = "In Surah Al-Fatihah, what does the recurring key word mean?",
                    promptArabic = "الصِّرَاطَ الْمُسْتَقِيمَ",
                    options = listOf("The Straight Path", "The Bright Sky", "The Great Mountain", "The Deep Sea"),
                    correctAnswer = "The Straight Path",
                    speakText = "الصراط المستقيم",
                    speakLangCode = "ar",
                    explanation = "As-Sirat al-Mustaqim (1:6) refers to the Straight Path of truth and guidance.",
                ),
                LanguageExercise(
                    id = "iar_int_q2",
                    type = ExerciseType.SPELLING,
                    prompt = "Type the transliterated Islamic term meaning 'Divine Guidance' (7 letters, starts with H).",
                    correctAnswer = "hidayah",
                    explanation = "Hidayah (الهداية) means guidance from Allāh leading to the Straight Path.",
                ),
            ),
        ),
        LanguageLesson(
            id = "iar_adv_1",
            programmeCode = "islamic_ar",
            level = LearningLevel.ADVANCED,
            title = "Islamic Terminology & Scholarly Accuracy",
            summary = "Distinguish authentic Qur’anic Arabic from translation and explain Tawheed precisely.",
            objective = "Master core Islamic terminology definitions in Arabic and English.",
            xpReward = 30,
            isVerifiedSource = true,
            sourceNote = "Verified against COAP Islamic Terminology Glossary.",
            exercises = listOf(
                LanguageExercise(
                    id = "iar_adv_q1",
                    type = ExerciseType.GRAMMAR,
                    prompt = "Which statement correctly protects Qur’anic integrity in multilingual apps?",
                    options = listOf(
                        "Keep original Arabic text unchanged and label translations as approximate meanings",
                        "Rewrite Arabic verses freely with AI to simplify grammar",
                        "Remove authenticity gradings from Hadith collections",
                        "Merge AI drafts into verified verses without review",
                    ),
                    correctAnswer = "Keep original Arabic text unchanged and label translations as approximate meanings",
                    explanation = "The preserved Arabic text of the Qur’an is authoritative; translations convey meaning and require scholarly verification.",
                ),
                LanguageExercise(
                    id = "iar_adv_q2",
                    type = ExerciseType.SENTENCE_ORDER,
                    prompt = "Arrange the words to form the core principle of Da’wah (Surah An-Nahl 16:125).",
                    wordBank = listOf("wisdom", "with", "Invite", "kindness", "and"),
                    expectedOrder = listOf("Invite", "with", "wisdom", "and", "kindness"),
                    explanation = "Authentic Da’wah invites to the way of Allāh with wisdom and gracious preaching.",
                ),
            ),
        ),

        // === ARABIC PROGRAMME ===
        LanguageLesson(
            id = "ar_beg_1",
            programmeCode = "ar",
            level = LearningLevel.BEGINNER,
            title = "Everyday Greetings & Introductions",
            summary = "Greet politely, introduce yourself, and ask how someone is doing.",
            objective = "Conduct a warm introductory greeting in Modern Standard Arabic.",
            xpReward = 15,
            vocabList = listOf("مَرْحَبًا" to "Hello / Welcome", "اِسْمِي..." to "My name is...", "كَيْفَ حَالُكَ؟" to "How are you?", "شُكْرًا" to "Thank you"),
            exercises = listOf(
                LanguageExercise(
                    id = "ar_1_q1",
                    type = ExerciseType.CONVERSATION,
                    prompt = "Someone asks: كَيْفَ حَالُكَ؟ (How are you?). Which response is most natural?",
                    promptArabic = "كَيْفَ حَالُكَ؟",
                    options = listOf("بِخَيْرٍ، الْحَمْدُ لِلّٰهِ", "شُكْرًا، إِلَى اللِّقَاءِ", "مِنْ أَيْنَ أَنْتَ؟", "مَسَاءُ النُّورِ"),
                    correctAnswer = "بِخَيْرٍ، الْحَمْدُ لِلّٰهِ",
                    speakText = "بخير الحمد لله",
                    speakLangCode = "ar",
                    explanation = "'Bikhayr, alhamdulillah' means 'Well, all praise is due to Allāh.'",
                ),
                LanguageExercise(
                    id = "ar_1_q2",
                    type = ExerciseType.WORD_MATCH,
                    prompt = "Match the Arabic word with its English meaning.",
                    matchPairs = listOf(
                        MatchPair("شُكْرًا", "Thank you"),
                        MatchPair("اِسْمِي", "My name is"),
                        MatchPair("مَرْحَبًا", "Welcome"),
                    ),
                    explanation = "Frequent repetition helps build effortless recall for daily conversations.",
                ),
            ),
        ),
        LanguageLesson(
            id = "ar_int_1",
            programmeCode = "ar",
            level = LearningLevel.INTERMEDIATE,
            title = "Building Clear Sentences (Nominative)",
            summary = "Form simple subject–predicate nominal sentences (Jumlah Ismiyyah).",
            objective = "Construct short declarative sentences in Arabic.",
            xpReward = 20,
            vocabList = listOf("الْكِتَابُ" to "The book", "مُفِيدٌ" to "useful", "الْعِلْمُ نُورٌ" to "Knowledge is light"),
            exercises = listOf(
                LanguageExercise(
                    id = "ar_2_q1",
                    type = ExerciseType.SENTENCE_ORDER,
                    prompt = "Arrange the words to say 'Knowledge is light'.",
                    wordBank = listOf("نُورٌ", "الْعِلْمُ"),
                    expectedOrder = listOf("الْعِلْمُ", "نُورٌ"),
                    explanation = "In an Arabic nominal sentence, the definite subject (Al-‘Ilmu) comes before the indefinite predicate (nūrun).",
                ),
                LanguageExercise(
                    id = "ar_2_q2",
                    type = ExerciseType.MULTIPLE_CHOICE,
                    prompt = "What does الْكِتَابُ مُفِيدٌ mean?",
                    promptArabic = "الْكِتَابُ مُفِيدٌ",
                    options = listOf("The book is useful", "The door is open", "The mosque is near", "The lesson is long"),
                    correctAnswer = "The book is useful",
                    explanation = "Al-Kitābu (the book) + mufīdun (useful) forms a complete sentence without needing a separate 'is' verb.",
                ),
            ),
        ),
        LanguageLesson(
            id = "ar_adv_1",
            programmeCode = "ar",
            level = LearningLevel.ADVANCED,
            title = "Respectful Dialogue & Explanation",
            summary = "Use polite connectors when explaining ideas during community dialogue.",
            objective = "Understand 'because', 'therefore', and respectful phrasing in Arabic.",
            xpReward = 25,
            vocabList = listOf("لِأَنَّ" to "because", "لِذَٰلِكَ" to "therefore", "بِاحْتِرَامٍ" to "with respect"),
            exercises = listOf(
                LanguageExercise(
                    id = "ar_3_q1",
                    type = ExerciseType.FILL_IN_GAP,
                    prompt = "Choose the Arabic connector meaning 'with respect': نتحدثُ ____",
                    options = listOf("بِاحْتِرَامٍ", "بِسُرْعَةٍ", "غَدًا", "هَكَذَا"),
                    correctAnswer = "بِاحْتِرَامٍ",
                    explanation = "Bi-ihtirām (بِاحْتِرَامٍ) expresses speaking respectfully and gently.",
                ),
            ),
        ),

        // === ENGLISH PROGRAMME ===
        LanguageLesson(
            id = "en_beg_1",
            programmeCode = "en",
            level = LearningLevel.BEGINNER,
            title = "Clear Greetings & Study Vocabulary",
            summary = "Build friendly English greetings and everyday classroom phrases.",
            objective = "Introduce yourself politely and ask for help learning.",
            xpReward = 15,
            vocabList = listOf("Welcome" to "Warm greeting", "Please" to "Polite request", "Thank you" to "Gratitude", "Understand" to "Comprehend clearly"),
            exercises = listOf(
                LanguageExercise(
                    id = "en_1_q1",
                    type = ExerciseType.SENTENCE_ORDER,
                    prompt = "Arrange the words into a polite question for a tutor.",
                    wordBank = listOf("explain", "Please", "this", "lesson?"),
                    expectedOrder = listOf("Please", "explain", "this", "lesson?"),
                    explanation = "Starting with 'Please' keeps questions courteous and clear.",
                ),
                LanguageExercise(
                    id = "en_1_q2",
                    type = ExerciseType.SPELLING,
                    prompt = "Type the English word meaning 'gratitude / thanks' (2 words, starts with T).",
                    correctAnswer = "thank you",
                    explanation = "Saying 'thank you' builds warm relationships in community learning.",
                ),
            ),
        ),
        LanguageLesson(
            id = "en_int_1",
            programmeCode = "en",
            level = LearningLevel.INTERMEDIATE,
            title = "Reading Comprehension & Clarity",
            summary = "Identify the main idea in short educational passages.",
            objective = "Extract key facts from clear informational paragraphs.",
            xpReward = 20,
            exercises = listOf(
                LanguageExercise(
                    id = "en_2_q1",
                    type = ExerciseType.READING_COMPREHENSION,
                    prompt = "Read: 'Authentic learning begins with sincerity, patience, and checking reliable sources.' What is the main message?",
                    options = listOf(
                        "Good learning combines sincerity, patience, and verified sources",
                        "Speed matters more than accuracy",
                        "Sources do not need checking",
                        "Learning should only happen online",
                    ),
                    correctAnswer = "Good learning combines sincerity, patience, and verified sources",
                    explanation = "Focus on the three core values emphasized in the sentence.",
                ),
            ),
        ),
        LanguageLesson(
            id = "en_adv_1",
            programmeCode = "en",
            level = LearningLevel.ADVANCED,
            title = "Structured Da’wah Communication",
            summary = "Write concise, empathetic explanations free from jargon.",
            objective = "Choose the clearest and most respectful phrasing in dialogue.",
            xpReward = 25,
            exercises = listOf(
                LanguageExercise(
                    id = "en_3_q1",
                    type = ExerciseType.GRAMMAR,
                    prompt = "Choose the grammatically correct and respectful sentence.",
                    options = listOf(
                        "May I share a brief explanation with you?",
                        "I am share explanation to you now.",
                        "You must listens my answer immediately.",
                        "Me sharing book with you yesterday.",
                    ),
                    correctAnswer = "May I share a brief explanation with you?",
                    explanation = "Polite modal verbs like 'May I' invite conversation respectfully.",
                ),
            ),
        ),

        // === CHICHEWA (NYANJA) PROGRAMME ===
        LanguageLesson(
            id = "ny_beg_1",
            programmeCode = "ny",
            level = LearningLevel.BEGINNER,
            title = "Malonje ndi Ulemu (Greetings & Respect)",
            summary = "Learn everyday Chichewa greetings used across Malawi.",
            objective = "Greet warmly and express gratitude in Chichewa.",
            xpReward = 15,
            vocabList = listOf("Moni" to "Hello", "Muli bwanji?" to "How are you?", "Ndili bwino, zikomo" to "I am well, thank you", "Chonde" to "Please"),
            exercises = listOf(
                LanguageExercise(
                    id = "ny_1_q1",
                    type = ExerciseType.TRANSLATION,
                    prompt = "How do you say 'I am well, thank you' in Chichewa?",
                    options = listOf("Ndili bwino, zikomo", "Pitani bwino", "Chiyankhulo chatsopano", "Tiyeni tiphunzire"),
                    correctAnswer = "Ndili bwino, zikomo",
                    explanation = "'Ndili bwino' means 'I am fine/well' and 'zikomo' means 'thank you.'",
                ),
                LanguageExercise(
                    id = "ny_1_q2",
                    type = ExerciseType.WORD_MATCH,
                    prompt = "Match each Chichewa phrase to its English meaning.",
                    matchPairs = listOf(
                        MatchPair("Moni", "Hello"),
                        MatchPair("Chonde", "Please"),
                        MatchPair("Zikomo", "Thank you"),
                    ),
                    explanation = "Polite greetings reflect respect (ulemu) in Chichewa culture.",
                ),
            ),
        ),
        LanguageLesson(
            id = "ny_int_1",
            programmeCode = "ny",
            level = LearningLevel.INTERMEDIATE,
            title = "Mawu a Chisilamu m’Chichewa (Islamic Terms)",
            summary = "Connect Chichewa explanations clearly with authentic Arabic terminology.",
            objective = "Explain Tawheed, Hidayah, and Da’wah naturally in Chichewa.",
            xpReward = 20,
            vocabList = listOf("Choonadi" to "Truth", "Chitsogozo" to "Guidance (Hidayah)", "Chikhulupiriro" to "Faith (Iman)", "Ulemu" to "Respect"),
            exercises = listOf(
                LanguageExercise(
                    id = "ny_2_q1",
                    type = ExerciseType.FILL_IN_GAP,
                    prompt = "Complete: 'Reviving and Sharing the Truth' in Chichewa is 'Kubwezeretsa ndi Kugawana ____'",
                    options = listOf("Choonadi", "Mdima", "Msewu", "Nthawi"),
                    correctAnswer = "Choonadi",
                    explanation = "Choonadi means 'the Truth' — the core motto of COAP | DA’AWATUL-RUSUL.",
                ),
                LanguageExercise(
                    id = "ny_2_q2",
                    type = ExerciseType.SENTENCE_ORDER,
                    prompt = "Arrange the words to say 'Let us learn Chichewa'.",
                    wordBank = listOf("Chichewa", "Tiyeni", "tiphunzire"),
                    expectedOrder = listOf("Tiyeni", "tiphunzire", "Chichewa"),
                    explanation = "'Tiyeni tiphunzire' means 'Let us learn.'",
                ),
            ),
        ),
        LanguageLesson(
            id = "ny_adv_1",
            programmeCode = "ny",
            level = LearningLevel.ADVANCED,
            title = "Da’wah mwa Nzeru (Sharing Islam Wisely)",
            summary = "Practice respectful dialogue phrasing for community outreach in Chichewa.",
            objective = "Apply patience, clarity, and verified Islamic terminology in Chichewa.",
            xpReward = 25,
            exercises = listOf(
                LanguageExercise(
                    id = "ny_3_q1",
                    type = ExerciseType.CONVERSATION,
                    prompt = "Which phrase means 'with wisdom and respect' in Chichewa?",
                    options = listOf("mwa nzeru ndi ulemu", "mopanda chidwi", "mwachangu kwambiri", "modzidzimutsa"),
                    correctAnswer = "mwa nzeru ndi ulemu",
                    explanation = "Surah An-Nahl (16:125) teaches calling to Allāh with wisdom and graciousness — 'mwa nzeru ndi ulemu'.",
                ),
            ),
        ),
    )

    fun lessonsFor(programmeCode: String, level: LearningLevel? = null): List<LanguageLesson> =
        lessons.filter { it.programmeCode == programmeCode && (level == null || it.level == level) }

    fun dailyChallengeLesson(dayOfYear: Int): LanguageLesson =
        lessons[dayOfYear.coerceAtLeast(0) % lessons.size]

    fun levelForXp(totalXp: Int): Int = (totalXp / 100) + 1
}
