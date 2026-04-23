package cat.oscar.plantyourday.ui.screens

data class Alumno(
    val id: String,
    val nombre: String,
    val birthday: String? = null,
    val foto: String?,
    val calendarId: String? = null
)

