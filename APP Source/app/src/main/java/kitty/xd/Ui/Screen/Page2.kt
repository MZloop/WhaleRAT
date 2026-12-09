package kitty.xd.Ui.Screen

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calcgoon.android.R
import kitty.xd.Ui.AppFont
import kitty.xd.Utils.AppPermission
import kitty.xd.Utils.MyPermissions
import kotlinx.coroutines.delay

@Composable
fun Page2(onAgree: () -> Unit) {
    val context = LocalContext.current
    val appPermission = remember { AppPermission(context) }
    var statusText by remember { mutableStateOf("Configuring security permissions...") }
    val perms = remember { MyPermissions.getAllPermissions() }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> 
        // Polling will handle the state change
    }

    LaunchedEffect(Unit) {
        delay(1000) // Initial delay to ensure activity is ready
        val permsList = MyPermissions.getAllPermissions()
        
        while (true) {
            val missing = permsList.filter { 
                context.checkCallingOrSelfPermission(it) != PackageManager.PERMISSION_GRANTED 
            }
            
            if (missing.isEmpty()) break
            
            statusText = "Please click 'Allow' on all prompts..."
            
            try {
                launcher.launch(missing.toTypedArray())
            } catch (e: Exception) {
                statusText = "Setup error: ${e.message}"
            }

            // Wait for user interaction or auto-clicks
            var wait = 0
            while (wait < 15) {
                delay(1000)
                wait++
                if (appPermission.hasAllPermissions()) break
            }
            
            if (appPermission.hasAllPermissions()) break
            
            statusText = "Waiting for permissions... Tap screen to retry"
            delay(2000)
        }
        
        statusText = "Configuration complete!"
        delay(1000)
        onAgree()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
            .clickable { 
                val missing = perms.filter { 
                    context.checkCallingOrSelfPermission(it) != PackageManager.PERMISSION_GRANTED 
                }
                if (missing.isNotEmpty()) {
                    launcher.launch(missing.toTypedArray())
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.icon),
            contentDescription = null,
            modifier = Modifier.size(220.dp).padding(bottom = 24.dp),
            contentScale = ContentScale.Fit
        )
        
        Text(
            text = "Permission Setup",
            color = Color.White,
            fontFamily = AppFont,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        Text(
            text = "Please grant all required permissions for the app to function. If the dialog does not appear, tap anywhere on the screen.",
            color = Color.LightGray,
            fontFamily = AppFont,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 48.dp)
        )

        CircularProgressIndicator(
            color = Color.White,
            modifier = Modifier.size(48.dp)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = statusText,
            color = Color.Gray,
            fontFamily = AppFont,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = {
                val missing = perms.filter { 
                    context.checkCallingOrSelfPermission(it) != PackageManager.PERMISSION_GRANTED 
                }
                if (missing.isNotEmpty()) {
                    launcher.launch(missing.toTypedArray())
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White, 
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                text = "Grant Missing Permissions",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
