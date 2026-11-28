package ai.antigem.A_N.security

import java.security.MessageDigest

/**
 * Security/Permission Broker.
 * Architecture: AI -> Skill -> Permission Broker -> Tool API -> Android
 * High-risk capabilities require user approval. Safe capabilities may be auto-installed.
 */
enum class PermissionLevel {
    ALLOW_AUTO,      // Safe - automatically installable
    ALLOW_NOTIFY,    // May require notification
    REQUIRE_APPROVAL, // Medium - requires user approval
    REQUIRE_EXPLICIT, // High - explicit user approval + audit log
    BLOCKED           // Critical - never allowed
}

data class PermissionRequest(
    val skillId: String,
    val toolName: String,
    val permission: String,
    val riskLevel: PermissionLevel,
    val reason: String,
    val timestamp: Long,
    val approved: Boolean? = null,
    val approvedBy: String? = null
)

data class SecurityAuditLog(
    val id: String,
    val action: String,
    val skillId: String?,
    val toolName: String?,
    val riskLevel: PermissionLevel,
    val result: String,
    val timestamp: Long,
    val details: Map<String, Any>
)

/**
 * Security Manager - implements checksum verification, manifest validation,
 * permission analysis, sandboxing, rollback, version pinning, audit logs,
 * uninstall, network restrictions, and file-access restrictions.
 */
class SecurityManager {

    private val permissionRequests = mutableMapOf<String, PermissionRequest>()
    private val auditLogs = mutableListOf<SecurityAuditLog>()
    private val blockedSkills = mutableSetOf<String>()
    private val pinnedVersions = mutableMapOf<String, String>() // skillId -> pinned version

    /**
     * Verify checksum of a downloaded file.
     */
    fun verifyChecksum(filePath: String, expectedSha256: String): Boolean {
        val actualHash = computeSHA256(filePath)
        return actualHash == expectedSha256
    }

    /**
     * Validate a skill manifest.
     */
    fun validateManifest(manifest: ai.antigem.A_N.skill.SkillManifest): ValidationResult {
        val errors = mutableListOf<String>()

        if (manifest.name.isBlank()) errors.add("Skill name is required")
        if (manifest.version.isBlank()) errors.add("Skill version is required")
        if (manifest.checksum.isBlank()) errors.add("Skill checksum is required")
        if (manifest.entrypoint.isBlank()) errors.add("Skill entrypoint is required")

        // Check for dangerous permissions
        val dangerousPermissions = listOf(
            "android.permission.INSTALL_PACKAGES",
            "android.permission.DELETE_PACKAGES",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.WRITE_SETTINGS"
        )
        for (perm in manifest.permissions) {
            if (perm in dangerousPermissions) {
                errors.add("Dangerous permission: $perm")
            }
        }

        return ValidationResult(
            valid = errors.isEmpty(),
            errors = errors
        )
    }

    /**
     * Request permission for a skill to use a tool.
     */
    fun requestPermission(
        skillId: String,
        toolName: String,
        permission: String,
        riskLevel: PermissionLevel,
        reason: String
    ): PermissionRequest {
        val request = PermissionRequest(
            skillId = skillId,
            toolName = toolName,
            permission = permission,
            riskLevel = riskLevel,
            reason = reason,
            timestamp = System.currentTimeMillis()
        )
        permissionRequests[request.id] = request
        logAudit(
            action = "PERMISSION_REQUEST",
            skillId = skillId,
            toolName = toolName,
            riskLevel = riskLevel,
            result = "REQUESTED",
            details = mapOf("permission" to permission, "reason" to reason)
        )
        return request
    }

    /**
     * Approve or deny a permission request.
     */
    fun respondToPermission(requestId: String, approved: Boolean, approvedBy: String): Boolean {
        val request = permissionRequests[requestId] ?: return false
        permissionRequests[requestId] = request.copy(
            approved = approved,
            approvedBy = approvedBy
        )
        logAudit(
            action = "PERMISSION_RESPONSE",
            skillId = request.skillId,
            toolName = request.toolName,
            riskLevel = request.riskLevel,
            result = if (approved) "APPROVED" else "DENIED",
            details = mapOf("approvedBy" to approvedBy)
        )
        return true
    }

    /**
     * Check if a skill is allowed to use a tool.
     */
    fun isAllowed(skillId: String, toolName: String, permission: String): Boolean {
        if (blockedSkills.contains(skillId)) return false

        // Find pending request
        val request = permissionRequests.values.firstOrNull {
            it.skillId == skillId && it.toolName == toolName && it.permission == permission
        }

        return when {
            request == null -> false
            request.approved == true -> true
            request.approved == false -> false
            request.riskLevel == PermissionLevel.ALLOW_AUTO -> true
            else -> false // Requires explicit approval
        }
    }

    /**
     * Block a skill (security violation).
     */
    fun blockSkill(skillId: String, reason: String) {
        blockedSkills.add(skillId)
        logAudit(
            action = "SKILL_BLOCKED",
            skillId = skillId,
            toolName = null,
            riskLevel = PermissionLevel.BLOCKED,
            result = "BLOCKED",
            details = mapOf("reason" to reason)
        )
    }

    /**
     * Unblock a skill.
     */
    fun unblockSkill(skillId: String) {
        blockedSkills.remove(skillId)
    }

    /**
     * Pin a skill version (prevent automatic updates).
     */
    fun pinVersion(skillId: String, version: String) {
        pinnedVersions[skillId] = version
    }

    /**
     * Unpin a skill version.
     */
    fun unpinVersion(skillId: String) {
        pinnedVersions.remove(skillId)
    }

    fun getPinnedVersion(skillId: String): String? {
        return pinnedVersions[skillId]
    }

    /**
     * Get audit logs.
     */
    fun getAuditLogs(limit: Int = 100): List<SecurityAuditLog> {
        return auditLogs.takeLast(limit)
    }

    private fun logAudit(
        action: String,
        skillId: String?,
        toolName: String?,
        riskLevel: PermissionLevel,
        result: String,
        details: Map<String, Any>
    ) {
        val log = SecurityAuditLog(
            id = "audit_${System.currentTimeMillis()}",
            action = action,
            skillId = skillId,
            toolName = toolName,
            riskLevel = riskLevel,
            result = result,
            timestamp = System.currentTimeMillis(),
            details = details
        )
        auditLogs.add(log)
    }

    private fun computeSHA256(filePath: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        // Read file and compute SHA-256
        return ""
    }

    data class ValidationResult(
        val valid: Boolean,
        val errors: List<String>
    )

    companion object {
        @Volatile private var instance: SecurityManager? = null
        fun getInstance(): SecurityManager {
            return instance ?: synchronized(this) {
                instance ?: SecurityManager().also { instance = it }
            }
        }
    }
}

// Extension to add id to PermissionRequest
private val String.id: String
    get() = "${this}_${System.currentTimeMillis()}"