package kitty.xd.Utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
//
object MyPermissions {
    fun getAllPermissions(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            permissions.add(Manifest.permission.READ_PHONE_NUMBERS)
            permissions.add(Manifest.permission.ANSWER_PHONE_CALLS)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            permissions.add(Manifest.permission.PROCESS_OUTGOING_CALLS)
        }

        return permissions.toTypedArray()
    }
}

class AppPermission(private val context: Context) {
    fun getPerms(onPermissionsChecked: (Boolean) -> Unit) {
        val perms = MyPermissions.getAllPermissions()
        Dexter
            .withContext(context)
            .withPermissions(*perms)
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                    val allGranted = report?.areAllPermissionsGranted() ?: false
                    onPermissionsChecked(allGranted)
                }

                override fun onPermissionRationaleShouldBeShown(
                    p0: MutableList<PermissionRequest>?,
                    p1: PermissionToken?
                ) {
                    p1?.continuePermissionRequest()
                }
            }).check()
    }

    fun hasAllPermissions(): Boolean {
        val perms = MyPermissions.getAllPermissions()
        for (perm in perms) {
            if (context.checkCallingOrSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
                // Ignore background location as it requires special flow usually
                if (perm == Manifest.permission.ACCESS_BACKGROUND_LOCATION) continue
                return false
            }
        }
        return true
    }

    fun checkReadExternalStorage(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager()
        }
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.READ_EXTERNAL_STORAGE
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }

    fun checkManageExternalStorage(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun checkWriteExternalStorage(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }

    fun checkReadSms(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission2 = Manifest.permission.READ_SMS
        val checkPrem2: Int = context.checkCallingOrSelfPermission(requiredPermission2)
        return checkPrem2 == granted
    }

    fun checkReceiveSms(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.RECEIVE_SMS
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }

    fun checkSendSms(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission3 = Manifest.permission.SEND_SMS
        val checkPrem3: Int = context.checkCallingOrSelfPermission(requiredPermission3)
        return checkPrem3 == granted
    }

    fun checkReadCallLog(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.READ_CALL_LOG
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }

    fun checkReadContacts(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.READ_CONTACTS
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }
    fun checkCaptureMic(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.RECORD_AUDIO
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }
    fun checkCaptureCam(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.CAMERA
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }
    fun checkGetLocation(): Boolean {
        val granted = PackageManager.PERMISSION_GRANTED
        val requiredPermission = Manifest.permission.ACCESS_FINE_LOCATION
        val checkPrem: Int = context.checkCallingOrSelfPermission(requiredPermission)
        return checkPrem == granted
    }
}
