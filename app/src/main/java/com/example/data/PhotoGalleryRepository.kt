package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.model.AspectRatioOption
import com.example.model.GalleryPhoto
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class PhotoGalleryRepository(
    private val context: Context,
    private val settingsRepository: CameraSettingsRepository,
) {
    private val photosDir: File by lazy {
        File(context.filesDir, "photos").apply { mkdirs() }
    }

    private val localPhotosFlow = MutableStateFlow<List<GalleryPhoto>>(emptyList())

    val allPhotosFlow: Flow<List<GalleryPhoto>> = combine(
        localPhotosFlow,
        settingsRepository.deletedSampleIdsFlow,
    ) { local, deletedSampleIds ->
        local + samplePhotos.filterNot { it.id in deletedSampleIds }
    }

    suspend fun loadLocalPhotos() = withContext(Dispatchers.IO) {
        val files = photosDir.listFiles { file ->
            file.isFile && file.extension.equals("jpg", ignoreCase = true)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()

        localPhotosFlow.value = files.map { file -> buildLocalGalleryPhoto(file) }
    }

    fun createCaptureOutputFile(): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(photosDir, "OPTIC_$stamp.jpg")
    }

    suspend fun finalizeCapturedPhoto(
        file: File,
        aspectRatio: AspectRatioOption,
    ): GalleryPhoto = withContext(Dispatchers.IO) {
        if (aspectRatio == AspectRatioOption.RATIO_1_1) {
            cropToSquareInPlace(file)
        }
        saveCopyToMediaStore(file)
        val photo = buildLocalGalleryPhoto(file)
        localPhotosFlow.value = listOf(photo) + localPhotosFlow.value.filterNot { it.id == photo.id }
        photo
    }

    suspend fun deletePhoto(photo: GalleryPhoto) = withContext(Dispatchers.IO) {
        if (photo.isLocal && photo.localFilePath != null) {
            runCatching { File(photo.localFilePath).delete() }
                .onFailure { Log.w("OpticCamera", "Failed to delete ${photo.localFilePath}", it) }
            localPhotosFlow.value = localPhotosFlow.value.filterNot { it.id == photo.id }
        } else {
            settingsRepository.markSamplePhotoDeleted(photo.id)
        }
    }

    private fun cropToSquareInPlace(file: File) {
        runCatching {
            val original = BitmapFactory.decodeFile(file.absolutePath) ?: return
            val size = minOf(original.width, original.height)
            val x = (original.width - size) / 2
            val y = (original.height - size) / 2
            val cropped = Bitmap.createBitmap(original, x, y, size, size)
            if (cropped !== original) {
                FileOutputStream(file).use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                cropped.recycle()
            }
            original.recycle()
        }.onFailure { Log.w("OpticCamera", "Failed to crop ${file.name} to square", it) }
    }

    private fun saveCopyToMediaStore(file: File) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DCIM}/Optic",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }.onFailure { Log.w("OpticCamera", "Failed to publish ${file.name} to MediaStore", it) }
    }

    private fun buildLocalGalleryPhoto(file: File): GalleryPhoto {
        val timestamp = formatTimestamp(file.lastModified())
        val metadata = extractExifSummary(file)
        return GalleryPhoto(
            id = "local_${file.name}",
            imageModel = file,
            alt = "Captured with Optic Camera",
            timestamp = timestamp,
            metadata = metadata,
            isLocal = true,
            localFilePath = file.absolutePath,
        )
    }

    private fun formatTimestamp(millis: Long): String {
        val now = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        val diffHours = (now - millis) / (1000 * 60 * 60)
        return when {
            diffHours < 24 -> "Today, ${timeFmt.format(Date(millis))}"
            diffHours < 48 -> "Yesterday, ${timeFmt.format(Date(millis))}"
            else -> dateFmt.format(Date(millis))
        }
    }

    private fun extractExifSummary(file: File): String {
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            val mp = ((options.outWidth.toLong() * options.outHeight.toLong()) / 1_000_000.0)
                .takeIf { it > 0.0 }
                ?.let { "${it.roundToInt().coerceAtLeast(1)} MP" }
                ?: "12 MP"

            val exif = ExifInterface(file.absolutePath)
            val aperture = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" } ?: "f/1.8"
            val exposure = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.toDoubleOrNull()?.let { sec ->
                if (sec > 0 && sec < 1.0) "1/${(1.0 / sec).roundToInt()}s" else "${sec}s"
            } ?: "1/60s"
            "$mp · $aperture · $exposure"
        }.getOrDefault("12 MP · f/1.8 · 1/60s")
    }

    companion object {
        private const val URL_CITY_WINDOWS =
            "https://lh3.googleusercontent.com/aida/ALJJyrC1jwYaFA8bP9updQcdvSDqIGZ10I7EHL-g_zaEze4IVt_SKxyoX6GcLoe0Kq3Lp9xWhWyIJ4MrEEznFPIGbjLr7adLcLH3YxdnsvmlmI0frzKfzzDmYu_peq0fdIj-_aqENkSzpaC-2IXBiwaAWUKgT5vCwM4gA0rS4EwicmpSaaFoHJatnWWK_0IQA9RKDGoIrg9nLb_A0FP--3TzHqV7vadluCvpSg98NFIfS7e-i9VJz-I_DyOPBBSZYQ"
        private const val URL_STREET_DUSK =
            "https://lh3.googleusercontent.com/aida/ALJJyrB_6ErjrsVEZs3_xaCK4g1WpDybbfJyWA0wFBYjhqC9hO5BB65Vbw8J9GyU0k419EstCUc_I40oJ9maeRWLGK4XT3fvAal1JRfvXng8KJeL8ZoasH-p4DO8t6K8NzDaxClZ78Im5WivD3FeVMqx1b2v1pERAl5Ua0wmhObPQXjRyWUu8ud7EAXnwMN7RtN6SEY1YKCo4-iRBzw_XMHvxb4B_-ciymANEML1sDy2hbyEnvaz7wHe9cObkoFdpCd2c8Y"
        private const val URL_RAINY_CROSSWALK =
            "https://lh3.googleusercontent.com/aida/ALJJyrCKBKZIIa4iCcJiYxYZr__DhA9Ibys6MVmKX-iYmn_PhzX-X8oY4sGKGsUybRTxnoE9DGcYEm3Et5h-fNWWn3CrH_jFnF5zJ9-j-6oWVpI-K_u0iYiWrYVOyZp0rXvXsplG3kZLEZ_biAfx1yGke-mCUVmN4vnrkVqK_dBlVJOOBx8wM5Lqe4P1s-j4L6yf88fHMwB7Mi6b126xveDgS0QdpL6fpIMhFuz2BUJ7bAcpxgit-zt7TRwIesiRxoocVQ"
        private const val URL_NEON_DINER =
            "https://lh3.googleusercontent.com/aida/ALJJyrCaHR0WBk9HVT31Q6UE_q_I4w1_-o82iL7FqFzvaqcAuy5Y2Z9EhFdNzGY0JK6bdU1Fu6AnCd9Udvw7FCJB2jHWMZw1kCIZ8VqJVat9u9vft8F2u2Nhk5MBTNujp2hEXqx8oK-bVDHMeGmepbwxeDux039cxoZZ0hsLBzHNnBPN8wplxz9dJmyG4Yk2kVb53uGfuxBKBSnRdbtUZErxfS4BuR9BxJPnoFT5QnZF_dAr5y4O4bolggwRYws"
        private const val URL_BICYCLE_WALL =
            "https://lh3.googleusercontent.com/aida/ALJJyrAhEGU6e2uB4L9GNef3D3EF1BHWnvYI2MUijul6Rqy53tOgZ933Jojfe4rHd9B2W_LTlu_MhkWmeG8vBwjCNgTHMIuodIxXv1WYOL2y6uP7MrikTcD4WDjENgHMDayFQ2HiLa7x-yJMzdE9kEnjQn2qYblm9IfZp9ge6eoKagvJXDBJAfmMvxh7d8s84I1JGtlO1ORwtk_-OoFJRpnGiW49Z6xC0gSphxUSSaaUfifSScORebQLDdSiwsmuQw"
        private const val URL_CONCRETE_STAIRS =
            "https://lh3.googleusercontent.com/aida/ALJJyrCpO6z79ps0P9KSkPslMJePEZI3KrJ5SjcQh9veTuMx13md3hMsh_w8ggUZJvvIQMKN3Al0dHit2luZdbrbQNdEjiMXVK1nIJHxRa4j3z0C55X2fFnVqMI5U4fGOXVhYiLgLq-mYA-ZWXfQV_IKo0omfyY6_svXe8ruknBEZU05Z02EML2aUrcZheYKN6FXroz94R5nxAj_v2E5JpUIKa2uuAviOvu16EIiJTNY7__YmeHqjusMt7ksPQKw1UInJg"
        private const val URL_COFFEE_TABLE =
            "https://lh3.googleusercontent.com/aida/ALJJyrAPobLE_Q9yefe1d705WttPmMwhSzuiGgteUmom3dKkWdpM1PXP8wqsd24aA1kyTpBPKBkk0L194B-Lu0KMr0aCKCQL_sBBwtxVcbfhKicHrRWWS5ZDsqQv2KHEPBYvzUGeFl-V98sbGUnameYAidMNlznQF7D3tSNPe9f-NTyOQOXdIRiA3rOb-E63w0h1tZ5CiJWl204U5O60L3cExgy3Sz_Pg4HJ3SQRIPT0iM1QK8slHlqkKIgpv9ILAA"
        private const val URL_SUBWAY_PLATFORM =
            "https://lh3.googleusercontent.com/aida/ALJJyrANpmxRDoiuHTjrPgqTFigUnCoaah9tVnxOs57UICGvs7vYdSxW21goG-lOJGDztD2rNpDGAMHuVP8Qh8BtVy7OIz01-Q5OS1C7GAG3oNX7y-RL2WD1zbzM1tblipvtpydmE_shJLrsd559bNMaddj-jYqOAEpelaLfGSfAm7iNliS6pllg1pyMOIituLeA2xpVwnTMWxn6h0X5kZvWxoGxdky2tyC6MiK11W-jEG6SyKWOTsBu66qTuv-dr_DcsQ"
        private const val URL_GREENHOUSE_FERNS =
            "https://lh3.googleusercontent.com/aida/ALJJyrBYm397GvQ2QxdvkJbNDjeiTUd6hOaK9ZuJLHNZnatz80GDlk_xIT8YJzSiOSgc1mCMZuoKhi846PbiSF4UYmGUP_LGjA0tmAXzuF5BsXyynQFhX3KAQTOFFO24JoDomGZTF-VKhvpcD5cYnE00hfyWAY9eve1YlnwhKhAlOOtxNMkiWv1NaI8Q1IK_CQYL-GXKCiQiMBlz3rVOO40bp9oPJul1R1TxX2BRvcrp1NWfV_9hQQgqiKWqoQt-5Gpgtsk"

        private val samplePhotos = listOf(
            sample("sample_01", URL_CITY_WINDOWS, "Illuminated apartment windows at dusk", "Today, 18:42", "12 MP · f/1.8 · 1/60s"),
            sample("sample_02", URL_STREET_DUSK, "Quiet urban street at dusk", "Today, 18:39", "12 MP · f/1.8 · 1/50s"),
            sample("sample_03", URL_RAINY_CROSSWALK, "Wet crosswalk reflecting streetlights", "Today, 18:14", "12 MP · f/1.8 · 1/40s"),
            sample("sample_04", URL_NEON_DINER, "Corner diner glowing at night", "Today, 17:58", "12 MP · f/1.8 · 1/60s"),
            sample("sample_05", URL_NEON_DINER, "Corner diner glowing at night", "Today, 17:31", "12 MP · f/2.0 · 1/125s"),
            sample("sample_06", URL_BICYCLE_WALL, "Commuter bicycle against brick wall", "Today, 16:45", "12 MP · f/1.8 · 1/250s"),
            sample("sample_07", URL_CONCRETE_STAIRS, "Concrete stairs with diagonal shadows", "Today, 15:20", "12 MP · f/1.8 · 1/500s"),
            sample("sample_08", URL_COFFEE_TABLE, "Pour-over coffee and notebook on wooden table", "Today, 09:12", "12 MP · f/1.8 · 1/120s"),
            sample("sample_09", URL_SUBWAY_PLATFORM, "Tiled underground metro platform", "Yesterday, 21:05", "12 MP · f/1.8 · 1/60s"),
            sample("sample_10", URL_GREENHOUSE_FERNS, "Lush green ferns inside glasshouse", "Yesterday, 14:18", "12 MP · f/1.8 · 1/100s"),
            sample("sample_11", URL_RAINY_CROSSWALK, "Evening street reflections", "Yesterday, 19:40", "12 MP · f/1.8 · 1/50s"),
            sample("sample_12", URL_CITY_WINDOWS, "City apartments at twilight", "Yesterday, 18:55", "12 MP · f/1.8 · 1/60s"),
            sample("sample_13", URL_CONCRETE_STAIRS, "Architectural concrete steps", "Dec 3, 15:02", "12 MP · f/1.8 · 1/400s"),
            sample("sample_14", URL_BICYCLE_WALL, "Bicycle parked in afternoon sun", "Dec 3, 16:10", "12 MP · f/1.8 · 1/320s"),
            sample("sample_15", URL_NEON_DINER, "Warm diner window at night", "Dec 2, 22:14", "12 MP · f/1.8 · 1/40s"),
            sample("sample_16", URL_COFFEE_TABLE, "Morning espresso setup", "Dec 2, 08:45", "12 MP · f/1.8 · 1/120s"),
            sample("sample_17", URL_SUBWAY_PLATFORM, "Subway station perspective", "Dec 1, 20:30", "12 MP · f/1.8 · 1/60s"),
            sample("sample_18", URL_STREET_DUSK, "Dusk street lighting", "Dec 1, 17:22", "12 MP · f/2.0 · 1/160s"),
            sample("sample_19", URL_GREENHOUSE_FERNS, "Botanical conservatory foliage", "Nov 30, 13:15", "12 MP · f/1.8 · 1/90s"),
            sample("sample_20", URL_STREET_DUSK, "Dusk avenue looking west", "Nov 30, 17:48", "12 MP · f/1.8 · 1/50s"),
            sample("sample_21", URL_CITY_WINDOWS, "Twilight facade lights", "Nov 29, 18:10", "12 MP · f/1.8 · 1/60s"),
            sample("sample_22", URL_RAINY_CROSSWALK, "Rain-slicked city intersection", "Nov 29, 19:04", "12 MP · f/1.8 · 1/45s"),
            sample("sample_23", URL_BICYCLE_WALL, "Matte black frame in golden hour", "Nov 28, 16:33", "12 MP · f/1.8 · 1/250s"),
            sample("sample_24", URL_COFFEE_TABLE, "Cafe window light and notes", "Nov 28, 10:05", "12 MP · f/1.8 · 1/100s"),
        )

        private fun sample(
            id: String,
            url: String,
            alt: String,
            timestamp: String,
            metadata: String,
        ) = GalleryPhoto(
            id = id,
            imageModel = url,
            alt = alt,
            timestamp = timestamp,
            metadata = metadata,
            isLocal = false,
            remoteUrl = url,
        )
    }
}
