package kitty.xd.Ui.Screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.calcgoon.android.R
import kitty.xd.Ui.AppFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class FloatItem(val id: Long)

@Composable
fun LiquidGlassCoinBadge(
    points: Int,
    isDarkTheme: Boolean = false
) {
    val bgBrush = if (isDarkTheme) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF2563EB).copy(alpha = 0.15f),
                Color(0xFF2563EB).copy(alpha = 0.05f)
            )
        )
    }

    val borderColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.35f)
    } else {
        Color(0xFF2563EB).copy(alpha = 0.35f)
    }

    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E293B)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "🪙", fontSize = 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$points",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = textColor,
                    fontFamily = AppFont
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    points: Int,
    onCoinTap: () -> Unit,
    statusMessage: String?,
    onDismissMessage: () -> Unit
) {
    val scrollState = rememberScrollState()
    var isPressed by remember { mutableStateOf(false) }
    var floatingTexts by remember { mutableStateOf(listOf<FloatItem>()) }
    val scope = rememberCoroutineScope()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "coinBounce"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Row with Liquid Glass Coin Badge Top Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.brave),
                    contentDescription = "Brave Icon",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Brave Follow",
                    fontFamily = AppFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White
                )
            }

            // Liquid Glass Coin Container Top Right
            LiquidGlassCoinBadge(points = points, isDarkTheme = true)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Status banner if any
        statusMessage?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2E)),
                border = BorderStroke(1.dp, Color(0xFFEC4899).copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = msg, color = Color(0xFFF472B6), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissMessage) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF94A3B8))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Center Coin Image with bounce animation and floating +1 effect
        Box(
            modifier = Modifier
                .size(240.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onCoinTap()
                    isPressed = true
                    val newItemId = System.currentTimeMillis()
                    floatingTexts = floatingTexts + FloatItem(newItemId)
                    scope.launch {
                        delay(60)
                        isPressed = false
                        delay(500)
                        floatingTexts = floatingTexts.filter { id -> id.id != newItemId }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.coin),
                contentDescription = "Coin",
                modifier = Modifier
                    .fillMaxSize()
                    .scale(scale)
            )

            // Floating +1 animations
            floatingTexts.forEach { _ ->
                Box(
                    modifier = Modifier
                        .offset(y = (-85).dp)
                        .zIndex(1f)
                ) {
                    Text(
                        text = "+1 🪙",
                        color = Color(0xFFFACC15),
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        fontFamily = AppFont
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Coin Count Number
        Text(
            text = "$points",
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            fontSize = 54.sp,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(4.dp))

        // "Coins" Label
        Text(
            text = "Coins",
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(80.dp))
    }
}
