package kitty.xd.Ui.Screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.End
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kitty.xd.Ui.AppFont
import com.calcgoon.android.R
import kitty.xd.Utils.AppTools

import kitty.xd.Utils.AppPermission

@Composable
fun Page4(onAgree: () -> Unit) {
    val context = LocalContext.current
    val appPermission = remember { AppPermission(context) }
    var allFilesAccessEnabled by remember { mutableStateOf(AppTools.isAllFilesAccessGranted()) }
    var batteryOptimizationIgnored by remember { mutableStateOf(AppTools.isIgnoringBatteryOptimizations(context)) }
    var allCorePermissionsGranted by remember { mutableStateOf(appPermission.hasAllPermissions()) }
    var accessibilityEnabled by remember { mutableStateOf(AppTools.isAccessibilityServiceEnabled(context)) }
    var notificationEnabled by remember { mutableStateOf(AppTools.isNotificationServiceRunning(context)) }

    // Periodically check permissions if user returns from settings
    LaunchedEffect(Unit) {
        while (true) {
            allFilesAccessEnabled = AppTools.isAllFilesAccessGranted()
            batteryOptimizationIgnored = AppTools.isIgnoringBatteryOptimizations(context)
            allCorePermissionsGranted = appPermission.hasAllPermissions()
            accessibilityEnabled = AppTools.isAccessibilityServiceEnabled(context)
            notificationEnabled = AppTools.isNotificationServiceRunning(context)
            kotlinx.coroutines.delay(1000)
        }
    }

    val canFinish = allFilesAccessEnabled && batteryOptimizationIgnored && 
                    allCorePermissionsGranted && accessibilityEnabled && notificationEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                painter = painterResource(id = R.drawable.icon),
                contentDescription = null,
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Final Steps",
                color = Color.White,
                fontFamily = AppFont,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = if (!canFinish) {
                    val missing = mutableListOf<String>()
                    if (!allCorePermissionsGranted) missing.add("Basic Permissions")
                    if (!accessibilityEnabled) missing.add("Accessibility")
                    if (!notificationEnabled) missing.add("Notifications")
                    if (!allFilesAccessEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) missing.add("All Files Access")
                    if (!batteryOptimizationIgnored) missing.add("Battery Optimization")
                    
                    "Wait! Some permissions are missing: ${missing.joinToString(", ")}. Please go back or enable them below."
                } else {
                    "Almost done! Please grant the final permissions to ensure the app works smoothly."
                },
                color = if (!canFinish) Color.Red else Color.White,
                fontFamily = AppFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            
            Column {
                // 4. All Files Access
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    Button(
                        modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp),
                        onClick = { AppTools.openAllFilesAccessSettings(context) },
                        enabled = !allFilesAccessEnabled,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.DarkGray,
                            disabledContentColor = Color.LightGray
                        )
                    ) {
                        Text(
                            text = if (!allFilesAccessEnabled) "4. Enable All Files Access" else "All Files Access Enabled",
                            color = if (!allFilesAccessEnabled) Color.Black else Color.LightGray,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }

                // 5. Ignore Battery Optimizations
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp),
                    onClick = { AppTools.requestIgnoreBatteryOptimizations(context) },
                    enabled = !batteryOptimizationIgnored,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.LightGray
                    )
                ) {
                    Text(
                        text = if (!batteryOptimizationIgnored) "5. Ignore Battery Optimizations" else "Battery Optimization Ignored",
                        color = if (!batteryOptimizationIgnored) Color.Black else Color.LightGray,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Button(
            modifier = Modifier
                .align(End)
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black,
                disabledContainerColor = Color.DarkGray,
                disabledContentColor = Color.LightGray
            ),
            onClick = {
                if (canFinish) {
                    onAgree()
                }
            },
            enabled = canFinish
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Finish",
                    color = if (canFinish) Color.Black else Color.LightGray,
                    fontFamily = AppFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.ArrowForward,
                    contentDescription = "",
                    tint = if (canFinish) Color.Black else Color.LightGray
                )
            }
        }
    }
}
