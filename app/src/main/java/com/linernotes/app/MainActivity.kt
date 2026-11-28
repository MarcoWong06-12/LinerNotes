package com.linernotes.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.core.i18n.resolveAppStrings
import com.linernotes.app.core.preference.AiPreferences
import com.linernotes.app.presentation.booklet.LyricBookletScreen
import com.linernotes.app.presentation.shelf.CdShelfScreen
import com.linernotes.app.presentation.theme.LinerNotesTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var aiPreferences: AiPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val initialThemeMode = AiPreferences.ThemeMode.fromCode(aiPreferences.themeMode)
        val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (initialThemeMode) {
            AiPreferences.ThemeMode.SYSTEM -> isSystemDark
            AiPreferences.ThemeMode.LIGHT -> false
            AiPreferences.ThemeMode.DARK -> true
        }
        val barStyle = if (initialDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        setContent {
            val appLanguageCode by aiPreferences.appLanguageFlow.collectAsStateWithLifecycle()
            val themeModeCode by aiPreferences.themeModeFlow.collectAsStateWithLifecycle()
            val isAmoledMode by aiPreferences.isAmoledModeFlow.collectAsStateWithLifecycle()
            val themeMode = remember(themeModeCode) {
                AiPreferences.ThemeMode.fromCode(themeModeCode)
            }
            val strings = remember(appLanguageCode) {
                resolveAppStrings(appLanguageCode)
            }

            CompositionLocalProvider(LocalStrings provides strings) {
                LinerNotesTheme(themeMode = themeMode, isAmoledMode = isAmoledMode) {
                    var selectedAlbumId by rememberSaveable { mutableStateOf<String?>(null) }

                    // Top-level back handler: when in an album, pressing/swiping back returns to CD Shelf
                    BackHandler(enabled = selectedAlbumId != null) {
                        selectedAlbumId = null
                    }

                    AnimatedContent(
                        targetState = selectedAlbumId,
                        transitionSpec = {
                            val slideSpec = spring<IntOffset>(
                                dampingRatio = 0.92f,
                                stiffness = 360f
                            )
                            val scaleSpec = spring<Float>(
                                dampingRatio = 0.92f,
                                stiffness = 360f
                            )
                            if (targetState != null) {
                                // Push forward into Lyric Booklet: Apple physics slide + background depth recede
                                (slideInHorizontally(
                                    initialOffsetX = { fullWidth -> fullWidth },
                                    animationSpec = slideSpec
                                ) + fadeIn(animationSpec = tween(220))).togetherWith(
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> -fullWidth / 4 },
                                        animationSpec = slideSpec
                                    ) + scaleOut(
                                        targetScale = 0.94f,
                                        animationSpec = scaleSpec
                                    ) + fadeOut(animationSpec = tween(180))
                                )
                            } else {
                                // Pop backward into CD Shelf: slide out right + subtle depth restore
                                (slideInHorizontally(
                                    initialOffsetX = { fullWidth -> -fullWidth / 4 },
                                    animationSpec = slideSpec
                                ) + scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = scaleSpec
                                ) + fadeIn(animationSpec = tween(220))).togetherWith(
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> fullWidth },
                                        animationSpec = slideSpec
                                    ) + fadeOut(animationSpec = tween(180))
                                )
                            }
                        },
                        label = "screenNavigationAnimation"
                    ) { currentAlbumId ->
                        if (currentAlbumId != null) {
                            LyricBookletScreen(
                                albumId = currentAlbumId,
                                onNavigateBack = { selectedAlbumId = null }
                            )
                        } else {
                            CdShelfScreen(
                                onNavigateToBooklet = { albumId ->
                                    selectedAlbumId = albumId
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
