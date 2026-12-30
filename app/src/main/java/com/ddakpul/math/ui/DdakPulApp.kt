package com.ddakpul.math.ui

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ddakpul.math.R
import com.ddakpul.math.presentation.home.HomeScreen
import com.ddakpul.math.presentation.print.PrintScreen
import com.ddakpul.math.presentation.privacy.PrivacyScreen
import com.ddakpul.math.presentation.report.ReportScreen
import com.ddakpul.math.presentation.review.ReviewScreen
import com.ddakpul.math.presentation.settings.SettingsScreen
import com.ddakpul.math.presentation.solve.SolveScreen
import com.ddakpul.math.presentation.solve.SolveViewModel
import com.ddakpul.math.presentation.videoplayer.VideoPlayerScreen

private enum class DdakPulDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home),
    SOLVE("solve", R.string.nav_solve, Icons.AutoMirrored.Filled.MenuBook),
    REPORT("report", R.string.nav_report, Icons.Filled.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings),
}

/** 탭이 아닌 보조 화면 라우트. */
private const val PRINT_ROUTE = "print"
private const val PRIVACY_ROUTE = "privacy"
private const val VIDEO_PLAYER_ROUTE = "videoplayer"
private const val REVIEW_ROUTE = "review"
private const val REVIEW_SOLVE_ROUTE = "review_solve"
private const val ARG_METHOD = "method"
private const val ARG_TITLE = "title"

@Composable
fun DdakPulApp(
    windowSizeClass: WindowSizeClass,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // 태블릿(가로 폭이 Compact보다 크면) 사이드 레일, 폰이면 하단 바.
    val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    if (useRail) {
        // 태블릿 레일 분기는 Scaffold가 없어 인셋이 적용되지 않으므로, 시스템 바를 직접 피한다(폰은 Scaffold가 처리).
        Row(modifier = modifier.fillMaxSize().systemBarsPadding()) {
            DdakPulNavigationRail(navController)
            AppNavHost(navController = navController, modifier = Modifier.fillMaxSize())
        }
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            bottomBar = { DdakPulBottomBar(navController) },
        ) { innerPadding ->
            AppNavHost(navController = navController, modifier = Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = DdakPulDestination.HOME.route,
        modifier = modifier,
    ) {
        composable(DdakPulDestination.HOME.route) {
            HomeScreen(
                onStartLearning = { navController.switchTab(DdakPulDestination.SOLVE.route) },
                onOpenReviewNote = { navController.navigate(REVIEW_ROUTE) { launchSingleTop = true } },
            )
        }
        composable(DdakPulDestination.SOLVE.route) {
            SolveScreen(
                onGoHome = { navController.switchTab(DdakPulDestination.HOME.route) },
                onWatchVideo = { video -> navController.navigateToVideo(video.methodCode, video.title) },
            )
        }
        composable(DdakPulDestination.REPORT.route) {
            ReportScreen(
                onPrintClick = { navController.navigate(PRINT_ROUTE) { launchSingleTop = true } },
                onStartSolving = { navController.switchTab(DdakPulDestination.SOLVE.route) },
                onOpenReviewNote = { navController.navigate(REVIEW_ROUTE) { launchSingleTop = true } },
            )
        }
        composable(DdakPulDestination.SETTINGS.route) {
            SettingsScreen(
                onOpenPrivacy = { navController.navigate(PRIVACY_ROUTE) { launchSingleTop = true } },
            )
        }
        composable(PRINT_ROUTE) { PrintScreen(onBack = { navController.popBackStack() }) }
        composable(PRIVACY_ROUTE) { PrivacyScreen(onBack = { navController.popBackStack() }) }
        composable(REVIEW_ROUTE) {
            ReviewScreen(
                onBack = { navController.popBackStack() },
                onOpenProblem = { problemId -> navController.navigateToReviewSolve(problemId) },
            )
        }
        composable(
            route = "$REVIEW_SOLVE_ROUTE?${SolveViewModel.ARG_REVIEW_PROBLEM_ID}={${SolveViewModel.ARG_REVIEW_PROBLEM_ID}}",
            arguments = listOf(navArgument(SolveViewModel.ARG_REVIEW_PROBLEM_ID) { type = NavType.StringType }),
        ) {
            SolveScreen(
                onGoHome = { navController.popBackStack() },
                onWatchVideo = { video -> navController.navigateToVideo(video.methodCode, video.title) },
                onExitReview = { navController.popBackStack() },
            )
        }
        composable(
            route = "$VIDEO_PLAYER_ROUTE?$ARG_METHOD={$ARG_METHOD}&$ARG_TITLE={$ARG_TITLE}",
            arguments =
                listOf(
                    navArgument(ARG_METHOD) { type = NavType.StringType },
                    navArgument(ARG_TITLE) { type = NavType.StringType },
                ),
        ) { entry ->
            VideoPlayerScreen(
                methodCode = Uri.decode(entry.arguments?.getString(ARG_METHOD).orEmpty()),
                title = Uri.decode(entry.arguments?.getString(ARG_TITLE).orEmpty()),
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun DdakPulBottomBar(navController: NavHostController) {
    val currentRoute = navController.currentRoute()
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // 풀이 화면의 보기가 더 보이도록 낮춘다. 글자를 크게 쓰면 기본 높이로 둔다.
        val height = if (LocalDensity.current.fontScale <= 1.2f) COMPACT_BAR_HEIGHT else DEFAULT_BAR_HEIGHT
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.height(height + inset),
        ) {
            DdakPulDestination.entries.forEach { destination ->
                NavigationBarItem(
                    selected = currentRoute == destination.route,
                    onClick = { navController.switchTab(destination.route) },
                    icon = { Icon(destination.icon, contentDescription = stringResource(destination.labelRes)) },
                    label = { MenuLabel(stringResource(destination.labelRes)) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent, selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

/** 메뉴 이름 — 네 칸이 폭을 나눠 쓰므로 글자는 1.3배까지만 키운다. 그보다 크면 이름이 두 줄로 갈라져 그림을 밀어낸다. */
@Composable
private fun MenuLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_MENU_FONT_SCALE))) {
        Text(text = text, maxLines = 1)
    }
}

@Composable
private fun DdakPulNavigationRail(navController: NavHostController) {
    val currentRoute = navController.currentRoute()
    NavigationRail(containerColor = MaterialTheme.colorScheme.background) {
        DdakPulDestination.entries.forEach { destination ->
            NavigationRailItem(
                selected = currentRoute == destination.route,
                onClick = { navController.switchTab(destination.route) },
                icon = { Icon(destination.icon, contentDescription = stringResource(destination.labelRes)) },
                label = { MenuLabel(stringResource(destination.labelRes)) },
                colors = NavigationRailItemDefaults.colors(indicatorColor = Color.Transparent, selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun NavHostController.currentRoute(): String? = currentBackStackEntryAsState().value?.destination?.route

/** 오답 노트에서 특정 문제를 복습 모드로 연다 — id를 인코딩해 SolveScreen에 넘긴다. */
private fun NavHostController.navigateToReviewSolve(problemId: String) {
    // 연타하면 같은 화면이 두 장 쌓여, 풀고 돌아와도 같은 문제를 한 번 더 만나게 된다.
    navigate("$REVIEW_SOLVE_ROUTE?${SolveViewModel.ARG_REVIEW_PROBLEM_ID}=${Uri.encode(problemId)}") {
        launchSingleTop = true
    }
}

/** 해설 영상 화면으로 이동 — 방법코드로 찾고, 파일 확보(캐시/다운로드)는 화면이 한다. */
private fun NavHostController.navigateToVideo(
    methodCode: String,
    title: String,
) {
    navigate("$VIDEO_PLAYER_ROUTE?$ARG_METHOD=${Uri.encode(methodCode)}&$ARG_TITLE=${Uri.encode(title)}") {
        launchSingleTop = true
    }
}

/** 탭 전환 — 시작 목적지까지 팝업하며 상태를 저장/복원해 탭 간 이동을 자연스럽게 한다. */
private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private const val MAX_MENU_FONT_SCALE = 1.3f
private val COMPACT_BAR_HEIGHT = 64.dp
private val DEFAULT_BAR_HEIGHT = 80.dp
