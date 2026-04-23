package cat.oscar.plantyourday.network

import retrofit2.http.Header
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.HTTP
import cat.oscar.plantyourday.data.LoginRequest
import cat.oscar.plantyourday.data.LoginResponse
import cat.oscar.plantyourday.data.RefreshTokenResponse
import cat.oscar.plantyourday.data.DayResponse
import cat.oscar.plantyourday.data.UserDataRequest
import cat.oscar.plantyourday.data.UsersResponse
import cat.oscar.plantyourday.data.AssignStudentRequest
import cat.oscar.plantyourday.data.AssignUsersRequest
import cat.oscar.plantyourday.data.CreateUserRequest
import cat.oscar.plantyourday.data.CreateActivityRequest
import cat.oscar.plantyourday.data.CreateActivityResponse
import cat.oscar.plantyourday.data.ActivitiesResponse
import cat.oscar.plantyourday.data.CalendarTodoRequest
import cat.oscar.plantyourday.data.UpdateStepsRequest
import cat.oscar.plantyourday.data.UserConfigResponse
import cat.oscar.plantyourday.data.UserConfigPatchRequest
import cat.oscar.plantyourday.data.StatsResponse
import cat.oscar.plantyourday.data.DaysSinceResetResponse
import retrofit2.http.PATCH
import retrofit2.Response

interface MyApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("auth/refresh")
    suspend fun refreshToken(@Header("Authorization") authHeader: String): RefreshTokenResponse

    @GET("calendar/{calendarId}")
    suspend fun getCalendarById(
        @Path("calendarId") calendarId: String
    ): DayResponse

    @GET("api/calendar/{calendarId}")
    suspend fun getCalendarByIdApi(
        @Path("calendarId") calendarId: String
    ): DayResponse

    @GET("calendar/{calendarId}")
    suspend fun getTodayCalendar(
        @Path("calendarId") calendarId: String,
        @Query("d") fecha: String
    ): DayResponse

    @GET("calendar/{user_id}")
    suspend fun getActivitiesForDay(
        @Path("user_id") userId: String,
        @Query("d") date: String
    ): DayResponse

    @POST("api/user/data")
    suspend fun sendUserData(
        @Body request: UserDataRequest
    ): Response<DayResponse>

    @GET("users/")
    suspend fun getUsers(): UsersResponse

    @POST("users/{id}/assign")
    suspend fun assignStudentToTutor(
        @Path("id") tutorId: String,
        @Header("Authorization") authHeader: String,
        @Body request: AssignStudentRequest
    ): Response<Unit>

    @POST("users/{id}/assign")
    suspend fun assignUsersToTutor(
        @Path("id") tutorId: String,
        @Header("Authorization") authHeader: String,
        @Body request: AssignUsersRequest
    ): Response<Unit>

    @HTTP(method = "DELETE", path = "users/{id}/assign", hasBody = true)
    suspend fun unassignUsersFromTutor(
        @Path("id") tutorId: String,
        @Header("Authorization") authHeader: String,
        @Body request: AssignUsersRequest
    ): Response<Unit>

    @GET("users/{id}")
    suspend fun getUserById(
        @Path("id") id: String
    ): UsersResponse

    @POST("users/")
    suspend fun createUser(
        @Body request: CreateUserRequest
    ): Response<Unit>

    @GET("activities/")
    suspend fun getActivities(): ActivitiesResponse

    @POST("activities/")
    suspend fun createActivity(
        @Body request: CreateActivityRequest
    ): CreateActivityResponse

    @POST("calendar/{day_id}/todo")
    suspend fun addTodoToDay(
        @Path("day_id") dayId: String,
        @Body request: CalendarTodoRequest
    ): Response<Unit>

    @POST("calendar/{day_id}/todo")
    suspend fun saveTodoToDay(
        @Path("day_id") dayId: String,
        @Query("d") date: String,
        @Body request: CalendarTodoRequest
    ): Response<Unit>

    @PATCH("calendar/day/{day_id}/task/{task_id}")
    suspend fun updateTaskSteps(
        @Path("day_id") dayId: String,
        @Path("task_id") taskId: String,
        @Body request: UpdateStepsRequest
    ): Response<Unit>

    @POST("calendar/{day_id}/validate/{activity_id}")
    suspend fun validateActivity(
        @Path("day_id") dayId: String,
        @Path("activity_id") activityId: String
    ): Response<Unit>

    @GET("config")
    suspend fun getConfig(): UserConfigResponse

    @GET("users/{user_id}/config")
    suspend fun getUserConfig(
        @Path("user_id") userId: String
    ): UserConfigResponse

    @GET("calendar/{user_id}/days-since-reset")
    suspend fun getDaysSinceReset(
        @Path("user_id") userId: String
    ): DaysSinceResetResponse

    @GET("stats/{user_id}")
    suspend fun getStats(
        @Path("user_id") userId: String
    ): StatsResponse

    @POST("calendar/{user_id}/reset-reward")
    suspend fun resetReward(
        @Path("user_id") userId: String
    ): Response<Unit>

    @PATCH("users/{user_id}/config")
    suspend fun patchUserConfig(
        @Path("user_id") userId: String,
        @Body request: UserConfigPatchRequest
    ): Response<Unit>
}