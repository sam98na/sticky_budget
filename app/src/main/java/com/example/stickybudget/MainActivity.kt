package com.example.stickybudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.stickybudget.ui.StickyBudgetApp
import com.example.stickybudget.ui.theme.StickyBudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StickyBudgetTheme {
                StickyBudgetApp()
            }
        }
    }
}