package my.abchanzi.studio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.abchanzi.studio.audio.AndroidAudioPlayer
import my.abchanzi.studio.audio.AudioPlayer
import my.abchanzi.studio.audio.TtsAvailability
import my.abchanzi.studio.data.model.AppProgress
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.data.repository.CharacterRepository
import my.abchanzi.studio.data.repository.ProgressRepository
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.util.LocaleHelper

sealed interface StudioRoute {
    data object FirstLaunchLanguage : StudioRoute
    data object Home : StudioRoute
    data class Map(val category: ScriptCategory) : StudioRoute
    data class Tracing(val item: TracingItem) : StudioRoute
    data class Reward(val item: TracingItem, val starsEarned: Int) : StudioRoute
    data object Settings : StudioRoute
    data object Licenses : StudioRoute
    data object DebugPreview : StudioRoute
}

data class StudioUiState(
    val route: StudioRoute = StudioRoute.Home,
    val progress: AppProgress = AppProgress(),
    val loaded: Boolean = false,
    val showParentGate: Boolean = false,
    val languageChangedEvent: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    val characterRepository = CharacterRepository.fromContext(application)
    private val progressRepository = ProgressRepository(application)
    val audioPlayer: AudioPlayer = AndroidAudioPlayer(application)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val ttsAvailability: StateFlow<TtsAvailability> = audioPlayer.ttsAvailability

    // Pre-warm all 84 items in memory once for 0ms transitions
    val allItems: List<TracingItem> by lazy { characterRepository.loadAll() }
    val arphicLicenseText: String by lazy { characterRepository.readArphicLicense() }

    init {
        viewModelScope.launch {
            // Warm cache eagerly off startup path
            characterRepository.loadAll()
        }
        viewModelScope.launch {
            progressRepository.progressFlow.collect { progress ->
                audioPlayer.setSoundEnabled(progress.settings.soundEnabled)
                _uiState.update { current ->
                    val nextRoute = if (!current.loaded && !progress.settings.hasSelectedLanguage) {
                        StudioRoute.FirstLaunchLanguage
                    } else if (!current.loaded) {
                        StudioRoute.Home
                    } else {
                        current.route
                    }
                    current.copy(
                        route = nextRoute,
                        progress = progress,
                        loaded = true
                    )
                }
            }
        }
    }

    fun itemsFor(category: ScriptCategory): List<TracingItem> =
        characterRepository.loadCategory(category)

    fun hasNextAfter(item: TracingItem): Boolean =
        characterRepository.nextAfter(item) != null

    fun selectFirstLaunchLanguage(languageCode: String) {
        viewModelScope.launch {
            val normalized = LocaleHelper.normalize(languageCode)
            progressRepository.setLanguage(normalized, markSelected = true)
            _uiState.update {
                it.copy(
                    route = StudioRoute.Home,
                    languageChangedEvent = normalized
                )
            }
        }
    }

    fun changeLanguage(languageCode: String) {
        viewModelScope.launch {
            val normalized = LocaleHelper.normalize(languageCode)
            progressRepository.setLanguage(normalized, markSelected = true)
            _uiState.update { it.copy(languageChangedEvent = normalized) }
        }
    }

    fun consumeLanguageChangedEvent() {
        _uiState.update { it.copy(languageChangedEvent = null) }
    }

    fun openCategory(category: ScriptCategory) {
        _uiState.update { it.copy(route = StudioRoute.Map(category)) }
    }

    fun openTracing(item: TracingItem) {
        _uiState.update { it.copy(route = StudioRoute.Tracing(item)) }
        audioPlayer.playItemPronunciation(item, _uiState.value.progress.settings.languageCode)
    }

    fun onItemCompleted(item: TracingItem, stars: Int) {
        viewModelScope.launch {
            progressRepository.recordStars(item.id, stars)
        }
        audioPlayer.playCelebration()
        audioPlayer.playPraise(_uiState.value.progress.settings.languageCode)
        _uiState.update { it.copy(route = StudioRoute.Reward(item, stars)) }
    }

    fun openNextOrMap(item: TracingItem) {
        val next = characterRepository.nextAfter(item)
        if (next != null) {
            openTracing(next)
        } else {
            openCategory(item.category)
        }
    }

    fun navigateHome() {
        _uiState.update { it.copy(route = StudioRoute.Home) }
    }

    fun navigateBack() {
        _uiState.update { current ->
            val target = when (val r = current.route) {
                is StudioRoute.Map -> StudioRoute.Home
                is StudioRoute.Tracing -> StudioRoute.Map(r.item.category)
                is StudioRoute.Reward -> StudioRoute.Map(r.item.category)
                is StudioRoute.Settings -> StudioRoute.Home
                is StudioRoute.Licenses -> StudioRoute.Settings
                is StudioRoute.DebugPreview -> StudioRoute.Settings
                else -> r
            }
            current.copy(route = target)
        }
    }

    fun showParentGate() {
        _uiState.update { it.copy(showParentGate = true) }
    }

    fun dismissParentGate() {
        _uiState.update { it.copy(showParentGate = false) }
    }

    fun openSettingsAfterGate() {
        _uiState.update { it.copy(showParentGate = false, route = StudioRoute.Settings) }
    }

    fun openLicenses() {
        _uiState.update { it.copy(route = StudioRoute.Licenses) }
    }

    fun openDebugPreview() {
        _uiState.update { it.copy(route = StudioRoute.DebugPreview) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { progressRepository.setSoundEnabled(enabled) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { progressRepository.setDifficulty(difficulty) }
    }

    fun resetProgress() {
        viewModelScope.launch { progressRepository.resetStars() }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
