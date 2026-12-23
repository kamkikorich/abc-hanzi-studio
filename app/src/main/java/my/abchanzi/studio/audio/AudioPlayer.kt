package my.abchanzi.studio.audio

import kotlinx.coroutines.flow.StateFlow
import my.abchanzi.studio.data.model.TracingItem

data class TtsAvailability(
    val msAvailable: Boolean = true,
    val enAvailable: Boolean = true,
    val zhAvailable: Boolean = true,
    val initialized: Boolean = false
) {
    fun isAvailableFor(languageCode: String): Boolean = when (languageCode) {
        "ms" -> msAvailable
        "zh-CN" -> zhAvailable
        else -> enAvailable
    }
}

interface AudioPlayer {
    val ttsAvailability: StateFlow<TtsAvailability>
    fun setSoundEnabled(enabled: Boolean)
    fun playItemPronunciation(item: TracingItem, uiLanguage: String)
    fun playPraise(uiLanguage: String)
    fun playStrokeChime(strokeIndex: Int)
    fun playCelebration()
    fun canListen(item: TracingItem, uiLanguage: String): Boolean
    fun release()
}
