package com.example.admin

import com.example.data.model.AccountStatus
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminRole
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.ContentDomain
import com.example.data.model.PublishStatus
import org.json.JSONArray
import org.json.JSONObject

/**
 * Unified portable JSON bundle format ("coap-ecosystem-bundle-v1") shared 1:1
 * between the Android Admin Control Panel and the standalone Web Admin Portal.
 * Security rule: Never exports password hashes, salts, or recovery code hashes.
 */
object AdminBundleSerializer {
    const val SCHEMA_VERSION = "coap-ecosystem-bundle-v1"

    data class ImportedBundle(
        val content: List<AdminContentEntity>,
        val settings: List<AdminSettingEntity>,
        val users: List<AdminUserEntity>,
        val exportedAt: Long,
        val sourcePlatform: String,
    )

    fun exportBundle(
        content: List<AdminContentEntity>,
        settings: List<AdminSettingEntity>,
        users: List<AdminUserEntity>,
        auditLogs: List<AuditLogEntity>,
        sourcePlatform: String = "android",
    ): String {
        val now = System.currentTimeMillis()
        val contentArray = JSONArray()
        content.forEach { c ->
            contentArray.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("domain", c.domain)
                    put("title", c.title)
                    put("subtitle", c.subtitle)
                    put("body", c.body)
                    put("arabicText", c.arabicText)
                    put("sourceEdition", c.sourceEdition)
                    put("language", c.language)
                    put("mediaUrl", c.mediaUrl)
                    put("category", c.category)
                    put("status", c.status)
                    c.scheduledAt?.let { put("scheduledAt", it) }
                    c.publishedAt?.let { put("publishedAt", it) }
                    put("authorEmail", c.authorEmail)
                    put("reviewerEmail", c.reviewerEmail)
                    put("isFeatured", c.isFeatured)
                    put("isOfflineApproved", c.isOfflineApproved)
                    put("sortOrder", c.sortOrder)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                }
            )
        }

        val settingsArray = JSONArray()
        settings.forEach { s ->
            settingsArray.put(
                JSONObject().apply {
                    put("key", s.key)
                    put("value", s.value)
                    put("category", s.category)
                    put("label", s.label)
                    put("description", s.description)
                    put("updatedBy", s.updatedBy)
                    put("updatedAt", s.updatedAt)
                }
            )
        }

        // Security: Strip passwordHash, passwordSalt, and recoveryCodeHash on export
        val usersArray = JSONArray()
        users.forEach { u ->
            usersArray.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("fullName", u.fullName)
                    put("email", u.email)
                    put("role", u.role)
                    put("status", u.status)
                    put("department", u.department)
                    put("notes", u.notes)
                    put("createdAt", u.createdAt)
                    put("updatedAt", u.updatedAt)
                }
            )
        }

        val logsArray = JSONArray()
        auditLogs.take(200).forEach { log ->
            logsArray.put(
                JSONObject().apply {
                    put("actorEmail", log.actorEmail)
                    put("actorRole", log.actorRole)
                    put("action", log.action)
                    put("entityType", log.entityType)
                    put("entityId", log.entityId)
                    put("summary", log.summary)
                    put("timestamp", log.timestamp)
                }
            )
        }

        val payload = JSONObject().apply {
            put("content", contentArray)
            put("settings", settingsArray)
            put("users", usersArray)
            put("auditLogs", logsArray)
        }
        val checksum = AdminSecurity.sha256Text(payload.toString())

        return JSONObject().apply {
            put("schema", SCHEMA_VERSION)
            put("sourcePlatform", sourcePlatform)
            put("exportedAt", now)
            put("checksumSha256", checksum)
            put("data", payload)
        }.toString(2)
    }

    fun parseBundle(rawJson: String): Result<ImportedBundle> = runCatching {
        require(rawJson.length <= 5_000_000) { "Backup bundle exceeds safe size limit (5 MB)." }
        val root = JSONObject(rawJson)
        val schema = root.optString("schema")
        require(schema == SCHEMA_VERSION) {
            "Unsupported bundle schema '$schema'. Expected '$SCHEMA_VERSION'."
        }
        val data = root.getJSONObject("data")
        val contentArr = data.optJSONArray("content") ?: JSONArray()
        val settingsArr = data.optJSONArray("settings") ?: JSONArray()
        val usersArr = data.optJSONArray("users") ?: JSONArray()
        val now = System.currentTimeMillis()

        val parsedContent = buildList {
            for (i in 0 until contentArr.length()) {
                val obj = contentArr.getJSONObject(i)
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isEmpty() || title.isEmpty()) continue
                val mediaUrl = obj.optString("mediaUrl").trim()
                require(AdminSecurity.isSafeExternalUrl(mediaUrl)) {
                    "Rejected unsafe URL in item '$title'."
                }
                add(
                    AdminContentEntity(
                        id = AdminSecurity.sanitizeText(id, 128),
                        domain = ContentDomain.fromKey(obj.optString("domain")).key,
                        title = AdminSecurity.sanitizeText(title, 200),
                        subtitle = AdminSecurity.sanitizeText(obj.optString("subtitle"), 240),
                        body = AdminSecurity.sanitizeText(obj.optString("body"), 40_000),
                        arabicText = AdminSecurity.sanitizeText(obj.optString("arabicText"), 12_000),
                        sourceEdition = AdminSecurity.sanitizeText(obj.optString("sourceEdition"), 240),
                        language = AdminSecurity.sanitizeText(obj.optString("language", "EN"), 10),
                        mediaUrl = mediaUrl,
                        category = AdminSecurity.sanitizeText(obj.optString("category", "General"), 80),
                        status = PublishStatus.fromKey(obj.optString("status")).key,
                        scheduledAt = if (obj.has("scheduledAt") && !obj.isNull("scheduledAt")) obj.optLong("scheduledAt") else null,
                        publishedAt = if (obj.has("publishedAt") && !obj.isNull("publishedAt")) obj.optLong("publishedAt") else null,
                        authorEmail = AdminSecurity.normalizeEmail(obj.optString("authorEmail")),
                        reviewerEmail = AdminSecurity.normalizeEmail(obj.optString("reviewerEmail")),
                        isFeatured = obj.optBoolean("isFeatured", false),
                        isOfflineApproved = obj.optBoolean("isOfflineApproved", false),
                        sortOrder = obj.optInt("sortOrder", 0),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", now),
                    )
                )
            }
        }

        val parsedSettings = buildList {
            for (i in 0 until settingsArr.length()) {
                val obj = settingsArr.getJSONObject(i)
                val key = obj.optString("key").trim()
                if (key.isEmpty()) continue
                val value = AdminSecurity.sanitizeText(obj.optString("value"), 2_000)
                if (key == "sync.endpoint_url") {
                    require(AdminSecurity.isSafeExternalUrl(value)) {
                        "Rejected unsafe sync endpoint URL."
                    }
                }
                add(
                    AdminSettingEntity(
                        key = AdminSecurity.sanitizeText(key, 100),
                        value = value,
                        category = AdminSecurity.sanitizeText(obj.optString("category", "General"), 60),
                        label = AdminSecurity.sanitizeText(obj.optString("label", key), 120),
                        description = AdminSecurity.sanitizeText(obj.optString("description"), 240),
                        updatedBy = AdminSecurity.normalizeEmail(obj.optString("updatedBy")),
                        updatedAt = obj.optLong("updatedAt", now),
                    )
                )
            }
        }

        val parsedUsers = buildList {
            for (i in 0 until usersArr.length()) {
                val obj = usersArr.getJSONObject(i)
                val id = obj.optString("id").trim()
                val email = AdminSecurity.normalizeEmail(obj.optString("email"))
                if (id.isEmpty() || !AdminSecurity.isValidEmail(email)) continue
                add(
                    AdminUserEntity(
                        id = AdminSecurity.sanitizeText(id, 128),
                        fullName = AdminSecurity.sanitizeText(obj.optString("fullName", email), 120),
                        email = email,
                        role = AdminRole.fromKey(obj.optString("role")).key,
                        status = AccountStatus.fromKey(obj.optString("status")).key,
                        department = AdminSecurity.sanitizeText(obj.optString("department", "General"), 80),
                        notes = AdminSecurity.sanitizeText(obj.optString("notes"), 1_000),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", now),
                    )
                )
            }
        }

        ImportedBundle(
            content = parsedContent,
            settings = parsedSettings,
            users = parsedUsers,
            exportedAt = root.optLong("exportedAt", now),
            sourcePlatform = root.optString("sourcePlatform", "web"),
        )
    }
}
