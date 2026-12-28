package com.vocabloop.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vocabloop.app.di.AppContainer
import com.vocabloop.app.ui.home.HomeScreen
import com.vocabloop.app.ui.home.HomeViewModel
import com.vocabloop.app.ui.importer.ImportScreen
import com.vocabloop.app.ui.importer.ImportViewModel
import com.vocabloop.app.ui.learn.LearnScreen
import com.vocabloop.app.ui.learn.LearnViewModel
import com.vocabloop.app.ui.library.LibraryScreen
import com.vocabloop.app.ui.library.LibraryViewModel
import com.vocabloop.app.ui.quiz.QuizScreen
import com.vocabloop.app.ui.quiz.QuizViewModel
import com.vocabloop.app.ui.review.ReviewScreen
import com.vocabloop.app.ui.review.ReviewViewModel
import com.vocabloop.app.ui.settings.SettingsScreen
import com.vocabloop.app.ui.settings.SettingsViewModel
import com.vocabloop.app.ui.stats.StatsScreen
import com.vocabloop.app.ui.stats.StatsViewModel

private data class BottomNavDestination(
    val route: String,
    val labelFa: String,
    val icon: ImageVector
)

private val bottomDestinations = listOf(
    BottomNavDestination(Routes.HOME, "خانه", Icons.Rounded.Home),
    BottomNavDestination(Routes.LIBRARY, "کتابخانه", Icons.Rounded.Book),
    BottomNavDestination(Routes.STATS, "آمار", Icons.Rounded.BarChart)
)

@Composable
fun VocabLoopNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.labelFa) },
                            label = { Text(dest.labelFa) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(container.statsRepository)
                )
                HomeScreen(
                    viewModel = vm,
                    onStartLearning = { navController.navigate(Routes.LEARN) },
                    onStartReview = { navController.navigate(Routes.REVIEW) },
                    onOpenQuiz = { navController.navigate(Routes.QUIZ) },
                    onOpenImport = { navController.navigate(Routes.IMPORT) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.LEARN) {
                val vm: LearnViewModel = viewModel(
                    factory = LearnViewModel.Factory(
                        container.vocabularyRepository,
                        container.settingsDataStore,
                        container.pronunciationManager
                    )
                )
                LearnScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenImport = { navController.navigate(Routes.IMPORT) },
                    onGoToQuiz = {
                        navController.popBackStack()
                        navController.navigate(Routes.QUIZ)
                    }
                )
            }

            composable(Routes.REVIEW) {
                val vm: ReviewViewModel = viewModel(
                    factory = ReviewViewModel.Factory(
                        container.reviewRepository,
                        container.settingsDataStore,
                        container.pronunciationManager
                    )
                )
                ReviewScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onGoToLearn = {
                        navController.popBackStack()
                        navController.navigate(Routes.LEARN)
                    }
                )
            }

            composable(Routes.QUIZ) {
                val vm: QuizViewModel = viewModel(
                    factory = QuizViewModel.Factory(
                        container.vocabularyRepository,
                        container.reviewRepository,
                        container.settingsDataStore,
                        container.pronunciationManager,
                        container.quizEngine
                    )
                )
                QuizScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenImport = { navController.navigate(Routes.IMPORT) }
                )
            }

            composable(Routes.LIBRARY) {
                val vm: LibraryViewModel = viewModel(
                    factory = LibraryViewModel.Factory(
                        container.vocabularyRepository,
                        container.reviewRepository,
                        container.pronunciationManager
                    )
                )
                LibraryScreen(
                    viewModel = vm,
                    onOpenImport = { navController.navigate(Routes.IMPORT) }
                )
            }

            composable(Routes.IMPORT) {
                val vm: ImportViewModel = viewModel(
                    factory = ImportViewModel.Factory(container.vocabularyRepository)
                )
                ImportScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onGoToLearn = {
                        navController.popBackStack()
                        navController.navigate(Routes.LEARN)
                    }
                )
            }

            composable(Routes.STATS) {
                val vm: StatsViewModel = viewModel(
                    factory = StatsViewModel.Factory(container.statsRepository)
                )
                StatsScreen(viewModel = vm)
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        container.settingsRepository,
                        container.reviewRepository
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
