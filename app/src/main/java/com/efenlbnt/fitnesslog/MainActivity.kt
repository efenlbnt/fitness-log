package com.efenlbnt.fitnesslog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.efenlbnt.fitnesslog.ui.FitnessLogApp
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitnessLogTheme {
                FitnessLogApp()
            }
        }
    }
}
