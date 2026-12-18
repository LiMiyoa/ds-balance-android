package com.lmy.dsbalance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lmy.dsbalance.ui.DSBalanceApp
import com.lmy.dsbalance.ui.theme.DSBalanceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DSBalanceTheme {
                DSBalanceApp()
            }
        }
    }
}
