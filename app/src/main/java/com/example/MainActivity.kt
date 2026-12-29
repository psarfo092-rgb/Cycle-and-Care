package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.core.CycleCareApplication
import com.example.ui.CycleCareApp
import com.example.ui.CycleCareViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CycleCareViewModel by viewModels {
        val app = application as CycleCareApplication
        CycleCareViewModel.Factory(app.container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CycleCareApp(viewModel = viewModel)
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackgrounded()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}
