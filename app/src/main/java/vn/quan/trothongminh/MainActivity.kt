package vn.quan.trothongminh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import vn.quan.trothongminh.ui.RentalApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if(isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xFF83D5C3), secondary = Color(0xFFB4CCC5))
            else lightColorScheme(primary = Color(0xFF146C60), onPrimary = Color.White,
                primaryContainer = Color(0xFFCDEFE5), secondary = Color(0xFF50655F),
                background = Color(0xFFF7FAF8), surface = Color(0xFFF7FAF8))
            MaterialTheme(colorScheme = colors) { RentalApp() }
        }
    }
}
