package cat.oscar.plantyourday.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cat.oscar.plantyourday.network.ApiConfig
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_BASE64_CHARS = 8_000_000 // Limite defensivo para evitar OOM con payloads muy grandes.
private const val DEFAULT_PROFILE_IMAGE_URL = "https://wallpapers.com/images/hd/blank-default-pfp-wue0zko1dfxs9z2c.jpg"

@Composable
fun UserPhotoImage(
    photo: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackUrl: String = DEFAULT_PROFILE_IMAGE_URL
) {
    var imageModel by remember { mutableStateOf<Any?>(null) }
    var hasLoadError by remember { mutableStateOf(false) }

    LaunchedEffect(photo, fallbackUrl) {
        hasLoadError = false
        imageModel = null

        if (photo.isNullOrBlank()) {
            imageModel = fallbackUrl
            return@LaunchedEffect
        }

        runCatching {
            if (photo.startsWith("http://") || photo.startsWith("https://")) {
                return@runCatching photo
            }

            withContext(Dispatchers.IO) {
                decodePhotoToBitmapSafely(photo)
            }
        }.onSuccess { model ->
            if (model == null) {
                imageModel = fallbackUrl
            } else {
                imageModel = model
            }
        }.onFailure {
            hasLoadError = true
            imageModel = fallbackUrl
        }
    }

    if (imageModel != null) {
        AsyncImage(
            model = imageModel,
            contentDescription = "Foto de perfil",
            modifier = modifier,
            contentScale = contentScale,
            onError = {
                val errorMsg = it.result.throwable.message ?: "Unknown error"
                android.util.Log.e("UserPhotoImage", "Error loading image: $imageModel. Error: $errorMsg")
                if (imageModel != fallbackUrl) {
                    hasLoadError = true
                    imageModel = fallbackUrl
                }
            }
        )
    } else {
        FallbackPhoto(modifier)
    }
}

private fun decodePhotoToBitmapSafely(photo: String): Bitmap? {
    return try {
        val base64Part = when {
            photo.startsWith("data:image") -> photo.substringAfter("base64,", "")
            else -> photo
        }.trim()

        if (base64Part.isBlank() || base64Part.length > MAX_BASE64_CHARS) return null

        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        decodeSampledBitmap(bytes, reqWidth = 512, reqHeight = 512)
    } catch (_: Throwable) {
        null
    }
}

private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

    val sample = calculateInSampleSize(bounds, reqWidth, reqHeight)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }

    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        var halfHeight = height / 2
        var halfWidth = width / 2

        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
            halfHeight = height / 2
            halfWidth = width / 2
        }
    }

    return inSampleSize.coerceAtLeast(1)
}

@Composable
private fun FallbackPhoto(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color.Black, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "Icono por defecto",
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}