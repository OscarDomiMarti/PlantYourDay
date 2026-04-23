package cat.oscar.plantyourday.utils

import android.util.Base64
import org.json.JSONObject

data class JwtUserInfo(
    val userId: String,
    val roleId: Int
)

fun extractUserInfoFromJwt(token: String): JwtUserInfo? {
    return try {
        val parts = token.split('.')
        if (parts.size < 2) return null

        val payload = decodeBase64Url(parts[1]) ?: return null
        val json = JSONObject(payload)

        val sub = json.optString("sub").ifBlank { return null }
        val roleId = if (json.has("role_id") && !json.isNull("role_id")) {
            json.optInt("role_id", -1)
        } else {
            -1
        }

        if (roleId < 0) return null

        JwtUserInfo(userId = sub, roleId = roleId)
    } catch (_: Exception) {
        null
    }
}

fun extractUserIdFromJwt(token: String): String? {
    return extractUserInfoFromJwt(token)?.userId
}

private fun decodeBase64Url(base64Url: String): String? {
    return try {
        val normalized = base64Url
            .replace('-', '+')
            .replace('_', '/')
            .let { part ->
                val pad = (4 - part.length % 4) % 4
                part + "=".repeat(pad)
            }

        val decodedBytes = Base64.decode(normalized, Base64.DEFAULT)
        String(decodedBytes, Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }
}

