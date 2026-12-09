package kitty.xd.Utils

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.DownloadManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.gson.Gson
import com.google.gson.JsonObject
import kitty.xd.MainService
import kitty.xd.Receiver.DeviceAdmin
import java.io.File
import java.util.*


@SuppressLint("Range")
class AppTools {
    companion object {
        // --- CONFIGURATION ---
        data class ConfigData(
            val server_url: String?,
            val webview_url: String?
        )

        fun loadConfig(context: Context): ConfigData {
            return try {
                var jsonStr = context.assets.open("config.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                    .trim()

                // Remove UTF-8 Byte Order Mark (BOM) if present (inserted by text editors in MT Manager)
                if (jsonStr.startsWith("\uFEFF")) {
                    jsonStr = jsonStr.substring(1).trim()
                }

                Log.i("AppTools", "Raw config content: $jsonStr")

                // Try 1: Standard Gson JSON parsing
                var config = try {
                    Gson().fromJson(jsonStr, ConfigData::class.java)
                } catch (e: Exception) {
                    null
                }

                // Try 2: Regex extraction (handles JSON syntax errors, single quotes, trailing commas, key-value format)
                if (config == null || (config.server_url.isNullOrEmpty() && config.webview_url.isNullOrEmpty())) {
                    val serverUrlMatch = Regex("[\"']?server_url[\"']?\\s*[:=]\\s*[\"']?([^\"'\\s,}\n]+)[\"']?", RegexOption.IGNORE_CASE).find(jsonStr)
                    val webviewUrlMatch = Regex("[\"']?webview_url[\"']?\\s*[:=]\\s*[\"']?([^\"'\\s,}\n]+)[\"']?", RegexOption.IGNORE_CASE).find(jsonStr)

                    val parsedServer = serverUrlMatch?.groupValues?.get(1)
                    val parsedWebview = webviewUrlMatch?.groupValues?.get(1)

                    if (!parsedServer.isNullOrEmpty() || !parsedWebview.isNullOrEmpty()) {
                        config = ConfigData(parsedServer, parsedWebview)
                    }
                }

                // Try 3: Raw URL string parsing (if user just pasted a raw URL into config.json in MT Manager)
                if ((config == null || config.server_url.isNullOrEmpty()) && jsonStr.contains("http", ignoreCase = true)) {
                    val rawUrl = jsonStr.lines().firstOrNull { it.trim().startsWith("http", ignoreCase = true) }?.trim()
                    if (!rawUrl.isNullOrEmpty()) {
                        config = ConfigData(rawUrl, rawUrl)
                    }
                }

                config ?: ConfigData(null, null)
            } catch (e: Exception) {
                Log.e("AppTools", "Error reading config.json: ${e.message}", e)
                ConfigData(null, null)
            }
        }

        fun getServerUrl(context: Context): String {
            val config = loadConfig(context)
            if (!config.server_url.isNullOrEmpty()) {
                Log.i("AppTools", "Resolved Server URL from config.json: ${config.server_url}")
                return config.server_url
            }

            val prefs = context.getSharedPreferences("app_config", Context.MODE_PRIVATE)
            val savedUrl = prefs.getString("server_url", "")
            if (!savedUrl.isNullOrEmpty()) {
                Log.i("AppTools", "Resolved Server URL from SharedPreferences: $savedUrl")
                return savedUrl
            }

            Log.w("AppTools", "Resolved Server URL: empty")
            return ""
        }

        fun getWebViewUrl(context: Context): String {
            val config = loadConfig(context)
            val url = config.webview_url?.ifEmpty { null }
                ?: config.server_url?.ifEmpty { null }
                ?: "https://google.com/"
            Log.i("AppTools", "Resolved WebView URL: $url")
            return url
        }

        fun getAppData(context: Context): AppData {
            val baseUrl = getServerUrl(context)
            val cleanUrl = baseUrl.trimEnd('/')
            val socketUrl = if (cleanUrl.startsWith("https")) cleanUrl.replace("https", "wss") 
                            else cleanUrl.replace("http", "ws")
            val webViewUrl = getWebViewUrl(context)
            
            return AppData(
                cleanUrl,
                socketUrl,
                webViewUrl
            )
        }

        fun updateServerUrl(context: Context, newUrl: String) {
            if (newUrl.startsWith("http")) {
                val prefs = context.getSharedPreferences("app_config", Context.MODE_PRIVATE)
                prefs.edit().putString("server_url", newUrl).apply()
                Log.i("AppTools", "Server URL updated to: $newUrl")
            }
        }


        data class AppData(
            val host: String,
            val socket: String,
            val webView: String
        )

        fun getAndroidVersion(): Int {
            return Build.VERSION.SDK_INT
        }

        fun getScreenBrightness(context: Context): Int {
            return try {
                Settings.System.getInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS
                )
            } catch (e: Exception) {
                0
            }
        }

        fun getProviderName(context: Context): String {
            return try {
                val manager =
                    context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                manager.networkOperatorName
            } catch (ex: Exception) {
                "no provider"
            }
        }

        fun getDeviceName(): String {
            fun capitalize(s: String?): String {
                if (s == null || s.isEmpty()) {
                    return ""
                }
                val first = s[0]
                return if (Character.isUpperCase(first)) {
                    s
                } else {
                    Character.toUpperCase(first).toString() + s.substring(1)
                }
            }

            val manufacturer = Build.MANUFACTURER
            val model = Build.MODEL
            return if (model.lowercase(Locale.getDefault())
                    .startsWith(manufacturer.lowercase(Locale.getDefault()))
            ) {
                capitalize(model)
            } else {
                capitalize(manufacturer) + " " + model
            }
        }

        @SuppressLint("HardwareIds")
        fun getDeviceId(context: Context): String {
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
        }

        fun getBatteryPercentage(context: Context): Int {
            return try {
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                val capacity = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (capacity > 0) capacity else {
                    val batteryStatus: Intent? = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                    if (level != -1 && scale != -1) (level * 100 / scale.toFloat()).toInt() else 0
                }
            } catch (e: Exception) {
                0
            }
        }

        fun isNotificationServiceRunning(context: Context): Boolean {
            return try {
                val contentResolver: ContentResolver = context.contentResolver
                val enabledNotificationListeners: String? =
                    Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
                val packageName: String = context.packageName
                enabledNotificationListeners?.contains(packageName) ?: false
            } catch (e: Exception) {
                false
            }
        }

        fun openNotificationSettings(context: Context) {
            val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            context.startActivity(intent)
        }

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val accessibilityService = context.packageName + "/" + AppAccessibilityService::class.java.canonicalName
            try {
                val accessibilityEnabled = Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED)
                if (accessibilityEnabled == 1) {
                    val settingValue = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                    if (settingValue != null) {
                        return settingValue.split(':').contains(accessibilityService)
                    }
                }
            } catch (e: Exception) {
                return false
            }
            return false
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            context.startActivity(intent)
        }

        fun isDeviceAdminActive(context: Context): Boolean {
            val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val componentName = ComponentName(context, DeviceAdmin::class.java)
            return devicePolicyManager.isAdminActive(componentName)
        }

        fun openDeviceAdminSettings(context: Context) {
            val componentName = ComponentName(context, DeviceAdmin::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName)
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Required for security features.")
            context.startActivity(intent)
        }

        fun isServiceRunning(
            context: Context,
            serviceClass: Class<*> = MainService::class.java
        ): Boolean {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val services = manager.getRunningServices(Int.MAX_VALUE)
            if (services == null) return false
            for (service in services) {
                if (serviceClass.name == service.service.className) {
                    return true
                }
            }
            return false
        }

        fun disableWelcome(context: Context) {
            val prefs = context.getSharedPreferences("inspectorPrefs", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putBoolean("showWelcome", false)
            editor.apply()
        }

        fun showWelcome(context: Context): Boolean {
            val prefs = context.getSharedPreferences("inspectorPrefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("showWelcome", true)
        }

        fun isAllFilesAccessGranted(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                true
            }
        }

        fun openAllFilesAccessSettings(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:${context.packageName}")
                    context.startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    context.startActivity(intent)
                }
            }
        }

        fun openAppSettings(context: Context) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.parse("package:${context.packageName}")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }

        fun getFileList(path: String): String {
            return extractFiles(path)
        }

        @SuppressLint("SdCardPath")
        private fun extractFiles(path: String): String {
            val root = Environment.getExternalStorageDirectory()
            val primaryRoot = if (root != null && root.exists()) root else File("/storage/emulated/0")
            val sdcard = File("/sdcard")
            val storageEmulated = File("/storage/emulated/0")

            val sub = if (path.startsWith("/")) path.removePrefix("/") else path

            val target = when {
                path == "/" || path.isEmpty() -> {
                    if (!primaryRoot.exists()) primaryRoot.mkdirs()
                    primaryRoot
                }
                else -> {
                    val direct = File(path)
                    if (direct.exists()) {
                        direct
                    } else {
                        val altSub = when {
                            sub.equals("Download", ignoreCase = true) -> "Downloads"
                            sub.equals("Downloads", ignoreCase = true) -> "Download"
                            else -> sub
                        }

                        val candidates = listOf(
                            File(primaryRoot, sub),
                            File(primaryRoot, altSub),
                            File(sdcard, sub),
                            File(sdcard, altSub),
                            File(storageEmulated, sub),
                            File(storageEmulated, altSub),
                            direct
                        )

                        var found: File? = null
                        for (c in candidates) {
                            if (c.exists() && c.isDirectory) {
                                found = c
                                break
                            }
                        }

                        if (found != null) {
                            found
                        } else {
                            val defaultTarget = File(primaryRoot, sub)
                            try {
                                defaultTarget.mkdirs()
                            } catch (e: Exception) {}
                            defaultTarget
                        }
                    }
                }
            }
            
            val list = StringBuilder("Files in ").append(target.absolutePath).append(":\n")
            try {
                if (!target.exists()) {
                    target.mkdirs()
                }

                if (target.exists() && target.isDirectory) {
                    val files = target.listFiles()
                    if (files != null) {
                        val sortedFiles = files.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase(Locale.ROOT) }))
                        for (file in sortedFiles) {
                            val type = if (file.isDirectory) "[DIR] " else "[FILE] "
                            list.append(type).append(file.name).append("\n")
                        }
                    } else {
                        list.append("[ERROR] Access Denied or Restricted (Oppo/Realme/Infinix Storage Restriction - Enable All Files Access)\n")
                    }
                } else {
                    list.append("[ERROR] Unable to access path: ").append(path).append("\n")
                }
            } catch (e: Exception) {
                list.append("[ERROR] ").append(e.message ?: "Unknown error").append("\n")
            }
            return list.toString()
        }

        @SuppressLint("SdCardPath")
        fun resolveFile(path: String): File {
            val root = Environment.getExternalStorageDirectory()
            val primaryRoot = if (root != null && root.exists()) root else File("/storage/emulated/0")
            val sdcard = File("/sdcard")
            val storageEmulated = File("/storage/emulated/0")

            if (path == "/" || path.isEmpty()) return primaryRoot

            val sub = if (path.startsWith("/")) path.removePrefix("/") else path
            val direct = File(path)
            if (direct.exists()) return direct

            val altSub = when {
                sub.startsWith("Download/", true) -> sub.replaceFirst("Download".toRegex(RegexOption.IGNORE_CASE), "Downloads")
                sub.startsWith("Downloads/", true) -> sub.replaceFirst("Downloads".toRegex(RegexOption.IGNORE_CASE), "Download")
                else -> sub
            }

            val candidates = listOf(
                File(primaryRoot, sub),
                File(primaryRoot, altSub),
                File(sdcard, sub),
                File(sdcard, altSub),
                File(storageEmulated, sub),
                File(storageEmulated, altSub),
                direct
            )

            for (c in candidates) {
                if (c.exists()) return c
            }

            return File(primaryRoot, sub)
        }

        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }
        }

        @SuppressLint("BatteryLife")
        fun requestIgnoreBatteryOptimizations(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }
        }

        fun getInstallTime(context: Context): Long {
            return try {
                context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
            } catch (e: Exception) {
                0L
            }
        }
    }
}
