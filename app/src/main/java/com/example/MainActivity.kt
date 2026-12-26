package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.FindeezerScreen
import com.example.ui.FindeezerViewModel
import com.example.ui.theme.FindeezerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FindeezerViewModel by viewModels { FindeezerViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FindeezerTheme {
                FindeezerScreen(viewModel = viewModel)
            }
        }
    }
}
