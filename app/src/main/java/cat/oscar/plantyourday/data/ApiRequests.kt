package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

/**
 * DTOs de peticiones simples a la API, consolidados en un único archivo.
 */

data class AssignStudentRequest(
    @SerializedName("student_id")
    val studentId: String
)

data class AssignUsersRequest(
    @SerializedName("user_ids")
    val userIds: List<String>
)

data class CalendarTodoRequest(
    @SerializedName("action_id")
    val actionId: String,
    @SerializedName("hour_from")
    val hourFrom: Int,
    @SerializedName("hour_to")
    val hourTo: Int
)

data class UpdateStepsRequest(
    @SerializedName("steps_done")
    val stepsDone: Int
)

data class UpdateTutorRequest(
    @SerializedName("assigned_users")
    val assignedUsers: List<String>
)

data class UserDataRequest(
    @SerializedName("_id")
    val id: String,
    @SerializedName("date")
    val date: String
)

