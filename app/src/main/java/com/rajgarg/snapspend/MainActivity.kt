package com.rajgarg.snapspend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rajgarg.snapspend.ui.navigation.AppNavigation
import com.rajgarg.snapspend.ui.theme.SnapSpendTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SnapSpendTheme {
                AppNavigation()
            }
        }
    }
}