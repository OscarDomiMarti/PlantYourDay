package cat.oscar.plantyourday.network

object ApiConfig {
    const val BASE_IP = "172.16.242.154"
    const val BASE_PORT = "8000"
    const val BASE_URL = "http://$BASE_IP:$BASE_PORT/"

    fun normalizeUrl(url: String?): String {
        if (url.isNullOrBlank()) return ""
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        val cleanUrl = if (url.startsWith("/")) url.substring(1) else url
        return "$BASE_URL$cleanUrl"
    }
}
