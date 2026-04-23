package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class UsersResponse(
    @SerializedName("successful")
    val successful: Boolean,
    @SerializedName("data")
    val data: List<ApiUser>?,
    @SerializedName("message")
    val message: String?
)

data class ApiUser(
    @SerializedName("_id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("surname")
    val surname: String?,
    @SerializedName("username")
    val username: String,
    @SerializedName("role")
    val role: Int,
    @SerializedName("assigned_users")
    val assignedUsers: List<String>?,
    @SerializedName("photo")
    val photo: String?,
    @SerializedName("calendar_id")
    val calendarId: String? = null,
    @SerializedName("birthday")
    val birthday: String? = null
)

