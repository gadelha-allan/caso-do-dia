package br.gadelha.casododia.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.gadelha.casododia.ui.home.HomeScreen

object Rotas {
    const val HOME = "home"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Rotas.HOME) {
        composable(Rotas.HOME) { HomeScreen() }
    }
}
