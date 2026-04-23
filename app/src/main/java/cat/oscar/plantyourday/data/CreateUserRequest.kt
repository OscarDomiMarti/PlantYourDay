package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class CreateUserRequest(
    @SerializedName("name")
    val name: String,
    @SerializedName("surname")
    val surname: String,
    @SerializedName("username")
    val username: String,
    @SerializedName("password")
    val password: String,
    @SerializedName("role")
    val role: Int,
    @SerializedName("assigned_users")
    val assignedUsers: List<String> = emptyList(),
    @SerializedName("photo")
    val photo: String = "",
    @SerializedName("birthday")
    val birthday: String = "",
    @SerializedName("extra_info")
    val extraInfo: Map<String, Any> = emptyMap()
)

