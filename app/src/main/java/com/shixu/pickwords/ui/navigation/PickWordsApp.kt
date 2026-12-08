package com.shixu.pickwords.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.screens.books.BookDetailRoute
import com.shixu.pickwords.ui.screens.books.BooksRoute
import com.shixu.pickwords.ui.screens.calendar.CalendarRoute
import com.shixu.pickwords.ui.screens.favorites.FavoritesRoute
import com.shixu.pickwords.ui.screens.home.HomeRoute
import com.shixu.pickwords.ui.screens.session.SessionRoute
import com.shixu.pickwords.ui.screens.my.MyRoute
import com.shixu.pickwords.ui.screens.settings.AboutScreen
import com.shixu.pickwords.ui.screens.settings.AppearanceSettingsRoute
import com.shixu.pickwords.ui.screens.settings.DataSettingsRoute
import com.shixu.pickwords.ui.screens.settings.LearningSettingsRoute
import com.shixu.pickwords.ui.screens.settings.SettingsHomeRoute
import com.shixu.pickwords.ui.screens.stats.StatsRoute
import com.shixu.pickwords.ui.screens.update.UpdateScreen
import com.shixu.pickwords.ui.screens.update.UpdateViewModel
import com.shixu.pickwords.ui.screens.word.WordDetailRoute
import com.shixu.pickwords.ui.screens.wrong.WrongBookRoute

private data class BottomDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.HOME, "学习", Icons.Rounded.School, Icons.Outlined.School),
    BottomDestination(Routes.BOOKS, "词书", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    BottomDestination(Routes.STATS, "统计", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    BottomDestination(Routes.MY, "我的", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun PickWordsApp(container: AppContainer) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val updateViewModel: UpdateViewModel = appViewModel { UpdateViewModel(it) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.topLevel
    var sessionBottomActionPx by remember { mutableStateOf(0) }
    val sessionSnackbarInset = with(LocalDensity.current) {
        val action = if (sessionBottomActionPx > 0) sessionBottomActionPx else 96.dp.roundToPx()
        (action + 12.dp.roundToPx()).toDp()
    }

    LaunchedEffect(Unit) {
        val release = updateViewModel.checkOnLaunch() ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "发现新版本 " + release.versionName,
            actionLabel = "查看",
            withDismissAction = true
        )
        if (result == SnackbarResult.ActionPerformed) {
            navController.navigate(Routes.UPDATE) { launchSingleTop = true }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AppBottomNavigation(
                    currentRoute = currentRoute,
                    onNavigate = { destination ->
                        if (destination == currentRoute) {
                            // Rebuild the active tab so a reselect always returns
                            // to its root page instead of restoring old content.
                            navController.navigate(destination) {
                                popUpTo(destination) { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(destination) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = false
                                }
                                launchSingleTop = true
                                restoreState = false
                            }
                        }
                    }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = when {
                    showBottomBar -> Modifier
                    currentRoute == Routes.TODAY_SESSION ->
                        Modifier.padding(bottom = sessionSnackbarInset)
                    else -> Modifier.navigationBarsPadding()
                }
            )
        }
    ) { innerPadding ->
        CompositionLocalProvider(LocalAppSnackbar provides snackbarHostState) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    )
                },
                exitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                    )
                },
                popEnterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                }
            ) {
                composable(Routes.HOME) {
                    HomeRoute(
                        container = container,
                        onStartLearn = { navController.navigate(Routes.session(AnswerMode.LEARN)) },
                        onStartReview = { navController.navigate(Routes.session(AnswerMode.REVIEW)) },
                        onOpenWrongBook = { navController.navigate(Routes.WRONG_BOOK) },
                        onOpenCalendar = { navController.navigate(Routes.calendar()) },
                        onOpenBooks = { navController.navigate(Routes.BOOKS) },
                        onOpenBook = { navController.navigate(Routes.book(it)) }
                    )
                }
                composable(Routes.BOOKS) {
                    BooksRoute(
                        container = container,
                        onOpenBook = { navController.navigate(Routes.book(it)) },
                        onOpenFavorites = { navController.navigate(Routes.FAVORITES) }
                    )
                }
                composable(Routes.STATS) {
                    StatsRoute(
                        container = container,
                        onOpenWord = { navController.navigate(Routes.word(it)) },
                        onOpenCalendar = { date -> navController.navigate(Routes.calendar(date?.toString())) },
                        onOpenBook = { navController.navigate(Routes.book(it)) }
                    )
                }
                composable(Routes.MY) {
                    MyRoute(
                        container = container,
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                        onOpenUpdates = { navController.navigate(Routes.UPDATE) }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsHomeRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenLearning = { navController.navigate(Routes.SETTINGS_LEARNING) },
                        onOpenAppearance = { navController.navigate(Routes.SETTINGS_APPEARANCE) },
                        onOpenData = { navController.navigate(Routes.SETTINGS_DATA) }
                    )
                }
                composable(Routes.SETTINGS_LEARNING) {
                    LearningSettingsRoute(
                        container = container,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.SETTINGS_APPEARANCE) {
                    AppearanceSettingsRoute(
                        container = container,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.SETTINGS_DATA) {
                    DataSettingsRoute(
                        container = container,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.TODAY_SESSION,
                    arguments = listOf(navArgument("mode") { type = NavType.StringType })
                ) { entry ->
                    val rawMode = entry.arguments?.getString("mode") ?: AnswerMode.LEARN.name
                    val mode = runCatching { AnswerMode.valueOf(rawMode) }.getOrDefault(AnswerMode.LEARN)
                    SessionRoute(
                        container = container,
                        mode = mode,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = {
                            navController.popBackStack()
                            navController.navigate(Routes.SETTINGS_LEARNING) {
                                launchSingleTop = true
                            }
                        },
                        onOpenBooks = {
                            navController.popBackStack()
                            navController.navigate(Routes.BOOKS) {
                                launchSingleTop = true
                            }
                        },
                        onBottomActionHeightChange = { sessionBottomActionPx = it }
                    )
                }
                composable(
                    route = Routes.WORD_DETAIL,
                    arguments = listOf(navArgument("wordId") { type = NavType.LongType })
                ) { entry ->
                    val wordId = entry.arguments?.getLong("wordId") ?: return@composable
                    WordDetailRoute(
                        container = container,
                        wordId = wordId,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.BOOK_DETAIL,
                    arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                ) { entry ->
                    val bookId = entry.arguments?.getLong("bookId") ?: return@composable
                    BookDetailRoute(
                        container = container,
                        bookId = bookId,
                        onBack = { navController.popBackStack() },
                        onOpenWord = { navController.navigate(Routes.word(it)) }
                    )
                }
                composable(Routes.WRONG_BOOK) {
                    WrongBookRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenWord = { navController.navigate(Routes.word(it)) }
                    )
                }
                composable(
                    route = Routes.CALENDAR,
                    arguments = listOf(navArgument("date") {
                        type = NavType.StringType
                        defaultValue = ""
                        nullable = true
                    })
                ) { entry ->
                    CalendarRoute(
                        container = container,
                        initialDate = entry.arguments?.getString("date"),
                        onBack = { navController.popBackStack() },
                        onOpenWord = { navController.navigate(Routes.word(it)) }
                    )
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.FAVORITES) {
                    FavoritesRoute(
                        container = container,
                        onBack = { navController.popBackStack() },
                        onOpenWord = { navController.navigate(Routes.word(it)) }
                    )
                }
                composable(Routes.UPDATE) {
                    UpdateScreen(
                        viewModel = updateViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppBottomNavigation(currentRoute: String?, onNavigate: (String) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp
    ) {
        bottomDestinations.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = destination.label
                    )
                },
                label = { Text(destination.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}