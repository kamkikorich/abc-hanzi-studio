package my.abchanzi.studio.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.util.LocaleHelper
import java.util.Locale

/**
 * Offline AudioPlayer implementing PRD Sections 8 & 9:
 * 1) Plays bundled res/raw/<lang>_<id>.ogg (Ogg Vorbis, normalized -1 dB) when present.
 * 2) Otherwise falls back cleanly to Android TextToSpeech.
 * 3) Tracks per-language TTS voice availability so UI can disable Listen & warn in Settings.
 */
class AndroidAudioPlayer(
    private val context: Context
) : AudioPlayer, TextToSpeech.OnInitListener {

    private var soundEnabled: Boolean = true
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private val soundPool: SoundPool
    private val chimeSoundIds: List<Int>
    private val winSoundId: Int
    private val loadedSoundIds = mutableSetOf<Int>()

    private val _ttsAvailability = MutableStateFlow(TtsAvailability())
    override val ttsAvailability: StateFlow<TtsAvailability> = _ttsAvailability.asStateFlow()

    init {
        val sfxAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(sfxAttrs)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            } else {
                Log.w(TAG, "SoundPool failed to load sampleId=$sampleId status=$status")
            }
        }

        chimeSoundIds = (1..5).mapNotNull { idx ->
            val resId = rawResId("sfx_chime_$idx")
            if (resId != 0) soundPool.load(context, resId, 1) else null
        }
        val winRes = rawResId("sfx_win")
        winSoundId = if (winRes != 0) soundPool.load(context, winRes, 1) else 0

        tts = try {
            TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.w(TAG, "TTS init failed", e)
            _ttsAvailability.value = TtsAvailability(
                msAvailable = false,
                enAvailable = false,
                zhAvailable = false,
                initialized = true
            )
            null
        }
    }

    override fun onInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            _ttsAvailability.value = TtsAvailability(
                msAvailable = false,
                enAvailable = false,
                zhAvailable = false,
                initialized = true
            )
            return
        }
        fun check(locale: Locale): Boolean {
            val res = engine.isLanguageAvailable(locale)
            return res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
        _ttsAvailability.value = TtsAvailability(
            msAvailable = check(Locale.forLanguageTag("ms-MY")),
            enAvailable = check(Locale.ENGLISH),
            zhAvailable = check(Locale.SIMPLIFIED_CHINESE),
            initialized = true
        )
    }

    override fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        if (!enabled) {
            stopMediaPlayer()
            tts?.stop()
        }
    }

    private fun pronunciationLanguage(item: TracingItem, uiLanguage: String): String =
        when (item.category) {
            ScriptCategory.HANZI -> LocaleHelper.LANG_ZH_CN
            ScriptCategory.LOWER, ScriptCategory.UPPER ->
                if (LocaleHelper.normalize(uiLanguage) == LocaleHelper.LANG_MS) LocaleHelper.LANG_MS
                else LocaleHelper.LANG_EN
        }

    private fun rawPrefix(langCode: String): String = when (LocaleHelper.normalize(langCode)) {
        LocaleHelper.LANG_MS -> "ms"
        LocaleHelper.LANG_ZH_CN -> "zh"
        else -> "en"
    }

    private fun rawResId(name: String): Int =
        context.resources.getIdentifier(name, "raw", context.packageName)

    override fun canListen(item: TracingItem, uiLanguage: String): Boolean {
        val lang = pronunciationLanguage(item, uiLanguage)
        val rawName = "${rawPrefix(lang)}_${item.pronunciationKey}"
        if (rawResId(rawName) != 0) return true
        return _ttsAvailability.value.isAvailableFor(lang)
    }

    override fun playItemPronunciation(item: TracingItem, uiLanguage: String) {
        if (!soundEnabled) return
        val lang = pronunciationLanguage(item, uiLanguage)
        val rawName = "${rawPrefix(lang)}_${item.pronunciationKey}"
        if (playRawIfExists(rawName)) return
        speakWithTts(item.glyph, lang)
    }

    override fun playPraise(uiLanguage: String) {
        if (!soundEnabled) return
        val lang = LocaleHelper.normalize(uiLanguage)
        val rawName = "${rawPrefix(lang)}_great"
        if (playRawIfExists(rawName)) return
        val praiseText = when (lang) {
            LocaleHelper.LANG_MS -> "Syabas!"
            LocaleHelper.LANG_ZH_CN -> "\u771f\u68d2\uff01"
            else -> "Great job!"
        }
        speakWithTts(praiseText, lang)
    }

    override fun playStrokeChime(strokeIndex: Int) {
        if (!soundEnabled || chimeSoundIds.isEmpty()) return
        val soundId = chimeSoundIds[strokeIndex % chimeSoundIds.size]
        if (soundId in loadedSoundIds) {
            soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f)
        }
    }

    override fun playCelebration() {
        if (!soundEnabled || winSoundId == 0) return
        if (winSoundId in loadedSoundIds) {
            soundPool.play(winSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        }
    }

    private fun playRawIfExists(name: String): Boolean {
        val resId = rawResId(name)
        if (resId == 0) return false
        return try {
            stopMediaPlayer()
            val speechAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val mp = MediaPlayer().apply {
                setAudioAttributes(speechAttrs)
                setVolume(1.0f, 1.0f)
                context.resources.openRawResourceFd(resId).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                prepare()
                setOnCompletionListener { player ->
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                }
                setOnErrorListener { player, what, extra ->
                    Log.w(TAG, "MediaPlayer error for $name: what=$what extra=$extra")
                    player.release()
                    if (mediaPlayer === player) mediaPlayer = null
                    true
                }
            }
            mediaPlayer = mp
            mp.start()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing raw audio $name", e)
            false
        }
    }

    private fun speakWithTts(text: String, languageCode: String) {
        val engine = tts ?: return
        if (!_ttsAvailability.value.isAvailableFor(languageCode)) return
        engine.language = LocaleHelper.toLocale(languageCode)
        engine.setSpeechRate(0.88f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "studio_${System.currentTimeMillis()}")
    }

    private fun stopMediaPlayer() {
        mediaPlayer?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    override fun release() {
        stopMediaPlayer()
        soundPool.release()
        loadedSoundIds.clear()
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "AbcHanziAudio"
    }
}
