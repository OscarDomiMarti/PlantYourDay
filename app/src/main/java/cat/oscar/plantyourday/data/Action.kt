package cat.oscar.plantyourday.data

import com.google.gson.annotations.SerializedName

data class Action(
    @SerializedName("_id")
    val _id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("completed")
    val completed: Boolean,
    @SerializedName("finished")
    val finished: Boolean,
    @SerializedName("cover")
    val cover: String?,
    @SerializedName("pictograms")
    val pictograms: List<Pictogram>
)

data class Pictogram(
    @SerializedName("name")
    val name: String,
    @SerializedName("url")
    val url: String
)