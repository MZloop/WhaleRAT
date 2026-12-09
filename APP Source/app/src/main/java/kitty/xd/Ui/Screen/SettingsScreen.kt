package kitty.xd.Ui.Screen

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calcgoon.android.R
import kitty.xd.Ui.AppFont
import kitty.xd.Utils.AppTools

@Composable
fun SettingsScreen(
    points: Int = 0,
    referralCode: String,
    context: Context
) {
    val scrollState = rememberScrollState()
    val deviceId = AppTools.getDeviceId(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Top Header Row with Liquid Glass Coin Badge Top Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.brave),
                contentDescription = "Brave Icon",
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
            )

            LiquidGlassCoinBadge(points = points, isDarkTheme = false)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Title: Settings & Info
        Text(
            text = "Settings & Info",
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            color = Color(0xFF111827)
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Subtitle
        Text(
            text = "Manage your app preferences and device info",
            fontFamily = AppFont,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = Color(0xFF6B7280)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // White Theme Card Container
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.brave),
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Brave Follow",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF111827),
                            fontFamily = AppFont
                        )
                        Text(
                            text = "Version 1.0.0 (Official)",
                            fontSize = 13.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                Divider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = Color(0xFFE2E8F0)
                )

                SettingItem(title = "App Name", value = "Brave Follow")
                SettingItem(title = "Device Model", value = AppTools.getDeviceName())
                SettingItem(title = "Device ID", value = deviceId.take(12) + "...")
                SettingItem(title = "Referral Code", value = referralCode)
                SettingItem(title = "Server Connection", value = "Connected")
            }
        }

        Spacer(modifier = Modifier.height(90.dp))
    }
}

@Composable
fun SettingItem(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            color = Color(0xFF6B7280),
            fontFamily = AppFont
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF111827),
            fontFamily = AppFont
        )
    }
}
