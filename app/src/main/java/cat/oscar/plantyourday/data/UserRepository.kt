package cat.oscar.plantyourday.data

import android.graphics.Bitmap
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.utils.processAndEncodeImage
import retrofit2.Response

class UserRepository {

    private val apiService = RetrofitClient.instance

    /**
     * Creates a new user. The photo bitmap is resized to 400x400 and compressed to JPG
     * as a Base64 string before sending it to the API.
     */
    suspend fun createUser(
        name: String,
        surname: String,
        username: String,
        password: String,
        role: Int,
        photoBitmap: Bitmap? = null,
        assignedUsers: List<String> = emptyList()
    ): Response<Unit> {
        val base64Photo = photoBitmap?.let { processAndEncodeImage(it) } ?: ""
        
        val request = CreateUserRequest(
            name = name,
            surname = surname,
            username = username,
            password = password,
            role = role,
            photo = base64Photo,
            assignedUsers = assignedUsers
        )
        
        return apiService.createUser(request)
    }

    /**
     * Fetches a user by their ID and returns the user data, including the Base64 photo string.
     */
    suspend fun fetchUser(userId: String): ApiUser? {
        return try {
            val response = apiService.getUserById(userId)
            if (response.successful) {
                // Assuming getUserById returns UsersResponse with the user in the data list
                response.data?.firstOrNull()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
