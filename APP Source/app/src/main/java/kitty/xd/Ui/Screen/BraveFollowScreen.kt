package kitty.xd.Ui.Screen

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kitty.xd.Utils.AppServerApi

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Refer : Screen("refer", "Refer", Icons.Default.Share)
    object Order : Screen("order", "Order", Icons.Default.ShoppingCart)
    object Setting : Screen("setting", "Setting", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BraveFollowScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { AppServerApi(context) }
    val prefs = remember { context.getSharedPreferences("brave_follow_prefs", Context.MODE_PRIVATE) }

    var currentTab by remember { mutableStateOf<Screen>(Screen.Home) }
    var points by remember { mutableStateOf(prefs.getInt("coin_count", 10)) }
    var referralCode by remember { mutableStateOf("BF-LOADING") }
    var referredBy by remember { mutableStateOf<String?>(null) }
    var referrerName by remember { mutableStateOf<String?>(null) }
    var totalReferrals by remember { mutableStateOf(0) }
    var totalReferCoins by remember { mutableStateOf(0) }
    var referralsList by remember { mutableStateOf<List<AppServerApi.ReferralItem>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Save points to SharedPreferences AND sync with server in real-time
    LaunchedEffect(points) {
        prefs.edit().putInt("coin_count", points).apply()
        scope.launch {
            api.syncCoins(points)
        }
    }

    // Auto-refresh user balance and referrals from server every 2 seconds across all screens
    LaunchedEffect(Unit) {
        while (true) {
            api.registerUser(null) { response ->
                if (response != null && response.success && response.user != null) {
                    if (response.user.points > points) {
                        points = response.user.points
                    }
                    referralCode = response.user.referralCode
                    referredBy = response.user.referredBy
                    referrerName = response.user.referrerName
                    totalReferrals = response.user.totalReferrals
                    totalReferCoins = response.user.totalReferCoins ?: 0
                    referralsList = response.user.referralsList ?: emptyList()
                }
                isLoading = false
            }
            delay(2000)
        }
    }

    val darkBg = Color(0xFF121212)
    val containerBg = if (currentTab == Screen.Home) darkBg else Color.White

    Scaffold(
        containerColor = containerBg,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(36.dp),
                    color = Color(0xFFE2E8F0),
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val items = listOf(Screen.Home, Screen.Refer, Screen.Setting, Screen.Order)
                        items.forEach { screen ->
                            val isSelected = currentTab == screen
                            val itemColor = if (isSelected) Color(0xFF111827) else Color(0xFF4B5563)

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { currentTab = screen }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFCBD5E1),
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = screen.icon,
                                                contentDescription = screen.title,
                                                tint = itemColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = screen.icon,
                                            contentDescription = screen.title,
                                            tint = itemColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = screen.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = itemColor
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBg)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                Screen.Home -> HomeScreen(
                    points = points,
                    onCoinTap = {
                        points += 1
                    },
                    statusMessage = statusMessage,
                    onDismissMessage = { statusMessage = null }
                )
                Screen.Refer -> ReferScreen(
                    points = points,
                    referralCode = referralCode,
                    totalReferrals = totalReferrals,
                    totalReferCoins = totalReferCoins,
                    referredBy = referredBy,
                    referrerName = referrerName,
                    referralsList = referralsList,
                    onApplyReferral = { code ->
                        scope.launch {
                            api.applyReferral(code) { resp ->
                                if (resp != null && resp.success && resp.user != null) {
                                    points = resp.user.points
                                    referredBy = resp.user.referredBy
                                    referrerName = resp.user.referrerName
                                    totalReferrals = resp.user.totalReferrals
                                    totalReferCoins = resp.user.totalReferCoins ?: 0
                                    referralsList = resp.user.referralsList ?: emptyList()
                                    statusMessage = resp.message ?: "Referral applied successfully!"
                                } else {
                                    statusMessage = resp?.error ?: "Invalid referral code."
                                }
                            }
                        }
                    },
                    statusMessage = statusMessage,
                    onDismissMessage = { statusMessage = null }
                )
                Screen.Order -> OrderScreen(
                    points = points,
                    onBoost = { handle, platform, cost, count ->
                        scope.launch {
                            api.registerUser(null) { infoResp ->
                                val currentServerPoints = infoResp?.user?.points ?: points
                                points = currentServerPoints
                                if (currentServerPoints < cost) {
                                    statusMessage = "Insufficient coins! Package costs $cost 🪙, but you have $currentServerPoints 🪙."
                                    return@registerUser
                                }

                                api.boostFollowers(handle, platform, cost, count) { res ->
                                    if (res != null && res.has("success") && res.get("success").asBoolean) {
                                        points = res.get("points").asInt
                                        statusMessage = res.get("message").asString
                                    } else {
                                        statusMessage = res?.get("error")?.asString ?: "Insufficient coins for this boost package."
                                    }
                                }
                            }
                        }
                    },
                    statusMessage = statusMessage,
                    onDismissMessage = { statusMessage = null }
                )
                Screen.Setting -> SettingsScreen(
                    points = points,
                    referralCode = referralCode,
                    context = context
                )
            }
        }
    }
}
