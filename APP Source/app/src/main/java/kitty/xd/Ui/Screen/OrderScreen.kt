package kitty.xd.Ui.Screen

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calcgoon.android.R
import kitty.xd.Ui.AppFont

@Composable
fun OrderScreen(
    points: Int = 0,
    onBoost: (String, String, Int, Int) -> Unit,
    statusMessage: String?,
    onDismissMessage: () -> Unit
) {
    val context = LocalContext.current
    var handle by remember { mutableStateOf("") }
    val selectedPlatform = "Instagram"
    val scrollState = rememberScrollState()

    // Show status message in Toast
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            onDismissMessage()
        }
    }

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

        // Pixelated Diamond Image (@order.jpg)
        Image(
            painter = painterResource(id = R.drawable.icon),
            contentDescription = "Order Diamond",
            modifier = Modifier.size(180.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Title: Order Followers
        Text(
            text = "Order Followers",
            fontFamily = AppFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            color = Color(0xFF111827)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Instagram Handle / Username Input Field
        TextField(
            value = handle,
            onValueChange = { handle = it },
            placeholder = {
                Text(
                    text = "Enter Instagram @username",
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            singleLine = true,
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

        Spacer(modifier = Modifier.height(16.dp))

        // Followers Packages (500 Followers = 1000 Points)
        val packages = listOf(Pair(100, 200), Pair(500, 1000), Pair(1000, 2000))
        packages.forEach { (count, cost) ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF3F4F6),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB))
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$count Instagram Followers",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF111827),
                            fontFamily = AppFont
                        )
                        Text(
                            text = "Cost: $cost 🪙",
                            fontSize = 13.sp,
                            color = Color(0xFF2563EB),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = {
                            if (handle.trim().isEmpty()) {
                                Toast.makeText(context, "Please enter your Instagram @username first", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            onBoost(handle.trim(), selectedPlatform, cost, count)
                            handle = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Order",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(90.dp))
    }
}
