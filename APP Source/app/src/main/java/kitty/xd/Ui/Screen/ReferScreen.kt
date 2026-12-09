package kitty.xd.Ui.Screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calcgoon.android.R
import kitty.xd.Ui.AppFont
import kitty.xd.Utils.AppServerApi
import kotlinx.coroutines.delay

@Composable
fun ReferScreen(
    points: Int = 0,
    referralCode: String,
    totalReferrals: Int = 0,
    totalReferCoins: Int = 0,
    referredBy: String? = null,
    referrerName: String? = null,
    referralsList: List<AppServerApi.ReferralItem> = emptyList(),
    onApplyReferral: (String) -> Unit = {},
    statusMessage: String? = null,
    onDismissMessage: () -> Unit = {}
) {
    val context = LocalContext.current
    var inputCode by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessBadge by remember { mutableStateOf(false) }

    val isAlreadyReferred = !referredBy.isNullOrEmpty()
    val codeToDisplay = if (referralCode.isNotEmpty() && referralCode != "BF-LOADING") referralCode else "BH-ABCDEF"

    // Toast status message & trigger 2-second badge popup fade out
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            isSubmitting = false
            if (msg.contains("applied", ignoreCase = true) || msg.contains("+")) {
                showSuccessBadge = true
                delay(2000)
                showSuccessBadge = false
            }
            onDismissMessage()
        }
    }

    val scrollState = rememberScrollState()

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

        // Gift Box Image (@reffer.jpg)
        Image(
            painter = painterResource(id = R.drawable.reffer),
            contentDescription = "Refer Gift Box",
            modifier = Modifier.size(190.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Title: Refer & Earn
        Text(
            text = "Refer & Earn",
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = Color(0xFF111827)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Subtitle: Invite friends & Earn Coins
        Text(
            text = "Invite friends & Earn Coins",
            fontFamily = AppFont,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            color = Color(0xFF2563EB)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Referral Code Dark Capsule Box
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF333333)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = codeToDisplay,
                    fontFamily = AppFont,
                    fontSize = 18.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Copy & Share Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(0.85f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Copy Button
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Referral Code", codeToDisplay)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied referral code!", Toast.LENGTH_SHORT).show()
                    },
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFE0E0E0)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "Copy",
                        fontFamily = AppFont,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )
                }
            }

            // Share Button
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Use my referral code $codeToDisplay on Brave Follow to earn +500 coins!"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Referral Code"))
                    },
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFE0E0E0)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "Share",
                        fontFamily = AppFont,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )
                }
            }
        }

        // Enter Referral Code Section (Only shown if NOT referred yet)
        if (!isAlreadyReferred) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Have a refferal Code ?",
                fontFamily = AppFont,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color(0xFFDC2626)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    placeholder = {
                        Text(
                            text = "Enter Code",
                            fontSize = 15.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFE0E0E0),
                        unfocusedContainerColor = Color(0xFFE0E0E0),
                        disabledContainerColor = Color(0xFFE0E0E0),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedTextColor = Color(0xFF111827),
                        unfocusedTextColor = Color(0xFF111827)
                    )
                )

                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isSubmitting && inputCode.isNotBlank()) {
                            if (inputCode.isNotBlank()) {
                                isSubmitting = true
                                onApplyReferral(inputCode.trim())
                            }
                        },
                    shape = CircleShape,
                    color = Color(0xFFE0E0E0)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF16A34A),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF16A34A),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Submit",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Temporary 2-second popup badge animation right after submission
        AnimatedVisibility(
            visible = showSuccessBadge,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFDCFCE7),
                    border = BorderStroke(1.dp, Color(0xFF22C55E)),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "✓ Referral Code Applied (+500 🪙)",
                            color = Color(0xFF15803D),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Your Referrals List Section
        Column(
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Referrals (${referralsList.size})",
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF111827)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Text(
                        text = "Earned: +$totalReferCoins 🪙",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (referralsList.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF3F4F6),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No referrals yet. Share your code to earn 250 - 800 coins per invite!",
                        fontFamily = AppFont,
                        fontSize = 13.sp,
                        color = Color(0xFF6B7280),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                referralsList.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF3F4F6),
                        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = item.model ?: "Android Device",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF111827),
                                    fontFamily = AppFont
                                )
                                Text(
                                    text = "ID: ${item.deviceId ?: "Device"} • ${item.date ?: ""}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                            Text(
                                text = "+${item.earnedCoins ?: 500} 🪙",
                                fontSize = 13.sp,
                                color = Color(0xFF16A34A),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(90.dp))
    }
}
