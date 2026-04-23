package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class StatsResponse(
    @SerializedName("successful")
    val successful: Boolean,
    @SerializedName("data")
    val data: StatsData?,
    @SerializedName("message")
    val message: String?
)

data class StatsData(
    @SerializedName("top_completed")
    val topCompleted: List<ActivityStat>,
    @SerializedName("top_skipped")
    val topSkipped: List<ActivityStat>
)

data class ActivityStat(
    @SerializedName("activity_id")
    val activityId: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("count")
    val count: Int
)
