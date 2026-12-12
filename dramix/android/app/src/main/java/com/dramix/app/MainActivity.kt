package com.dramix.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.theme.DramixTheme
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.AuthState
import com.dramix.app.ui.navigation.DramixRoot
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var authRepository: AuthRepository

    /** Series id from a shared link, consumed by the nav host once the user is signed in. */
    private val pendingSeriesLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition {
            AppConfig.isConfigured && authRepository.authState.value is AuthState.Loading
        }
        // DRAMIX is always dark: force light system-bar icons on a transparent bar,
        // whatever the phone's own light/dark setting is.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleIntent(intent)
        setContent {
            DramixTheme {
                DramixRoot(pendingSeriesLink = pendingSeriesLink)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (!AppConfig.isConfigured) return
        authRepository.handleDeepLink(intent)
        // https://<host>/series/<id>  or  dramix://series/<id>
        val segments = data.pathSegments
        val id = when {
            data.scheme == "dramix" && data.host == "series" -> segments.firstOrNull()
            segments.size >= 2 && segments[0] == "series" -> segments[1]
            else -> null
        }
        if (id != null && UUID_RE.matches(id)) pendingSeriesLink.value = id
    }

    private companion object {
        val UUID_RE = Regex("^[0-9a-fA-F-]{36}$")
    }
}
