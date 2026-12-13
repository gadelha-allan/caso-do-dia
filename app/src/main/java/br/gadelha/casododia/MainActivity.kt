package br.gadelha.casododia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.gadelha.casododia.ui.navigation.AppNavHost
import br.gadelha.casododia.ui.theme.CasoDoDiaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CasoDoDiaTheme {
                AppNavHost()
            }
        }
    }
}
