package com.dramix.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dramix.app.R
import com.dramix.app.core.designsystem.theme.DramixColors

private data class Tab(val route: String, val label: Int, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.tab_discover, Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.FOLLOWING, R.string.tab_following, Icons.Outlined.People, Icons.Filled.People),
    Tab(Routes.STUDIO, R.string.tab_create, Icons.Filled.Add, Icons.Filled.Add),
    Tab(Routes.NOTIFICATIONS, R.string.tab_inbox, Icons.Outlined.Notifications, Icons.Filled.Notifications),
    Tab(Routes.ME, R.string.tab_profile, Icons.Outlined.Person, Icons.Filled.Person),
)

@Composable
fun DramixBottomBar(currentRoute: String?, unread: Long, onSelect: (String) -> Unit) {
    NavigationBar(containerColor = DramixColors.Black, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { if (!selected) onSelect(tab.route) },
                icon = {
                    when {
                        tab.route == Routes.STUDIO -> Box(
                            Modifier.size(width = 44.dp, height = 30.dp)
                                .background(DramixColors.Accent, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(tab.icon, stringResource(tab.label), tint = DramixColors.TextPrimary) }
                        tab.route == Routes.NOTIFICATIONS && unread > 0 -> BadgedBox(
                            badge = { Badge(containerColor = DramixColors.Accent) { Text(if (unread > 99) "99+" else unread.toString()) } },
                        ) { Icon(if (selected) tab.selectedIcon else tab.icon, stringResource(tab.label)) }
                        else -> Icon(if (selected) tab.selectedIcon else tab.icon, stringResource(tab.label))
                    }
                },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DramixColors.TextPrimary,
                    selectedTextColor = DramixColors.TextPrimary,
                    unselectedIconColor = DramixColors.TextTertiary,
                    unselectedTextColor = DramixColors.TextTertiary,
                    indicatorColor = DramixColors.Black,
                ),
            )
        }
    }
}
