package io.github.haku64.dsbalance.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.haku64.dsbalance.R
import io.github.haku64.dsbalance.ui.home.HomeScreen
import io.github.haku64.dsbalance.ui.keys.AddKeyScreen
import io.github.haku64.dsbalance.ui.keys.KeysScreen
import io.github.haku64.dsbalance.ui.settings.DisclaimerScreen
import io.github.haku64.dsbalance.ui.settings.LicensesScreen
import io.github.haku64.dsbalance.ui.settings.PrivacyScreen
import io.github.haku64.dsbalance.ui.settings.SettingsScreen
import io.github.haku64.dsbalance.ui.update.UpdateDialog
import io.github.haku64.dsbalance.ui.update.UpdateViewModel
import kotlin.math.roundToInt

object Routes {
    const val TABS = "tabs"
    const val KEYS = "keys"
    const val ADD_KEY = "keys/add"
    const val PRIVACY = "about/privacy"
    const val DISCLAIMER = "about/disclaimer"
    const val LICENSES = "about/licenses"
}

private enum class MainTab(val label: String, @DrawableRes val iconRes: Int) {
    HOME("余额", R.drawable.ic_home),
    SETTINGS("设置", R.drawable.ic_settings),
}

// 复刻 LibChecker HomePagerController 的底部标签切换参数：
// 离场 90ms 加速淡出并向切换反方向位移 20dp，入场延迟 90ms 后 160ms 减速淡入并回正。
private const val TAB_SHIFT_DP = 20
private const val TAB_EXIT_DURATION_MS = 90
private const val TAB_ENTER_DURATION_MS = 160
private val TabExitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
private val TabEnterEasing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

// Material 3 Emphasized 曲线，用于子页面 Shared Axis X（无缩放）
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val AXIS_ENTER_DURATION_MS = 300
private const val AXIS_EXIT_DURATION_MS = 280
private const val AXIS_FADE_OUT_DURATION_MS = 200

@Composable
fun DSBalanceRoot() {
    val navController = rememberNavController()
    val updateViewModel: UpdateViewModel = appViewModel { UpdateViewModel(it.updateRepository) }
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        updateViewModel.onAppForeground()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.TABS,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { sharedAxisEnter() },
        exitTransition = { sharedAxisExit() },
        popEnterTransition = { sharedAxisPopEnter() },
        popExitTransition = { sharedAxisPopExit() },
        // 系统返回手势（预测性返回）走的是独立的 predictive 转场参数，
        // 不设置的话会退回 navigation-compose 默认的 scaleOut(0.7) + fadeIn，和左上角返回按钮表现不一致。
        predictivePopEnterTransition = { sharedAxisPopEnter() },
        predictivePopExitTransition = { sharedAxisPopExit() },
    ) {
        composable(Routes.TABS) {
            TabsScreen(
                updateViewModel = updateViewModel,
                onAddKey = { navController.navigate(Routes.ADD_KEY) },
                onManageKeys = { navController.navigate(Routes.KEYS) },
                onPrivacy = { navController.navigate(Routes.PRIVACY) },
                onDisclaimer = { navController.navigate(Routes.DISCLAIMER) },
                onLicenses = { navController.navigate(Routes.LICENSES) },
            )
        }
        composable(Routes.KEYS) {
            KeysScreen(
                onBack = { navController.popBackStack() },
                onAddKey = { navController.navigate(Routes.ADD_KEY) },
            )
        }
        composable(Routes.ADD_KEY) {
            AddKeyScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
        composable(Routes.PRIVACY) {
            PrivacyScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.DISCLAIMER) {
            DisclaimerScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.LICENSES) {
            LicensesScreen(onBack = { navController.popBackStack() })
        }
    }

    updateState.dialog?.let { dialog ->
        UpdateDialog(
            state = dialog,
            onDismiss = updateViewModel::dismissDialog,
            onDownload = { url -> runCatching { uriHandler.openUri(url) } },
            onRetry = updateViewModel::checkManually,
            onIgnoreVersion = updateViewModel::ignoreCurrentVersion,
        )
    }
}

@Composable
private fun TabsScreen(
    updateViewModel: UpdateViewModel,
    onAddKey: () -> Unit,
    onManageKeys: () -> Unit,
    onPrivacy: () -> Unit,
    onDisclaimer: () -> Unit,
    onLicenses: () -> Unit,
) {
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    val offsetPx = with(LocalDensity.current) { TAB_SHIFT_DP.dp.roundToPx() }

    // 在设置页按返回时先回到余额页，并复用同一套 tab 切换动画
    BackHandler(enabled = currentTab == MainTab.SETTINGS) {
        currentTab = MainTab.HOME
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(painterResource(tab.iconRes), contentDescription = tab.label)
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentTab,
            transitionSpec = { tabTransition(offsetPx) },
            label = "main-tab",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { tab ->
            when (tab) {
                MainTab.HOME -> HomeScreen(onAddKey = onAddKey, onManageKeys = onManageKeys)
                MainTab.SETTINGS -> SettingsScreen(
                    updateViewModel = updateViewModel,
                    onManageKeys = onManageKeys,
                    onPrivacy = onPrivacy,
                    onDisclaimer = onDisclaimer,
                    onLicenses = onLicenses,
                )
            }
        }
    }
}

/** 与 LibChecker 相同的先出后进：离场 90ms，入场在 90ms 后开始、持续 160ms。 */
private fun androidx.compose.animation.AnimatedContentTransitionScope<MainTab>.tabTransition(
    offsetPx: Int,
): ContentTransform {
    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
    val exitAlpha = tween<Float>(durationMillis = TAB_EXIT_DURATION_MS, easing = TabExitEasing)
    val exitOffset = tween<IntOffset>(durationMillis = TAB_EXIT_DURATION_MS, easing = TabExitEasing)
    val enterAlpha = tween<Float>(
        durationMillis = TAB_ENTER_DURATION_MS,
        delayMillis = TAB_EXIT_DURATION_MS,
        easing = TabEnterEasing,
    )
    val enterOffset = tween<IntOffset>(
        durationMillis = TAB_ENTER_DURATION_MS,
        delayMillis = TAB_EXIT_DURATION_MS,
        easing = TabEnterEasing,
    )
    return (
        fadeIn(animationSpec = enterAlpha) +
            slideInHorizontally(animationSpec = enterOffset, initialOffsetX = { direction * offsetPx })
        ).togetherWith(
        fadeOut(animationSpec = exitAlpha) +
            slideOutHorizontally(animationSpec = exitOffset, targetOffsetX = { -direction * offsetPx }),
    ).using(SizeTransform(clip = false))
}

private fun sharedAxisEnter(): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(durationMillis = AXIS_ENTER_DURATION_MS, easing = EmphasizedDecelerate),
        initialOffsetX = { (it * 0.25f).roundToInt() },
    ) + fadeIn(
        animationSpec = tween(durationMillis = AXIS_ENTER_DURATION_MS, easing = EmphasizedDecelerate),
    )

private fun sharedAxisExit(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(durationMillis = AXIS_EXIT_DURATION_MS, easing = EmphasizedAccelerate),
        targetOffsetX = { -(it * 0.12f).roundToInt() },
    ) + fadeOut(
        animationSpec = tween(durationMillis = AXIS_FADE_OUT_DURATION_MS, easing = EmphasizedAccelerate),
    )

private fun sharedAxisPopEnter(): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(durationMillis = AXIS_ENTER_DURATION_MS, easing = EmphasizedDecelerate),
        initialOffsetX = { -(it * 0.12f).roundToInt() },
    ) + fadeIn(
        animationSpec = tween(durationMillis = AXIS_ENTER_DURATION_MS, easing = EmphasizedDecelerate),
    )

private fun sharedAxisPopExit(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(durationMillis = AXIS_EXIT_DURATION_MS, easing = EmphasizedAccelerate),
        targetOffsetX = { (it * 0.25f).roundToInt() },
    ) + fadeOut(
        animationSpec = tween(durationMillis = AXIS_FADE_OUT_DURATION_MS, easing = EmphasizedAccelerate),
    )
