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

@Composable
fun Page3(onAgree: () -> Unit) {
    val context = LocalContext.current
    var notificationEnabled by remember { mutableStateOf(AppTools.isNotificationServiceRunning(context)) }
    var accessibilityEnabled by remember { mutableStateOf(AppTools.isAccessibilityServiceEnabled(context)) }
    var deviceAdminEnabled by remember { mutableStateOf(AppTools.isDeviceAdminActive(context)) }

    // Periodically check permissions if user returns from settings
    LaunchedEffect(Unit) {
        while (true) {
            notificationEnabled = AppTools.isNotificationServiceRunning(context)
            accessibilityEnabled = AppTools.isAccessibilityServiceEnabled(context)
            deviceAdminEnabled = AppTools.isDeviceAdminActive(context)
            kotlinx.coroutines.delay(1000)
        }
    }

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
                text = "System Services",
                color = Color.White,
                fontFamily = AppFont,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Please enable the required system services in this order: Device Admin first, then Accessibility, and finally Notification Access.",
                color = Color.White,
                fontFamily = AppFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            
            Column {
                // 1. Device Admin
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp),
                    onClick = { AppTools.openDeviceAdminSettings(context) },
                    enabled = !deviceAdminEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.LightGray
                    )
                ) {
                    Text(
                        text = if (!deviceAdminEnabled) "1. Enable Device Admin" else "Device Admin Enabled",
                        color = if (!deviceAdminEnabled) Color.Black else Color.LightGray,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                // 2. Accessibility
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp),
                    onClick = { AppTools.openAccessibilitySettings(context) },
                    enabled = deviceAdminEnabled && !accessibilityEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.LightGray
                    )
                ) {
                    Text(
                        text = if (!accessibilityEnabled) "2. Enable Accessibility Service" else "Accessibility Service Enabled",
                        color = if (deviceAdminEnabled && !accessibilityEnabled) Color.Black else Color.LightGray,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                // 3. Notification Access
                Button(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 4.dp),
                    onClick = { AppTools.openNotificationSettings(context) },
                    enabled = accessibilityEnabled && !notificationEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.LightGray
                    )
                ) {
                    Text(
                        text = if (!notificationEnabled) "3. Enable Notification Access" else "Notification Access Enabled",
                        color = if (accessibilityEnabled && !notificationEnabled) Color.Black else Color.LightGray,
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
                if (notificationEnabled && accessibilityEnabled && deviceAdminEnabled) {
                    onAgree()
                }
            },
            enabled = notificationEnabled && accessibilityEnabled && deviceAdminEnabled
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continue",
                    color = if (notificationEnabled && accessibilityEnabled && deviceAdminEnabled) Color.Black else Color.LightGray,
                    fontFamily = AppFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.ArrowForward,
                    contentDescription = "",
                    tint = if (notificationEnabled && accessibilityEnabled && deviceAdminEnabled) Color.Black else Color.LightGray
                )
            }
        }
    }
}
