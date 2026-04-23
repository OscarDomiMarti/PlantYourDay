package cat.oscar.plantyourday.utils

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import cat.oscar.plantyourday.data.UserConfig
import cat.oscar.plantyourday.ui.viewmodel.TareaHora
import java.util.Locale

private const val DEFAULT_START_HOUR = 6
private const val DEFAULT_END_HOUR = 23
private val SUPPORTED_LANGUAGE_TAGS = setOf("ca", "es", "en")

data class ResolvedUserConfig(
    val viewSchedule: Boolean = true,
    val visibleHourRange: IntRange = DEFAULT_START_HOUR..DEFAULT_END_HOUR,
    val viewTimeRange: Int = 2,
    val backgroundColorHex: String = "FFFFFF",
    val backgroundColor: Color = Color.White,
    val onBackgroundColor: Color = Color(0xFF111111),
    val secondaryOnBackgroundColor: Color = Color(0xFF111111).copy(alpha = 0.72f),
    val skipCurrentActivity: Boolean = true,
    val language: String? = null,
    val enableColoredHours: Boolean = false,
    val morningHours: List<Int> = listOf(6, 13),
    val afternoonHours: List<Int> = listOf(14, 19),
    val nightHours: List<Int> = listOf(20, 5),
    val morningHourColors: String = "FFF9C4",
    val afternoonHourColors: String = "FFE0B2",
    val nightHourColors: String = "BBDEFB"
)

// Pastel colors for each time-of-day range (defaults)
private val MORNING_PASTEL = Color(0xFFFFF9C4)   // soft yellow
private val AFTERNOON_PASTEL = Color(0xFFFFE0B2)  // soft orange
private val NIGHT_PASTEL = Color(0xFFBBDEFB)      // soft blue

/**
 * Darkens a [Color] by the given [factor] (0 = unchanged, 1 = black).
 * Used to produce a "selected" variant from a user-chosen pastel.
 */
private fun Color.darken(factor: Float = 0.15f): Color {
    return Color(
        red = (red * (1 - factor)).coerceIn(0f, 1f),
        green = (green * (1 - factor)).coerceIn(0f, 1f),
        blue = (blue * (1 - factor)).coerceIn(0f, 1f),
        alpha = alpha
    )
}

/**
 * Returns the pastel color for a given hour based on the config ranges,
 * or null if enableColoredHours is false.
 */
fun pastelColorForHour(hour: Int, config: ResolvedUserConfig, selected: Boolean = false): Color? {
    if (!config.enableColoredHours) return null

    val mStart = config.morningHours.getOrElse(0) { 6 }
    val mEnd = config.morningHours.getOrElse(1) { 13 }
    val aStart = config.afternoonHours.getOrElse(0) { 14 }
    val aEnd = config.afternoonHours.getOrElse(1) { 19 }
    val nStart = config.nightHours.getOrElse(0) { 20 }
    val nEnd = config.nightHours.getOrElse(1) { 5 }

    val morningColor = parseConfigColor(config.morningHourColors).let {
        if (it == Color.White) MORNING_PASTEL else it
    }
    val afternoonColor = parseConfigColor(config.afternoonHourColors).let {
        if (it == Color.White) AFTERNOON_PASTEL else it
    }
    val nightColor = parseConfigColor(config.nightHourColors).let {
        if (it == Color.White) NIGHT_PASTEL else it
    }

    val base = when {
        isHourInRange(hour, mStart, mEnd) -> morningColor
        isHourInRange(hour, aStart, aEnd) -> afternoonColor
        isHourInRange(hour, nStart, nEnd) -> nightColor
        else -> return null
    }
    return if (selected) base.darken(0.15f) else base
}

/**
 * Checks if [hour] falls within [start]..[end], handling wrap-around midnight (e.g. 20→5).
 */
private fun isHourInRange(hour: Int, start: Int, end: Int): Boolean {
    return if (start <= end) {
        hour in start..end
    } else {
        // Wraps around midnight
        hour >= start || hour <= end
    }
}

fun resolveUserConfig(config: UserConfig?): ResolvedUserConfig {
    val backgroundColorHex = config?.safeBackgroundColor().orEmpty().ifBlank { "FFFFFF" }
    val backgroundColor = parseConfigColor(backgroundColorHex)

    return ResolvedUserConfig(
        viewSchedule = config?.safeViewSchedule() ?: true,
        visibleHourRange = normalizeHourRange(config?.safeHourRange()),
        viewTimeRange = normalizeViewTimeRange(config?.safeViewTimeRange()),
        backgroundColorHex = backgroundColorHex,
        backgroundColor = backgroundColor,
        onBackgroundColor = Color(0xFF111111),
        secondaryOnBackgroundColor = Color(0xFF111111).copy(alpha = 0.72f),
        skipCurrentActivity = config?.safeSkipCurrentActivity() ?: true,
        language = normalizeLanguageTag(config?.safeLanguage()),
        enableColoredHours = config?.safeEnableColoredHours() ?: false,
        morningHours = config?.safeMorningHours() ?: listOf(6, 13),
        afternoonHours = config?.safeAfternoonHours() ?: listOf(14, 19),
        nightHours = config?.safeNightHours() ?: listOf(20, 5),
        morningHourColors = config?.safeMorningHourColors() ?: "FFF9C4",
        afternoonHourColors = config?.safeAfternoonHourColors() ?: "FFE0B2",
        nightHourColors = config?.safeNightHourColors() ?: "BBDEFB"
    )
}

fun normalizeHourRange(rawRange: List<Int>?): IntRange {
    val start = rawRange?.getOrNull(0)?.coerceIn(0, 23) ?: DEFAULT_START_HOUR
    val end = rawRange?.getOrNull(1)?.coerceIn(0, 23) ?: DEFAULT_END_HOUR
    val min = minOf(start, end)
    val max = maxOf(start, end)
    return min..max
}

fun normalizeViewTimeRange(value: Int?): Int = when (value) {
    0, 1, 2 -> value
    else -> 2
}

fun formatHourLabel(hour: Int, viewTimeRange: Int): String {
    val normalized = normalizeViewTimeRange(viewTimeRange)
    val start = "%02d:00".format(hour)
    val end = "%02d:00".format((hour + 1) % 24)
    return when (normalized) {
        0 -> ""
        1 -> start
        else -> "$start - $end"
    }
}

fun parseHourKey(hourKey: String): Int? = hourKey.substringBefore(":").toIntOrNull()

fun parseConfigColor(hex: String?): Color {
    val normalized = hex
        ?.trim()
        ?.removePrefix("#")
        ?.takeIf { it.length == 6 && it.all { ch -> ch.isDigit() || ch.lowercaseChar() in 'a'..'f' } }
        ?: return Color.White

    return try {
        Color(android.graphics.Color.parseColor("#$normalized"))
    } catch (_: Exception) {
        Color.White
    }
}

fun isTaskCompleted(task: TareaHora): Boolean =
    task.esTareaReal && (task.pasos.isEmpty() || task.pasos.all { it.completado })

fun isSkipBlocked(
    agenda: List<TareaHora>,
    currentHour: Int,
    targetHour: Int,
    skipCurrentActivityEnabled: Boolean,
    completedTasks: Map<String, Boolean> = emptyMap()
): Boolean {
    if (skipCurrentActivityEnabled || targetHour <= currentHour) return false
    // Check ALL hours from currentHour to targetHour-1 for uncompleted tasks.
    // This prevents jumping over uncompleted activities via the agenda list.
    for (hour in currentHour until targetHour) {
        val task = agenda.getOrNull(hour) ?: continue
         if (!task.esTareaReal) continue
         val isCompleted = completedTasks[task.taskId] == true || isTaskCompleted(task)
         if (!isCompleted) return true
     }
     return false
 }

fun normalizeLanguageTag(language: String?): String? {
    val normalized = language
        ?.trim()
        ?.lowercase()
        ?.replace('_', '-')
        ?.substringBefore('-')

    return normalized?.takeIf { it in SUPPORTED_LANGUAGE_TAGS }
}

/**
 * Creates a new [Context] whose resources use the given language tag.
 * If [language] is null or unsupported, returns the original [baseContext] unchanged
 * (i.e. uses the device / system language).
 *
 * This does NOT change the app-wide locale or the keyboard language —
 * it only affects the [Context] returned (and therefore any `stringResource()`
 * calls made under a `CompositionLocalProvider(LocalContext provides …)`).
 */
fun createLocalizedContext(baseContext: Context, language: String?): Context {
    val tag = normalizeLanguageTag(language) ?: return baseContext
    val locale = Locale.forLanguageTag(tag)
    val config = Configuration(baseContext.resources.configuration).apply {
        setLocale(locale)
    }
    return baseContext.createConfigurationContext(config)
}
