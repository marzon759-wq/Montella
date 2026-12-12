package com.dramix.app.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.components.OfflineBanner
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.network.ConnectivityObserver
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.AuthState
import com.dramix.app.data.repository.NotificationRepository
import com.dramix.app.data.repository.ProfileRepository
import com.dramix.app.ui.auth.ForgotPasswordScreen
import com.dramix.app.ui.auth.LoginScreen
import com.dramix.app.ui.auth.RegisterScreen
import com.dramix.app.ui.auth.SetupRequiredScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    auth: AuthRepository,
    connectivity: ConnectivityObserver,
    profiles: ProfileRepository,
    private val notifications: NotificationRepository,
) : ViewModel() {
    val authState = auth.authState
    val isOnline = connectivity.isOnline
    val unread = notifications.unreadCount
    val isRestricted = profiles.me.map { it?.isRestricted == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun refreshBadges() {
        viewModelScope.launch { notifications.refreshUnreadCount() }
    }
}

@Composable
fun DramixRoot(pendingSeriesLink: MutableStateFlow<String?>, vm: RootViewModel = hiltViewModel()) {
    if (!AppConfig.isConfigured) {
        SetupRequiredScreen()
        return
    }
    val auth by vm.authState.collectAsStateWithLifecycle()
    val online by vm.isOnline.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(DramixColors.Black)) {
        AnimatedVisibility(!online, enter = slideInVertically() + fadeIn(), exit = slideOutVertically() + fadeOut()) {
            OfflineBanner()
        }
        Box(Modifier.weight(1f)) {
            when (auth) {
                AuthState.Loading -> Box(Modifier.fillMaxSize().background(DramixColors.Black))
                AuthState.SignedOut -> AuthNavHost()
                is AuthState.SignedIn -> MainScaffold(vm, pendingSeriesLink)
            }
        }
    }
}

@Composable
private fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = Routes.LOGIN, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onRegister = { nav.navigate(Routes.REGISTER) },
                onForgot = { nav.navigate(Routes.FORGOT) },
            )
        }
        composable(Routes.REGISTER) { RegisterScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.FORGOT) { ForgotPasswordScreen(onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun MainScaffold(vm: RootViewModel, pendingSeriesLink: MutableStateFlow<String?>) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val unread by vm.unread.collectAsStateWithLifecycle()
    val link by pendingSeriesLink.collectAsStateWithLifecycle()

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(route) { if (route in Routes.TOP_LEVEL) vm.refreshBadges() }
    LaunchedEffect(link) {
        link?.let {
            nav.navigate(Routes.series(it))
            pendingSeriesLink.value = null
        }
    }

    Scaffold(
        containerColor = DramixColors.Black,
        bottomBar = {
            AnimatedVisibility(
                visible = route in Routes.TOP_LEVEL,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                DramixBottomBar(currentRoute = route, unread = unread, onSelect = { nav.navigateTopLevel(it) })
            }
        },
    ) { padding ->
        Box(Modifier.padding(bottom = padding.calculateBottomPadding())) {
            MainNavGraph(nav)
        }
    }
}

fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

internal val slideIn = slideInHorizontally { it / 3 } + fadeIn()
internal val slideOut = slideOutHorizontally { -it / 6 } + fadeOut()
