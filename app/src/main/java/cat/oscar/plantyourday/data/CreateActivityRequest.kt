package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class CreateActivityRequest(
    @SerializedName("name")
    val name: String,
    @SerializedName("description")
    val description: String,
    @SerializedName("cover")
    val cover: String,
    @SerializedName("pictograms")
    val pictograms: List<Pictogram>
)

data class CreateActivityResponse(
    @SerializedName("successful")
    val successful: Boolean,
    @SerializedName("data")
    val data: Action?,
    @SerializedName("message")
    val message: String?
)

data class ActivityResponse(
    @SerializedName("_id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("description")
    val description: String,
    @SerializedName("cover")
    val cover: String,
    @SerializedName("pictograms")
    val pictograms: List<Pictogram>
)

data class ActivitiesResponse(
    @SerializedName("successful")
    val successful: Boolean,
    @SerializedName("data")
    val data: List<ActivityResponse>?,
    @SerializedName("message")
    val message: String?
)

