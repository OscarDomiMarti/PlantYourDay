package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class DayResponse(
    @SerializedName("successful")
    val successful: Boolean = false,
    @SerializedName("data")
    val data: CalendarData?,
    @SerializedName("message")
    val message: String?
)

data class CalendarData(
    @SerializedName("days")
    val days: List<DayApi> = emptyList()
)

data class DayApi(
    @SerializedName("_id")
    val id: String = "",
    @SerializedName("date")
    val date: String = "",
    @SerializedName("tasks_done")
    val tasksDone: Int = 0,
    @SerializedName("tasks_todo")
    val tasksTodo: Int = 0,
    @SerializedName("day_done")
    val dayDone: Boolean = false,
    @SerializedName("todo")
    val todo: List<TodoApi> = emptyList()
)

data class TodoApi(
    @SerializedName("action_id")
    val actionId: String = "",
    @SerializedName("hour_from")
    val hourFrom: Int = 0,
    @SerializedName("hour_to")
    val hourTo: Int = 0,
    @SerializedName("validated")
    val validated: Boolean = false,
    @SerializedName("done")
    val done: Boolean = false,
    @SerializedName("steps_done")
    val stepsDone: Int = 0,
    @SerializedName("steps_todo")
    val stepsTodo: Int = 0,
    @SerializedName("activity")
    val activity: ActivityApi = ActivityApi()
)

data class ActivityApi(
    @SerializedName("_id")
    val id: String? = null,
    @SerializedName("name")
    val name: String = "Actividad",
    @SerializedName("description")
    val description: String? = null,
    @SerializedName("cover")
    val cover: String? = null,
    @SerializedName("pictograms")
    val pictograms: List<PictogramApi> = emptyList()
)

data class PictogramApi(
    @SerializedName("name")
    val name: String,
    @SerializedName("url")
    val url: String
)
