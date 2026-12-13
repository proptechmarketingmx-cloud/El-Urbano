package com.elurbano.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.elurbano.app.ui.screens.HomeScreen
import com.elurbano.app.ui.theme.ElUrbanoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ElUrbanoTheme {
                HomeScreen()
            }
        }
    }
}
