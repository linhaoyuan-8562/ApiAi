package com.apiai.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ApiAI() }
    }
}

@Composable
private fun ApiAI() {
    val colors = if (isSystemInDarkTheme()) {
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
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            NavHost(rememberNavController(), startDestination = "onboarding") {
                composable("onboarding") {
                    Column(
                        Modifier.fillMaxSize().safeDrawingPadding()
                            .verticalScroll(rememberScrollState()).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Text(stringResource(R.string.brand), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.mock_notice), color = colors.primary)
                        Text(stringResource(R.string.no_provider))
                    }
                }
            }
        }
    }
}
