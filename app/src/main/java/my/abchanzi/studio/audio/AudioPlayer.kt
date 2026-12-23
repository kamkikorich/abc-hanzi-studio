package my.abchanzi.studio.audio

import my.abchanzi.studio.data.model.TracingItem

interface AudioPlayer {
    fun setSoundEnabled(enabled: Boolean)
    fun canListen(item: TracingItem, uiLanguage: String): Boolean
    fun canPlayExampleWord(item: TracingItem, uiLanguage: String): Boolean
    fun playItemPronunciation(item: TracingItem, uiLanguage: String)
    fun playExampleWord(item: TracingItem, uiLanguage: String)
    fun playPraise(uiLanguage: String)
    fun playStrokeChime(strokeIndex: Int)
    fun playCelebration()
    fun stopSpeech()
    fun release()
}
