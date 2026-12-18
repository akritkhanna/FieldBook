package com.example.fieldbook

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.fieldbook.feature.visits.presentation.form.LogVisitScreen
import com.example.fieldbook.feature.visits.presentation.list.TodayVisitsScreen
import com.example.fieldbook.theme.FieldBookTheme
import kotlinx.serialization.Serializable

@Serializable
object TodayVisitsRoute

@Serializable
object LogVisitRoute

/** Root composable. Koin must already be started (see initKoin). */
@Composable
fun App() {
    FieldBookTheme {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = TodayVisitsRoute) {
            composable<TodayVisitsRoute> {
                TodayVisitsScreen(onLogVisit = { navController.navigate(LogVisitRoute) })
            }
            composable<LogVisitRoute> {
                LogVisitScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
