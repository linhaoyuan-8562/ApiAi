package com.apiai.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apiai.client.app.ClientApplication
import com.apiai.client.presentation.ClientViewModel
import com.apiai.client.ui.ClientNavigation
import com.apiai.client.ui.design.ApiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ClientApplication).container
        setContent {
            val vm = viewModel { ClientViewModel(container.client) }
            ApiTheme(vm.theme) { ClientNavigation(vm) }
        }
    }
}
