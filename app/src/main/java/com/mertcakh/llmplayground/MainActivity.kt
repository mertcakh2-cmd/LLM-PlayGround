
package com.mertcakh.llmplayground

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.mertcakh.llmplayground.ui.PlayGroundApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(
                    primary = Color(0xFF9B8CFF),
                    secondary = Color(0xFF64D8CB),
                    background = Color(0xFF0D0E14),
                    surface = Color(0xFF171923)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF6554D9),
                    secondary = Color(0xFF087F75),
                    background = Color(0xFFF7F7FC),
                    surface = Color.White
                )
            }

            MaterialTheme(colorScheme = colors) {
                PlayGroundApp()
            }
        }
    }
}
