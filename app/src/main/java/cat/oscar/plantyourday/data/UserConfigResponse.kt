package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class UserConfigResponse(
    @SerializedName("successful")
    val successful: Boolean? = null,
    @SerializedName("data")
    val data: UserConfig? = null,
    @SerializedName("message")
    val message: String? = null
)

/**
 * All fields are nullable because Gson bypasses Kotlin constructors
 * (uses Unsafe.allocateInstance) and ignores default values.
 * Use the safe accessors below to read values.
 */
data class UserConfig(
    @SerializedName("view_schedule")
    val viewSchedule: Boolean? = null,
    @SerializedName("view_schedule_hour_range")
    val viewScheduleHourRange: List<Int>? = null,
    @SerializedName("view_time_range")
    val viewTimeRange: Int? = null,
    @SerializedName("background_color")
    val backgroundColor: String? = null,
    @SerializedName("skip_current_activity")
    val skipCurrentActivity: Boolean? = null,
    @SerializedName("language")
    val language: String? = null,
    @SerializedName("enable_colored_hours")
    val enableColoredHours: Boolean? = null,
    @SerializedName("morning_hours")
    val morningHours: List<Int>? = null,
    @SerializedName("afternoon_hours")
    val afternoonHours: List<Int>? = null,
    @SerializedName("night_hours")
    val nightHours: List<Int>? = null,
    @SerializedName("morning_hour_colors")
    val morningHourColors: String? = null,
    @SerializedName("afternoon_hour_colors")
    val afternoonHourColors: String? = null,
    @SerializedName("night_hour_colors")
    val nightHourColors: String? = null
) {
    // Safe accessors with defaults
    fun safeViewSchedule(): Boolean = viewSchedule ?: true
    fun safeHourRange(): List<Int> {
        val start = viewScheduleHourRange?.getOrNull(0)?.coerceIn(0, 23) ?: 6
        val end = viewScheduleHourRange?.getOrNull(1)?.coerceIn(0, 23) ?: 23
        return listOf(minOf(start, end), maxOf(start, end))
    }
    fun safeViewTimeRange(): Int = viewTimeRange ?: 2
    fun safeBackgroundColor(): String = backgroundColor ?: "FFFFFF"
    fun safeSkipCurrentActivity(): Boolean = skipCurrentActivity ?: true
    fun safeLanguage(): String? = language?.takeIf { it.isNotBlank() }
    fun safeEnableColoredHours(): Boolean = enableColoredHours ?: false
    fun safeMorningHours(): List<Int> = listOf(
        morningHours?.getOrNull(0)?.coerceIn(0, 23) ?: 6,
        morningHours?.getOrNull(1)?.coerceIn(0, 23) ?: 13
    )
    fun safeAfternoonHours(): List<Int> = listOf(
        afternoonHours?.getOrNull(0)?.coerceIn(0, 23) ?: 14,
        afternoonHours?.getOrNull(1)?.coerceIn(0, 23) ?: 19
    )
    fun safeNightHours(): List<Int> = listOf(
        nightHours?.getOrNull(0)?.coerceIn(0, 23) ?: 20,
        nightHours?.getOrNull(1)?.coerceIn(0, 23) ?: 5
    )
    fun safeMorningHourColors(): String = morningHourColors?.takeIf { it.isNotBlank() } ?: "FFF9C4"
    fun safeAfternoonHourColors(): String = afternoonHourColors?.takeIf { it.isNotBlank() } ?: "FFE0B2"
    fun safeNightHourColors(): String = nightHourColors?.takeIf { it.isNotBlank() } ?: "BBDEFB"
}

/**
 * Patch request — only send the fields that changed.
 * All fields are nullable so Gson will skip nulls.
 */
data class UserConfigPatchRequest(
    @SerializedName("view_schedule")
    val viewSchedule: Boolean? = null,
    @SerializedName("view_schedule_hour_range")
    val viewScheduleHourRange: List<Int>? = null,
    @SerializedName("view_time_range")
    val viewTimeRange: Int? = null,
    @SerializedName("background_color")
    val backgroundColor: String? = null,
    @SerializedName("skip_current_activity")
    val skipCurrentActivity: Boolean? = null,
    @SerializedName("language")
    val language: String? = null,
    @SerializedName("enable_colored_hours")
    val enableColoredHours: Boolean? = null,
    @SerializedName("morning_hours")
    val morningHours: List<Int>? = null,
    @SerializedName("afternoon_hours")
    val afternoonHours: List<Int>? = null,
    @SerializedName("night_hours")
    val nightHours: List<Int>? = null,
    @SerializedName("morning_hour_colors")
    val morningHourColors: String? = null,
    @SerializedName("afternoon_hour_colors")
    val afternoonHourColors: String? = null,
    @SerializedName("night_hour_colors")
    val nightHourColors: String? = null
)

