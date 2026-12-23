package my.abchanzi.studio

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.abchanzi.studio.ui.AppViewModel
import my.abchanzi.studio.ui.StudioRoute
import my.abchanzi.studio.ui.debug.DebugStrokePreviewScreen
import my.abchanzi.studio.ui.firstlaunch.FirstLaunchLanguageScreen
import my.abchanzi.studio.ui.home.HomeScreen
import my.abchanzi.studio.ui.licenses.LicensesScreen
import my.abchanzi.studio.ui.map.MapScreen
import my.abchanzi.studio.ui.parent.ParentGateDialog
import my.abchanzi.studio.ui.reward.RewardScreen
import my.abchanzi.studio.ui.settings.SettingsScreen
import my.abchanzi.studio.ui.theme.AbcHanziTheme
import my.abchanzi.studio.ui.tracing.TracingScreen
import my.abchanzi.studio.util.LocaleHelper

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.languageChangedEvent) {
                val newLang = uiState.languageChangedEvent
                if (newLang != null) {
                    viewModel.consumeLanguageChangedEvent()
                    recreate()
                }
            }

            BackHandler(
                enabled = uiState.route !is StudioRoute.Home &&
                    uiState.route !is StudioRoute.FirstLaunchLanguage
            ) {
                viewModel.navigateBack()
            }

            AbcHanziTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    when (val route = uiState.route) {
                        StudioRoute.FirstLaunchLanguage -> FirstLaunchLanguageScreen(
                            onSelectLanguage = viewModel::selectFirstLaunchLanguage
                        )

                        StudioRoute.Home -> HomeScreen(
                            totalStars = uiState.progress.totalStars,
                            onSelectCategory = viewModel::openCategory,
                            onOpenParentGate = viewModel::showParentGate
                        )

                        is StudioRoute.Map -> MapScreen(
                            category = route.category,
                            items = viewModel.itemsFor(route.category),
                            starsByItemId = uiState.progress.starsByItemId,
                            onBack = viewModel::navigateHome,
                            onSelectItem = viewModel::openTracing
                        )

                        is StudioRoute.Tracing -> TracingScreen(
                            item = route.item,
                            difficulty = uiState.progress.settings.difficulty,
                            languageCode = uiState.progress.settings.languageCode,
                            isListenAvailable = viewModel.audioPlayer.canListen(
                                route.item,
                                uiState.progress.settings.languageCode
                            ) && uiState.progress.settings.soundEnabled,
                            onBack = viewModel::navigateBack,
                            onListen = {
                                viewModel.audioPlayer.playItemPronunciation(
                                    route.item,
                                    uiState.progress.settings.languageCode
                                )
                            },
                            onStrokeCompletedSound = viewModel.audioPlayer::playStrokeChime,
                            onItemCompleted = { stars ->
                                viewModel.onItemCompleted(route.item, stars)
                            }
                        )

                        is StudioRoute.Reward -> RewardScreen(
                            item = route.item,
                            starsEarned = route.starsEarned,
                            languageCode = uiState.progress.settings.languageCode,
                            hasNextItem = viewModel.hasNextAfter(route.item),
                            canPlayWord = viewModel.audioPlayer.canPlayExampleWord(
                                route.item,
                                uiState.progress.settings.languageCode
                            ) && uiState.progress.settings.soundEnabled,
                            onPlayWord = {
                                viewModel.audioPlayer.playExampleWord(
                                    route.item,
                                    uiState.progress.settings.languageCode
                                )
                            },
                            onRetry = { viewModel.openTracing(route.item) },
                            onNext = { viewModel.openNextOrMap(route.item) },
                            onMap = { viewModel.openCategory(route.item.category) }
                        )

                        StudioRoute.Settings -> SettingsScreen(
                            settings = uiState.progress.settings,
                            onBack = viewModel::navigateHome,
                            onChangeLanguage = viewModel::changeLanguage,
                            onToggleSound = viewModel::setSoundEnabled,
                            onChangeDifficulty = viewModel::setDifficulty,
                            onResetProgress = viewModel::resetProgress,
                            onOpenLicenses = viewModel::openLicenses,
                            onOpenDebugPreview = viewModel::openDebugPreview
                        )

                        StudioRoute.Licenses -> LicensesScreen(
                            licenseText = viewModel.arphicLicenseText,
                            onBack = viewModel::navigateBack
                        )

                        StudioRoute.DebugPreview -> DebugStrokePreviewScreen(
                            items = viewModel.allItems,
                            onBack = viewModel::navigateBack
                        )
                    }

                    if (uiState.showParentGate) {
                        ParentGateDialog(
                            onDismiss = viewModel::dismissParentGate,
                            onUnlocked = viewModel::openSettingsAfterGate
                        )
                    }
                }
            }
        }
    }
}
