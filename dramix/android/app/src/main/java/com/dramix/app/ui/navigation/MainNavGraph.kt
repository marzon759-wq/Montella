package com.dramix.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.dramix.app.ui.admin.AdminScreen
import com.dramix.app.ui.home.GridScreen
import com.dramix.app.ui.home.HomeScreen
import com.dramix.app.ui.player.PlayerScreen
import com.dramix.app.ui.profile.EditProfileScreen
import com.dramix.app.ui.profile.FollowListScreen
import com.dramix.app.ui.profile.ProfileScreen
import com.dramix.app.ui.series.SeriesDetailScreen
import com.dramix.app.ui.settings.ChangePasswordScreen
import com.dramix.app.ui.settings.LanguageScreen
import com.dramix.app.ui.settings.PrivacySecurityScreen
import com.dramix.app.ui.settings.SettingsScreen
import com.dramix.app.ui.social.FollowingScreen
import com.dramix.app.ui.social.HistoryScreen
import com.dramix.app.ui.social.NotificationsScreen
import com.dramix.app.ui.social.SavedScreen
import com.dramix.app.ui.social.SearchScreen
import com.dramix.app.ui.studio.SeriesEditorScreen
import com.dramix.app.ui.studio.SeriesManageScreen
import com.dramix.app.ui.studio.StudioScreen

@Composable
fun MainNavGraph(nav: NavHostController) {
    val back: () -> Unit = { nav.popBackStack() }
    val openSeries: (String) -> Unit = { nav.navigate(Routes.series(it)) }
    val openUser: (String) -> Unit = { nav.navigate(Routes.user(it)) }
    val play: (String, String?) -> Unit = { s, e -> nav.navigate(Routes.player(s, e)) }

    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { if (targetState.destination.route in Routes.TOP_LEVEL) fadeIn() else slideIn },
        exitTransition = { if (targetState.destination.route in Routes.TOP_LEVEL) fadeOut() else slideOut },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        // ---- tabs
        composable(Routes.HOME) {
            HomeScreen(
                onSeries = openSeries,
                onPlay = play,
                onSearch = { nav.navigate(Routes.SEARCH) },
                onCategory = { nav.navigate(Routes.category(it.apiValue)) },
                onFeed = { nav.navigate(Routes.feed(it.name)) },
            )
        }
        composable(Routes.FOLLOWING) {
            FollowingScreen(onSeries = openSeries, onUser = openUser, onDiscover = { nav.navigateTopLevel(Routes.HOME) })
        }
        composable(Routes.STUDIO) {
            StudioScreen(onNew = { nav.navigate(Routes.SERIES_NEW) }, onManage = { nav.navigate(Routes.seriesManage(it)) })
        }
        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(onSeries = openSeries, onUser = openUser, onStudioSeries = { id -> nav.navigate(Routes.seriesManage(id)) })
        }
        composable(Routes.ME) {
            ProfileScreen(
                onBack = null,
                onSeries = openSeries,
                onEdit = { nav.navigate(Routes.EDIT_PROFILE) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onSaved = { nav.navigate(Routes.SAVED) },
                onHistory = { nav.navigate(Routes.HISTORY) },
                onFollows = { id, type -> nav.navigate(Routes.follows(id, type)) },
            )
        }

        // ---- discovery
        composable(Routes.SEARCH) { SearchScreen(onBack = back, onSeries = openSeries, onUser = openUser) }
        composable(Routes.CATEGORY, listOf(navArgument("category") { type = NavType.StringType })) {
            GridScreen(onBack = back, onSeries = openSeries)
        }
        composable(Routes.FEED, listOf(navArgument("feed") { type = NavType.StringType })) {
            GridScreen(onBack = back, onSeries = openSeries)
        }
        composable(Routes.SERIES, listOf(navArgument("seriesId") { type = NavType.StringType })) {
            SeriesDetailScreen(
                onBack = back, onPlay = play, onCreator = openUser,
                onManage = { nav.navigate(Routes.seriesManage(it)) },
            )
        }
        composable(
            Routes.PLAYER,
            listOf(
                navArgument("seriesId") { type = NavType.StringType },
                navArgument("episodeId") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
            enterTransition = { slideInVertically { it } + fadeIn() },
            popExitTransition = { slideOutVertically { it } + fadeOut() },
        ) {
            PlayerScreen(onBack = back, onSeriesInfo = openSeries, onUser = openUser)
        }

        // ---- people
        composable(Routes.USER, listOf(navArgument("userId") { type = NavType.StringType })) {
            ProfileScreen(
                onBack = back, onSeries = openSeries,
                onEdit = { nav.navigate(Routes.EDIT_PROFILE) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onSaved = { nav.navigate(Routes.SAVED) },
                onHistory = { nav.navigate(Routes.HISTORY) },
                onFollows = { id, type -> nav.navigate(Routes.follows(id, type)) },
            )
        }
        composable(Routes.FOLLOWS, listOf(navArgument("userId") { type = NavType.StringType }, navArgument("type") { type = NavType.StringType })) {
            FollowListScreen(onBack = back, onUser = openUser)
        }
        composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = back) }
        composable(Routes.SAVED) { SavedScreen(onBack = back, onSeries = openSeries) }
        composable(Routes.HISTORY) { HistoryScreen(onBack = back, onPlay = play) }

        // ---- studio
        composable(Routes.SERIES_NEW) {
            SeriesEditorScreen(onBack = back, onSaved = { id ->
                nav.navigate(Routes.seriesManage(id)) { popUpTo(Routes.SERIES_NEW) { inclusive = true } }
            })
        }
        composable(Routes.SERIES_EDIT, listOf(navArgument("seriesId") { type = NavType.StringType })) {
            SeriesEditorScreen(onBack = back, onSaved = { back() })
        }
        composable(Routes.SERIES_MANAGE, listOf(navArgument("seriesId") { type = NavType.StringType })) {
            SeriesManageScreen(
                onBack = back,
                onEdit = { nav.navigate(Routes.seriesEdit(it)) },
                onPreview = { play(it, null) },
            )
        }

        // ---- settings & admin
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = back,
                onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) },
                onLanguage = { nav.navigate(Routes.LANGUAGE) },
                onPrivacy = { nav.navigate(Routes.PRIVACY) },
                onSaved = { nav.navigate(Routes.SAVED) },
                onHistory = { nav.navigate(Routes.HISTORY) },
                onAdmin = { nav.navigate(Routes.ADMIN) },
            )
        }
        composable(Routes.LANGUAGE) { LanguageScreen(onBack = back) }
        composable(Routes.PRIVACY) { PrivacySecurityScreen(onBack = back, onChangePassword = { nav.navigate(Routes.CHANGE_PASSWORD) }) }
        composable(Routes.CHANGE_PASSWORD) { ChangePasswordScreen(onBack = back) }
        composable(Routes.ADMIN) { AdminScreen(onBack = back, onSeries = openSeries) }
    }
}
