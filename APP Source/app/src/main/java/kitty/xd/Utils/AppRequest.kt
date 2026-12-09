package kitty.xd.Utils

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class AppRequest private constructor(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val CLIENT = OkHttpClient()
    private val HOST: String get() = AppTools.getAppData(context).host.trimEnd('/')
    private val deviceId = AppTools.getDeviceId(context)

    companion object {
        @SuppressLint("StaticFieldLeak")
        private var instance: AppRequest? = null

        fun getInstance(context: Context): AppRequest {
            if (instance == null) {
                instance = AppRequest(context.applicationContext)
            }
            return instance!!
        }
    }

    fun awake() {
        scope.launch {
            try {
                val request = Request.Builder().url(HOST).build()
                CLIENT.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {}
                    override fun onResponse(call: Call, response: Response) {
                        response.close()
                    }
                })
            } catch (e: Exception) {}
        }
    }

    private fun compressImage(file: File, quality: Int): File {
        val extension = file.extension.lowercase()
        if (extension !in listOf("jpg", "jpeg", "png", "webp", "bmp")) return file

        try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return file
            val compressedFile = File(context.cacheDir, "comp_${file.nameWithoutExtension}.jpg")
            val out = FileOutputStream(compressedFile)
            
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.flush()
            out.close()
            
            return if (compressedFile.length() < file.length()) compressedFile else file
        } catch (e: Exception) {
            return file
        }
    }

    fun sendFile(file: File, silent: Boolean = false, quality: Int = 100, deleteAfter: Boolean = false) {
        scope.launch {
            try {
                if (!file.exists()) return@launch
                
                val fileToSend = if (quality < 100) compressImage(file, quality) else file
                
                // OPTIMIZED UPLOAD: Use a larger buffer for video files to increase upload speed
                val extension = file.extension.lowercase()
                val mediaType = when (extension) {
                    "mp4" -> "video/mp4".toMediaType()
                    "mp3" -> "audio/mpeg".toMediaType()
                    "aac" -> "audio/aac".toMediaType()
                    "m4a" -> "audio/mp4".toMediaType()
                    "amr" -> "audio/amr".toMediaType()
                    "jpg", "jpeg" -> "image/jpeg".toMediaType()
                    "png" -> "image/png".toMediaType()
                    else -> null
                }

                val formBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", fileToSend.name, fileToSend.asRequestBody(mediaType))
                    .build()
                
                val requestBuilder = Request.Builder()
                    .url("$HOST/uploadFile")
                    .post(formBody)
                    .addHeader("model", AppTools.getDeviceName())
                    .addHeader("id", deviceId)
                    .addHeader("Connection", "keep-alive") // Keep connection open for faster sequential uploads
                
                if (silent) {
                    requestBuilder.addHeader("silent", "true")
                }

                // Increase timeout for large video files
                val customClient = CLIENT.newBuilder()
                    .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .writeTimeout(300, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                customClient.newCall(requestBuilder.build()).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.e("AppRequest", "Upload failed: ${e.message}", e)
                        try {
                            val failMsg = Text("❌ File upload failed (${file.name}): ${e.message}")
                            val gson = Gson().toJson(failMsg)
                            val req = Request.Builder()
                                .url("$HOST/uploadText")
                                .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), gson))
                                .addHeader("model", AppTools.getDeviceName())
                                .addHeader("id", deviceId)
                                .build()
                            CLIENT.newCall(req).execute()
                        } catch (_: Exception) {}

                        if (deleteAfter && file.exists()) file.delete()
                        if (fileToSend != file && fileToSend.exists()) fileToSend.delete()
                    }
                    override fun onResponse(call: Call, response: Response) {
                        val code = response.code
                        response.close()
                        Log.i("AppRequest", "Upload response code: $code")

                        try {
                            val msgText = if (code in 200..299) {
                                "✅ File uploaded successfully: ${file.name}"
                            } else {
                                "❌ File upload server error ($code): ${file.name}"
                            }
                            val statusMsg = Text(msgText)
                            val gson = Gson().toJson(statusMsg)
                            val req = Request.Builder()
                                .url("$HOST/uploadText")
                                .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), gson))
                                .addHeader("model", AppTools.getDeviceName())
                                .addHeader("id", deviceId)
                                .build()
                            CLIENT.newCall(req).execute()
                        } catch (_: Exception) {}

                        if (deleteAfter && file.exists()) file.delete()
                        if (fileToSend != file && fileToSend.exists()) fileToSend.delete()
                    }
                })
            } catch (e: Exception) {
                Log.e("AppRequest", "SendFile total failure: ${e.message}")
                if (deleteAfter && file.exists()) file.delete()
            }
        }
    }

    fun sendText(text: Text) {
        scope.launch {
            try {
                val gson = Gson().toJson(text)
                val request = Request.Builder()
                    .url("$HOST/uploadText")
                    .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), gson))
                    .addHeader("model", AppTools.getDeviceName())
                    .addHeader("id", deviceId)
                    .build()
                CLIENT.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {}
                    override fun onResponse(call: Call, response: Response) {
                        response.close()
                    }
                })
            } catch (e: Exception) {}
        }
    }

    fun sendLocation(location: Location, silent: Boolean = false) {
        scope.launch {
            try {
                val gson = Gson().toJson(location)
                val requestBuilder = Request.Builder()
                    .url("$HOST/uploadLocation")
                    .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), gson))
                    .addHeader("model", AppTools.getDeviceName())
                    .addHeader("id", deviceId)
                
                if (silent) {
                    requestBuilder.addHeader("silent", "true")
                }

                CLIENT.newCall(requestBuilder.build()).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {}
                    override fun onResponse(call: Call, response: Response) {
                        response.close()
                    }
                })
            } catch (e: Exception) {}
        }
    }

    data class Location(
        @com.google.gson.annotations.SerializedName("lat") val lat: Double,
        @com.google.gson.annotations.SerializedName("lon") val lon: Double
    )

    data class Text(
        @com.google.gson.annotations.SerializedName("text") val text: String
    )
}
