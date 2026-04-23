package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class DaysSinceResetResponse(
    @SerializedName("successful")
    val successful: Boolean,
    @SerializedName("data")
    val data: DaysSinceResetData?,
    @SerializedName("message")
    val message: String?
)

data class DaysSinceResetData(
    @SerializedName("days_since_reset")
    val daysSinceReset: Int
)
