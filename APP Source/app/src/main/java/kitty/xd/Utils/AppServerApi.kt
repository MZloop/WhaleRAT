package kitty.xd.Utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class AppServerApi(private val context: Context) {
    private val client = OkHttpClient()
    private val gson = Gson()
    private val mainHandler = Handler(Looper.getMainLooper())
    
    // Uses the dedicated app server URL (from config.json)
    private val host: String get() = AppTools.getServerUrl(context).trimEnd('/')

    private fun <T> postCallback(callback: ((T) -> Unit)?, result: T) {
        mainHandler.post {
            callback?.invoke(result)
        }
    }

    data class ReferralItem(
        val model: String?,
        val deviceId: String?,
        val earnedCoins: Int? = null,
        val date: String?
    )

    data class UserProfile(
        val deviceId: String,
        val referralCode: String,
        val points: Int,
        val referredBy: String?,
        val referrerName: String?,
        val totalReferrals: Int,
        val totalReferCoins: Int? = null,
        val model: String?,
        val referralsList: List<ReferralItem>? = null
    )

    data class RegisterResponse(
        val success: Boolean,
        val isNewUser: Boolean,
        val user: UserProfile?,
        val error: String?,
        val message: String? = null
    )

    fun registerUser(referrerCode: String?, callback: (RegisterResponse?) -> Unit) {
        val deviceId = AppTools.getDeviceId(context)
        val model = AppTools.getDeviceName()

        val payload = JsonObject().apply {
            addProperty("deviceId", deviceId)
            addProperty("model", model)
            if (!referrerCode.isNullOrEmpty()) {
                addProperty("referrerCode", referrerCode)
            }
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$host/api/user/register")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("AppServerApi", "Register failed: ${e.message}")
                postCallback(callback, null)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val respBody = response.body?.string() ?: "{}"
                    val result = gson.fromJson(respBody, RegisterResponse::class.java)
                    postCallback(callback, result)
                } catch (e: Exception) {
                    Log.e("AppServerApi", "Register parse error: ${e.message}")
                    postCallback(callback, null)
                } finally {
                    response.close()
                }
            }
        })
    }

    fun syncCoins(points: Int, callback: ((Boolean) -> Unit)? = null) {
        val deviceId = AppTools.getDeviceId(context)
        val payload = JsonObject().apply {
            addProperty("deviceId", deviceId)
            addProperty("points", points)
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$host/api/user/sync-coins")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                postCallback(callback, false)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    postCallback(callback, response.isSuccessful)
                } catch (e: Exception) {
                    postCallback(callback, false)
                } finally {
                    response.close()
                }
            }
        })
    }

    fun applyReferral(referrerCode: String, callback: (RegisterResponse?) -> Unit) {
        val deviceId = AppTools.getDeviceId(context)
        val payload = JsonObject().apply {
            addProperty("deviceId", deviceId)
            addProperty("referrerCode", referrerCode)
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$host/api/user/apply-referral")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                postCallback(callback, null)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val respBody = response.body?.string() ?: "{}"
                    val result = gson.fromJson(respBody, RegisterResponse::class.java)
                    postCallback(callback, result)
                } catch (e: Exception) {
                    postCallback(callback, null)
                } finally {
                    response.close()
                }
            }
        })
    }

    fun claimDaily(callback: (JsonObject?) -> Unit) {
        val deviceId = AppTools.getDeviceId(context)
        val payload = JsonObject().apply {
            addProperty("deviceId", deviceId)
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$host/api/user/claim-daily")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                postCallback(callback, null)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val respBody = response.body?.string() ?: "{}"
                    val json = gson.fromJson(respBody, JsonObject::class.java)
                    postCallback(callback, json)
                } catch (e: Exception) {
                    postCallback(callback, null)
                } finally {
                    response.close()
                }
            }
        })
    }

    fun boostFollowers(handle: String, platform: String, coinsCost: Int, followersCount: Int, callback: (JsonObject?) -> Unit) {
        val deviceId = AppTools.getDeviceId(context)
        val payload = JsonObject().apply {
            addProperty("deviceId", deviceId)
            addProperty("handle", handle)
            addProperty("platform", platform)
            addProperty("coinsCost", coinsCost)
            addProperty("followersCount", followersCount)
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$host/api/user/boost-followers")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                postCallback(callback, null)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val respBody = response.body?.string() ?: "{}"
                    val json = gson.fromJson(respBody, JsonObject::class.java)
                    postCallback(callback, json)
                } catch (e: Exception) {
                    postCallback(callback, null)
                } finally {
                    response.close()
                }
            }
        })
    }
}
