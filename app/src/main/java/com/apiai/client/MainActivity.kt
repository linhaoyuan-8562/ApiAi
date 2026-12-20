package com.apiai.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apiai.client.data.repository.Appearance
import com.apiai.client.presentation.ClientViewModel
import com.apiai.client.presentation.ClientApplication
import com.apiai.client.ui.ClientNavigation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ClientApplication).container
        setContent { ApiAI(viewModel { ClientViewModel(container.client) }) }
    }
}

@Composable
private fun ApiAI(vm: ClientViewModel) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val dark = when (theme) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    val colors = if (dark) {
        darkColorScheme(
            background = Color(0xFF151A21),
            onBackground = Color(0xFFE6EDF5),
            primary = Color(0xFF8AB8ED),
            primaryContainer = Color(0xFF243A54),
            onPrimaryContainer = Color(0xFFE6EDF5),
            surfaceVariant = Color(0xFF1A2029),
            surface = Color(0xFF1C222C),
            onSurface = Color(0xFFE6EDF5),
            onPrimary = Color(0xFF151A21),
        )
    } else {
        lightColorScheme(
            background = Color(0xFFF9FBFD),
            onBackground = Color(0xFF202D3C),
            primary = Color(0xFF326BAA),
            primaryContainer = Color(0xFFE7F1FF),
            onPrimaryContainer = Color(0xFF202D3C),
            surfaceVariant = Color(0xFFF0F4F9),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF202D3C),
            onPrimary = Color(0xFFFFFFFF),
        )
    }
    MaterialTheme(colorScheme = colors) {
        ClientNavigation(vm)
    }
}
