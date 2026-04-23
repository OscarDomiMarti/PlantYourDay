package cat.oscar.plantyourday.utils

import android.graphics.Bitmap
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * Utility function to process an image:
 * 1. Resize it to 400x400.
 * 2. Compress it to JPG format with 25% quality.
 * 3. Return the result as a Base64 string.
 *
 * @param bitmap The raw image bitmap to process.
 * @return The Base64 encoded string of the processed JPG image.
 */
fun processAndEncodeImage(bitmap: Bitmap): String {
    // 1. Resize the image to 400x400
    val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 400, 400, true)

    // 2. Convert to JPG format with 25% quality compression
    val outputStream = ByteArrayOutputStream()
    resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 25, outputStream)

    // 3. Return the result as a Base64 string
    val byteArray = outputStream.toByteArray()
    
    // Cleanup resized bitmap if it's different from the original
    if (resizedBitmap != bitmap) {
        resizedBitmap.recycle()
    }

    return Base64.encodeToString(byteArray, Base64.NO_WRAP)
}
