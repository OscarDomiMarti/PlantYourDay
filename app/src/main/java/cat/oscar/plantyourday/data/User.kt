package cat.oscar.plantyourday.data

// Usuario.kt
data class User(
    val _id: String,
    val name: String,
    val surname: String,
    val username: String,
    val role: Int,
    val calendar_id: String,
    val student_center: String,
    val tutor_id: List<String>
)