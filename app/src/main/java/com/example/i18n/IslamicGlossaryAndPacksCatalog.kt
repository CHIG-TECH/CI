package com.example.i18n

import com.example.data.model.GlossaryStatus
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LanguagePackStatus
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus

/**
 * Verified Islamic Terminology Glossary preserving canonical Arabic script and
 * scholarly boundaries across English, Chichewa (Nyanja), and Arabic.
 */
object IslamicGlossaryCatalog {
    fun seedTerms(now: Long = System.currentTimeMillis()): List<IslamicGlossaryTermEntity> = listOf(
        IslamicGlossaryTermEntity(
            termKey = "allah",
            canonicalArabic = "اللّٰه",
            englishTerm = "Allāh",
            englishDefinition = "The One and Only Almighty God, Creator and Sustainer of the universe, with no partners or equals.",
            chichewaTerm = "Allāh (Mulungu M’modzi)",
            chichewaDefinition = "Mulungu M’modzi Yekha, Mlengi ndi Wosunga chilengedwe chonse, wopanda mnzake.",
            arabicExplanation = "العلمُ الدالّ على الإله الواحد الأحد، الخالق الرازق الذي لا شريك له.",
            sourceVerification = "Surah Al-Ikhlas (112:1-4)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "tawheed",
            canonicalArabic = "التَّوْحِيد",
            englishTerm = "Tawheed",
            englishDefinition = "Islamic monotheism — affirming the absolute Oneness of Allāh in Lordship, worship, and His Names and Attributes.",
            chichewaTerm = "Tawheed",
            chichewaDefinition = "Chikhulupiriro chakuti Allāh ndi M’modzi Yekha mu Ufumu, kulambira, ndi Mayina ndi Makhalidwe Ake.",
            arabicExplanation = "إفراد الله تعالى بالربوبية والألوهية والأسماء والصفات.",
            sourceVerification = "Core Islamic Creed (Surah Al-Fatihah 1:5; Al-Ikhlas 112)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "quran",
            canonicalArabic = "القُرْآن الكَرِيم",
            englishTerm = "Qur’an",
            englishDefinition = "The literal final revelation of Allāh revealed in Arabic to Prophet Muhammad (ﷺ). Translations convey approximate meaning only.",
            chichewaTerm = "Qur’an",
            chichewaDefinition = "Mawu omaliza a Allāh ovumbulutsidwa m’Chiarabu kwa Mtumiki Muhammad (ﷺ). Mamasulidwe amapereka tanthauzo lokha.",
            arabicExplanation = "كلام الله المنزل على نبينا محمد ﷺ، المتعبد بتلاوته، والمنقول بالتواتر.",
            sourceVerification = "Surah Al-Hijr (15:9) — Verified Arabic text must never be altered",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "sunnah",
            canonicalArabic = "السُّنَّة",
            englishTerm = "Sunnah",
            englishDefinition = "The authenticated teachings, sayings, actions, and approvals of Prophet Muhammad (ﷺ).",
            chichewaTerm = "Sunnah",
            chichewaDefinition = "Ziphunzitso, mawu, zochita, ndi zilolezo zotsimikiziridwa za Mtumiki Muhammad (ﷺ).",
            arabicExplanation = "ما ورد عن النبي ﷺ من قول أو فعل أو تقرير أو صفة.",
            sourceVerification = "Primary authentic Hadith collections (Sahih al-Bukhari, Sahih Muslim)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "hadith",
            canonicalArabic = "الحَدِيث",
            englishTerm = "Hadith",
            englishDefinition = "A recorded narration of the sayings, actions, or approvals of Prophet Muhammad (ﷺ), preserved with chain of transmission and grading.",
            chichewaTerm = "Hadith",
            chichewaDefinition = "Nkhani zolembedwa za mawu, zochita kapena chilolezo cha Mtumiki Muhammad (ﷺ) pamodzi ndi chitsimikizo chake.",
            arabicExplanation = "الخبر المروي عن النبي ﷺ مع الإسناد وبيان درجة الصحة.",
            sourceVerification = "Preserve source references & authenticity gradings (sunnah.com)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "salah",
            canonicalArabic = "الصَّلَاة",
            englishTerm = "Salah",
            englishDefinition = "The five daily obligatory ritual prayers established in Islam as a direct connection between the worshipper and Allāh.",
            chichewaTerm = "Salah (Swalah)",
            chichewaDefinition = "Mapemphero asanu ofunikira tsiku lililonse mu Chisilamu omwe ndi mgwirizano pakati pa munthu ndi Allāh.",
            arabicExplanation = "الركن الثاني من أركان الإسلام، والعبادة ذات الأقوال والأفعال المخصوصة.",
            sourceVerification = "Five Pillars of Islam (Sahih Muslim 16)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "zakah",
            canonicalArabic = "الزَّكَاة",
            englishTerm = "Zakah",
            englishDefinition = "The obligatory annual charity paid on eligible wealth above Nisab to purify wealth and support those in need.",
            chichewaTerm = "Zakah",
            chichewaDefinition = "Chothandizira choyenera chchaka chomwe chimaperekedwa pa chuma chokwanira Nisab kuthandiza osowa.",
            arabicExplanation = "الركن الثالث من أركان الإسلام، وحق مالي واجب في مال مخصوص لطائفة مخصوصة.",
            sourceVerification = "Surah At-Tawbah (9:60) — Consult qualified local scholar for specific cases",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "sawm",
            canonicalArabic = "الصَّوْم",
            englishTerm = "Sawm",
            englishDefinition = "Fasting from dawn until sunset during the blessed month of Ramadan with sincere intention for Allāh.",
            chichewaTerm = "Sawm (Kusala)",
            chichewaDefinition = "Kusala kudya ndi kumwa kuyambira m’bandakucha mpaka kulowa kwa dzuwa m’mwezi wa Ramadan chifukwa cha Allāh.",
            arabicExplanation = "الإمساك عن المفطرات من طلوع الفجر إلى غروب الشمس بنية التعبد لله.",
            sourceVerification = "Surah Al-Baqarah (2:183)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "hajj",
            canonicalArabic = "الحَجّ",
            englishTerm = "Hajj",
            englishDefinition = "The sacred pilgrimage to Makkah obligatory once in a lifetime for Muslims who are physically and financially able.",
            chichewaTerm = "Hajj",
            chichewaDefinition = "Ulendo wopatulika ku Makkah womwe ndi wofunikira kamodzi m’moyo kwa Musilamu wokhoza mwakuthupi ndi chuma.",
            arabicExplanation = "قصد البيت الحرام لأداء المناسك في وقت معلوم لمن استطاع إليه سبيلاً.",
            sourceVerification = "Surah Ali ‘Imran (3:97)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "dawah",
            canonicalArabic = "الدَّعْوَة",
            englishTerm = "Da’wah",
            englishDefinition = "Inviting people to the truth of Islam with wisdom, beautiful preaching, patience, and respectful dialogue.",
            chichewaTerm = "Da’wah",
            chichewaDefinition = "Kuitanira anthu ku choonadi cha Chisilamu mwa nzeru, ulaliki wabwino, kuleza mtima, ndi kukambirana mwaulemu.",
            arabicExplanation = "دعوة الناس إلى دين الله بالحكمة والموعظة الحسنة والجدال بالتي هي أحسن.",
            sourceVerification = "Surah An-Nahl (16:125)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "hidayah",
            canonicalArabic = "الهِدَايَة",
            englishTerm = "Hidayah",
            englishDefinition = "Divine guidance from Allāh leading the heart to truth, clarity, and the Straight Path.",
            chichewaTerm = "Hidayah (Chitsogozo)",
            chichewaDefinition = "Chitsogozo chochokera kwa Allāh chotsogolera mtima ku choonadi ndi Njira Yowongoka.",
            arabicExplanation = "دلالة الله وتوفيقه لعباده إلى الحق والصراط المستقيم.",
            sourceVerification = "Surah Al-Fatihah (1:6); Al-Qasas (28:56)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "iman",
            canonicalArabic = "الإِيمَان",
            englishTerm = "Iman",
            englishDefinition = "Firm faith affirmed in the heart, expressed by the tongue, and lived through righteous deeds — including the Six Articles of Faith.",
            chichewaTerm = "Iman (Chikhulupiriro)",
            chichewaDefinition = "Chikhulupiriro cholimba cha mumtima, choyankhulidwa ndi pakamwa, ndi kuonetsedwa m’zochita zabwino.",
            arabicExplanation = "تصديق بالقلب وإقرار باللسان وعمل بالجوارح، وأركانه ستة.",
            sourceVerification = "Hadith Jibril (Sahih Muslim 8)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "islam",
            canonicalArabic = "الإِسْلَام",
            englishTerm = "Islam",
            englishDefinition = "Peaceful, willing submission to the will of the One Almighty God, Allāh, guided by the Qur’an and authentic Sunnah.",
            chichewaTerm = "Islam (Chisilamu)",
            chichewaDefinition = "Kugonjera mwamtendere ku chifuniro cha Mulungu M’modzi Yekha, Allāh, potsogozedwa ndi Qur’an ndi Sunnah.",
            arabicExplanation = "الاستسلام لله بالتوحيد، والانقياد له بالطاعة، والبراءة من الشرك وأهله.",
            sourceVerification = "Surah Ali ‘Imran (3:19)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "muslim",
            canonicalArabic = "مُسْلِم",
            englishTerm = "Muslim",
            englishDefinition = "A person who willingly submits to Allāh and follows the teachings of Prophet Muhammad (ﷺ).",
            chichewaTerm = "Musilamu",
            chichewaDefinition = "Munthu amene amagonjera kwa Allāh ndi kutsata ziphunzitso za Mtumiki Muhammad (ﷺ).",
            arabicExplanation = "من استسلم لله وحده وتبع رسالة نبينا محمد ﷺ.",
            sourceVerification = "Core Islamic Terminology",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
        IslamicGlossaryTermEntity(
            termKey = "shahadah",
            canonicalArabic = "الشَّهَادَة",
            englishTerm = "Shahadah",
            englishDefinition = "The testimony of faith affirming none has the right to be worshipped except Allāh and Muhammad (ﷺ) is His Messenger.",
            chichewaTerm = "Shahadah",
            chichewaDefinition = "Umboni wa chikhulupiriro wotsimikiza kuti palibe woyenera kulambiridwa koma Allāh, ndipo Muhammad (ﷺ) ndi Mtumiki Wake.",
            arabicExplanation = "شهادة أن لا إله إلا الله وأن محمدًا رسول الله، وهي الركن الأول من أركان الإسلام.",
            sourceVerification = "First Pillar of Islam (Sahih al-Bukhari 8)",
            status = GlossaryStatus.APPROVED.key,
            updatedAt = now,
        ),
    )

    fun seedLanguagePacks(now: Long = System.currentTimeMillis()): List<LanguagePackEntity> {
        val totalKeys = TranslationRegistry.allKeys.size
        val glossaryCount = 15
        return BuiltInLanguages.map { lang ->
            val enPack = TranslationRegistry.builtIn(lang.code)
            val approxBytes = enPack.entries.sumOf { (k, v) -> k.length + v.toByteArray().size + 12 }.toLong() + 4_500L
            LanguagePackEntity(
                languageCode = lang.code,
                displayName = lang.displayName,
                nativeName = lang.nativeName,
                isRtl = lang.isRtl,
                version = 1,
                entryCount = totalKeys + glossaryCount,
                sizeBytes = approxBytes,
                status = LanguagePackStatus.BUNDLED.key,
                localPath = null,
                lastUpdatedAt = now,
            )
        }
    }

    fun seedTranslationRecords(now: Long = System.currentTimeMillis()): List<TranslationRecordEntity> {
        val en = TranslationRegistry.builtIn("en")
        val ny = TranslationRegistry.builtIn("ny")
        val ar = TranslationRegistry.builtIn("ar")
        return TranslationRegistry.allKeys.map { key ->
            TranslationRecordEntity(
                translationKey = key,
                englishText = en[key].orEmpty(),
                chichewaText = ny[key].orEmpty(),
                arabicText = ar[key].orEmpty(),
                sourceLanguage = "en",
                provider = TranslationProviderType.INTERNAL_DB.key,
                status = TranslationStatus.APPROVED.key,
                translatorInfo = "COAP Built-in Baseline",
                reviewerInfo = "COAP Release Baseline",
                version = 1,
                historyJson = "[]",
                updatedAt = now,
            )
        }
    }
}
