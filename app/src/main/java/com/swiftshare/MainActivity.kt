package com.swiftshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.swiftshare.core.ui.theme.SwiftShareTheme
import com.swiftshare.navigation.SwiftShareNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SwiftShareApp).container

        setContent {
            SwiftShareTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SwiftShareNavHost(container = container)
                }
            }
        }
    }
}
