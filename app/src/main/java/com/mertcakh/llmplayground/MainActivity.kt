package com.mertcakh.llmplayground

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import com.mertcakh.llmplayground.ui.PlayGroundApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(245, 247, 252)
        window.navigationBarColor = android.graphics.Color.rgb(245, 247, 252)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF526DFA),
                    onPrimary = Color.White,
                    secondary = Color(0xFF16B8A6),
                    background = Color(0xFFF5F7FC),
                    surface = Color.White,
                    onSurface = Color(0xFF17213D)
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F7FC)) {
                    PlayGroundApp()
                }
            }
        }
    }
}
