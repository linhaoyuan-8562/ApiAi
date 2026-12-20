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
        setContent { ApiAI() }
    }
}

@Composable
private fun ApiAI(vm: ClientViewModel = viewModel()) {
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
        )
    } else {
        lightColorScheme(
            background = Color(0xFFF9FBFD),
            onBackground = Color(0xFF202D3C),
            primary = Color(0xFF326BAA),
        )
    }
    MaterialTheme(colorScheme = colors) {
        ClientNavigation(vm)
    }
}
