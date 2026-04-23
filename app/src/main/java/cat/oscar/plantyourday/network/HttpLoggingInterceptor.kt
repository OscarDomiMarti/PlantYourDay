package cat.oscar.plantyourday.network

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.nio.charset.Charset

class HttpLoggingInterceptor : Interceptor {

    private val charset = Charset.forName("UTF-8")

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        val startTime = System.currentTimeMillis()

        // Log request
        val requestLog = buildString {
            append("\n")
            append("╔════════════════════════════════════════════════════════════════\n")
            append("║ 📡 REQUEST INICIADA\n")
            append("╚════════════════════════════════════════════════════════════════\n")
            append("▶️  METHOD: ${request.method}\n")
            append("▶️  URL: ${request.url}\n")
            append("▶️  HEADERS:\n")
            request.headers.forEach { (name, value) ->
                if (name.equals("Authorization", ignoreCase = true)) {
                    append("    $name: ${value.take(50)}...\n")
                } else {
                    append("    $name: $value\n")
                }
            }

            request.body?.let { body ->
                val buffer = okio.Buffer()
                body.writeTo(buffer)
                val bodyString = buffer.readString(charset)
                append("▶️  BODY: $bodyString\n")
            }
        }

        Log.i("API_REQUEST", requestLog)

        // Ejecutar request
        val response = chain.proceed(request)

        val duration = System.currentTimeMillis() - startTime

        // Log response
        val responseBody = response.body?.string()
        val contentType = response.headers["Content-Type"]

        val responseLog = buildString {
            append("\n")
            append("╔════════════════════════════════════════════════════════════════\n")
            append("║ 📥 RESPONSE RECIBIDA\n")
            append("╚════════════════════════════════════════════════════════════════\n")
            append("◀️  STATUS: ${response.code} ${response.message}\n")
            append("◀️  URL: ${request.url}\n")
            append("◀️  DURATION: ${duration}ms\n")
            append("◀️  HEADERS:\n")
            response.headers.forEach { (name, value) ->
                append("    $name: ${value.take(100)}\n")
            }

            if (!responseBody.isNullOrEmpty()) {
                append("◀️  BODY:\n")
                // Pretty print JSON if possible
                if (contentType?.contains("application/json") == true) {
                    val prettyJson = formatJson(responseBody)
                    append(prettyJson)
                } else {
                    append("    ${responseBody.take(500)}\n")
                }
            }

            append("═════════════════════════════════════════════════════════════════\n")
        }

        Log.i("API_RESPONSE", responseLog)

        // Recreate response body since it was consumed
        return response.newBuilder()
            .body(responseBody?.toResponseBody(response.body?.contentType()))
            .build()
    }

    private fun formatJson(json: String): String {
        return try {
            val sb = StringBuilder()
            var indent = "    "
            var inString = false
            var i = 0

            while (i < json.length) {
                val char = json[i]

                when {
                    char == '"' && (i == 0 || json[i - 1] != '\\') -> inString = !inString
                    !inString && char == '{' || char == '[' -> {
                        sb.append(char)
                        sb.append("\n").append(indent)
                        indent += "  "
                    }
                    !inString && char == '}' || char == ']' -> {
                        indent = indent.dropLast(2)
                        sb.append("\n").append(indent).append(char)
                    }
                    !inString && char == ',' -> {
                        sb.append(char)
                        sb.append("\n").append(indent)
                    }
                    !inString && char == ':' -> {
                        sb.append(char).append(" ")
                    }
                    !inString && char.isWhitespace() -> {
                        // Skip whitespace
                    }
                    else -> sb.append(char)
                }
                i++
            }

            "    $sb\n"
        } catch (@Suppress("UNUSED_VARIABLE") e: Exception) {
            "    $json\n"
        }
    }
}


