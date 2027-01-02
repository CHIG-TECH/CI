package com.example.admin

import com.example.data.model.AdminAppConfig
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.CoapIdentity
import com.example.data.model.ContentDomain
import com.example.data.model.PublishStatus
import com.example.data.model.StarterContentCatalog
import com.example.update.DEFAULT_UPDATE_ENDPOINT
import com.example.update.UpdatePolicyConfig

/**
 * Seeds ONLY genuine verified COAP catalog content and real organization settings.
 * Never seeds fake user accounts, fake donation stats, or hardcoded admin passwords.
 */
object AdminSeedCatalog {
    fun initialSettings(): List<AdminSettingEntity> = listOf(
        AdminSettingEntity(
            key = AdminAppConfig.KEY_MOTTO,
            value = CoapIdentity.MOTTO,
            category = "Identity",
            label = "Organisation Motto",
            description = "Displayed in the Home header, footer, and portal sidebar.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_EMAIL,
            value = CoapIdentity.EMAIL,
            category = "Identity",
            label = "Official Contact Email",
            description = "Primary support and Da’wah inquiry email address.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_WHATSAPP,
            value = CoapIdentity.WHATSAPP_DISPLAY,
            category = "Identity",
            label = "WhatsApp Number",
            description = "Community & New Muslim inquiry line.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_AI_ENABLED,
            value = "true",
            category = "Features",
            label = "Enable COAP AI Assistant",
            description = "Shows or pauses access to the online AI learning companion.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_DOWNLOADS_ENABLED,
            value = "true",
            category = "Features",
            label = "Enable Download Centre",
            description = "Controls offline starter pack and book downloads.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_MENTORSHIP_ENABLED,
            value = "true",
            category = "Features",
            label = "Enable New Muslim Mentorship",
            description = "Enables mentorship tracking in the Admin Panel.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_MAINTENANCE_MODE,
            value = "false",
            category = "System",
            label = "Maintenance Banner Mode",
            description = "Displays a friendly notice banner on the Home screen.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_MAINTENANCE_MESSAGE,
            value = "",
            category = "System",
            label = "Maintenance Notice Message",
            description = "Optional message displayed when Maintenance Mode is enabled.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_SYNC_ENDPOINT,
            value = "",
            category = "Sync",
            label = "Custom HTTPS Sync Endpoint (Optional)",
            description = "Optional remote JSON endpoint to sync with the Web Admin Portal.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = AdminAppConfig.KEY_LAST_BACKUP_AT,
            value = "0",
            category = "Backup",
            label = "Last Backup Export Timestamp",
            description = "Unix epoch milliseconds of the most recent JSON backup export.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_ENABLED,
            value = "true",
            category = "Updates",
            label = "Enable Automatic App Update Checks",
            description = "Checks the official HTTPS release endpoint when online without blocking offline usage.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_ENDPOINT_URL,
            value = DEFAULT_UPDATE_ENDPOINT,
            category = "Updates",
            label = "Central Update Manifest URL (HTTPS)",
            description = "Official HTTPS update-manifest.json URL published by GitHub Actions releases.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_AUTO_CHECK,
            value = "true",
            category = "Updates",
            label = "Check for Updates on Startup",
            description = "Automatically checks for newer releases on launch and when internet reconnects.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_INTERVAL_HOURS,
            value = "12",
            category = "Updates",
            label = "Periodic Update Check Interval (Hours)",
            description = "Frequency of background WorkManager update checks when connected (1–168).",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_WIFI_ONLY,
            value = "false",
            category = "Updates",
            label = "Wi-Fi Only Periodic Update Checks",
            description = "Restrict background update checks to unmetered Wi-Fi connections.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_FORCE_MANDATORY,
            value = "false",
            category = "Updates",
            label = "Force Mandatory Update Prompt",
            description = "Require users to keep the update dialog visible until a newer release is installed.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_MANDATORY_MIN_VERSION,
            value = "1",
            category = "Updates",
            label = "Minimum Mandatory versionCode",
            description = "Any installed app below this versionCode treats available updates as mandatory.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_ANNOUNCEMENT_TITLE,
            value = "",
            category = "Updates",
            label = "Update Announcement Title",
            description = "Optional administrator headline shown alongside app update notices.",
            updatedBy = "system",
        ),
        AdminSettingEntity(
            key = UpdatePolicyConfig.KEY_ANNOUNCEMENT_BODY,
            value = "",
            category = "Updates",
            label = "Update Announcement Message",
            description = "Optional administrator note informing users about an upcoming or published release.",
            updatedBy = "system",
        ),
    )

    fun initialContent(): List<AdminContentEntity> {
        val now = System.currentTimeMillis()
        val items = mutableListOf<AdminContentEntity>()

        // Official starter packs & guides -> DOWNLOAD / ARTICLE
        StarterContentCatalog.starterPacks.forEachIndexed { idx, pack ->
            val domain = when (pack.category) {
                "Article" -> ContentDomain.ARTICLE.key
                else -> ContentDomain.DOWNLOAD.key
            }
            items += AdminContentEntity(
                id = "seed_${pack.id}",
                domain = domain,
                title = pack.title,
                subtitle = "${pack.category} · ${pack.language}",
                body = pack.bundledTextContent,
                sourceEdition = pack.sourceEdition,
                language = pack.language,
                category = pack.category,
                status = PublishStatus.PUBLISHED.key,
                publishedAt = now,
                authorEmail = CoapIdentity.EMAIL,
                reviewerEmail = CoapIdentity.EMAIL,
                isFeatured = idx < 2,
                isOfflineApproved = true,
                sortOrder = idx + 1,
                createdAt = now,
                updatedAt = now,
            )
        }

        // Verified short Surahs -> QURAN
        StarterContentCatalog.verifiedShortSurahs.forEachIndexed { idx, surah ->
            items += AdminContentEntity(
                id = "seed_surah_${surah.number}",
                domain = ContentDomain.QURAN.key,
                title = "Surah ${surah.number}: ${surah.name}",
                subtitle = "${surah.revelationType} · ${surah.ayahCount} Ayahs",
                body = "English Meaning:\n${surah.englishMeaning}\n\nChichewa Overview:\n${surah.chichewaOverview}",
                arabicText = surah.arabicText,
                sourceEdition = surah.sourceNote,
                language = "ALL",
                category = "Short Surahs",
                status = PublishStatus.PUBLISHED.key,
                publishedAt = now,
                authorEmail = CoapIdentity.EMAIL,
                reviewerEmail = CoapIdentity.EMAIL,
                isFeatured = surah.number == 1 || surah.number == 112,
                isOfflineApproved = true,
                sortOrder = surah.number,
                createdAt = now,
                updatedAt = now,
            )
        }

        // Daily Du'as & Dhikr -> DUA
        StarterContentCatalog.dailyDuasAndDhikr.forEachIndexed { idx, dua ->
            items += AdminContentEntity(
                id = "seed_${dua.id}",
                domain = ContentDomain.DUA.key,
                title = dua.title,
                subtitle = dua.occasion,
                body = "Transliteration: ${dua.transliteration}\n\nEN: ${dua.englishMeaning}\n\nNY: ${dua.chichewaNote}",
                arabicText = dua.arabic,
                sourceEdition = dua.sourceNote,
                language = "ALL",
                category = dua.occasion,
                status = PublishStatus.PUBLISHED.key,
                publishedAt = now,
                authorEmail = CoapIdentity.EMAIL,
                reviewerEmail = CoapIdentity.EMAIL,
                isFeatured = idx == 0,
                isOfflineApproved = true,
                sortOrder = idx + 1,
                createdAt = now,
                updatedAt = now,
            )
        }

        // 7 ATAW-HID stages -> COURSE
        AtawhidCurriculum.stages.forEach { stage ->
            items += AdminContentEntity(
                id = "seed_atawhid_${stage.number}",
                domain = ContentDomain.COURSE.key,
                title = "Stage ${stage.number}: ${stage.letter} — ${stage.title}",
                subtitle = "${stage.lessons.size} lessons · ${stage.assessment.size} exam questions",
                body = stage.overview + "\n\nLearning Objectives:\n" +
                    stage.learningObjectives.joinToString("\n") { "• $it" },
                arabicText = stage.arabicTitle,
                sourceEdition = "COAP ATAW-HID Curriculum v1.0",
                language = "EN",
                category = "ATAW-HID Programme",
                status = PublishStatus.PUBLISHED.key,
                publishedAt = now,
                authorEmail = CoapIdentity.EMAIL,
                reviewerEmail = CoapIdentity.EMAIL,
                isFeatured = stage.number == 1,
                isOfflineApproved = true,
                sortOrder = stage.number,
                createdAt = now,
                updatedAt = now,
            )
        }

        // Official media channel references -> MEDIA
        items += AdminContentEntity(
            id = "seed_media_youtube",
            domain = ContentDomain.MEDIA.key,
            title = "COAP Official YouTube Channel",
            subtitle = "Video Lectures, Da’wah & Islamic Reminders",
            body = "Official COAP video channel featuring educational talks, ATAW-HID lessons, and Da’wah outreach updates.",
            sourceEdition = "Official COAP Channel",
            language = "EN",
            mediaUrl = CoapIdentity.YOUTUBE_URL,
            category = "Video",
            status = PublishStatus.PUBLISHED.key,
            publishedAt = now,
            authorEmail = CoapIdentity.EMAIL,
            reviewerEmail = CoapIdentity.EMAIL,
            isFeatured = true,
            isOfflineApproved = false,
            sortOrder = 1,
            createdAt = now,
            updatedAt = now,
        )

        // Welcome announcement -> ANNOUNCEMENT
        items += AdminContentEntity(
            id = "seed_welcome_announcement",
            domain = ContentDomain.ANNOUNCEMENT.key,
            title = "Offline-First Learning & Account Portal Ready",
            subtitle = "Official COAP Ecosystem Update",
            body = "Essential starter guides, short Surahs, Daily Du’a, and ATAW-HID lessons are available offline. Everyone can create an account or use Login to open their workspace based on their role and responsibilities.",
            sourceEdition = "COAP Administration — Zomba, Malawi",
            language = "EN",
            category = "System",
            status = PublishStatus.PUBLISHED.key,
            publishedAt = now,
            authorEmail = CoapIdentity.EMAIL,
            reviewerEmail = CoapIdentity.EMAIL,
            isFeatured = true,
            isOfflineApproved = true,
            sortOrder = 1,
            createdAt = now,
            updatedAt = now,
        )

        return items
    }
}
