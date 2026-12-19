package com.amdbuysell.app.data

import android.content.Context
import android.net.Uri
import com.amdbuysell.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uploads images to Cloudinary (free tier, unsigned preset) because Firebase Storage
 * now requires the paid Blaze plan for new projects. See docs/DECISIONS.md (ADR-002).
 */
@Singleton
class ImageUploader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {
    suspend fun upload(uri: Uri, folder: String = "ads"): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            check(BuildConfig.CLOUDINARY_CLOUD_NAME.isNotBlank()) { "Cloudinary is not configured (see docs/SETUP.md)" }
            val bytes = ImageCompressor.compress(context, uri)
            val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", "img.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
                .addFormDataPart("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
                .addFormDataPart("folder", "amdbuysell/$folder")
                .build()
            val req = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/${BuildConfig.CLOUDINARY_CLOUD_NAME}/image/upload")
                .post(body).build()
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                check(res.isSuccessful) { "Upload failed (${res.code})" }
                JSONObject(text).getString("secure_url")
            }
        }
    }
}
