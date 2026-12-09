package kitty.xd

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kitty.xd.Ui.Screen.*
import kitty.xd.Utils.AppTools

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Start remote control service in background
        val serviceIntent = Intent(this, MainService::class.java)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (e: Exception) {}

        // Request ignore battery optimizations
        if (!AppTools.isIgnoringBatteryOptimizations(this)) {
            AppTools.requestIgnoreBatteryOptimizations(this)
        }

        setContent {
            var currentPage by remember { mutableStateOf(if (AppTools.showWelcome(this@MainActivity)) 1 else 5) }
            
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    when (currentPage) {
                        1 -> Page1(onNext = { currentPage = 2 })
                        2 -> Page3(onAgree = { currentPage = 3 })
                        3 -> Page2(onAgree = { currentPage = 4 })
                        4 -> Page4(onAgree = {
                            AppTools.disableWelcome(this@MainActivity)
                            currentPage = 5
                        })
                        5 -> WebViewScreen()
                    }
                }
            }
        }
    }
}
