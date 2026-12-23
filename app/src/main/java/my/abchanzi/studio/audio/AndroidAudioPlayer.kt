package my.abchanzi.studio.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.util.LocaleHelper
import java.util.concurrent.ConcurrentHashMap

/**
 * Fully offline audio player. Speech always comes from bundled Ogg files in res/raw;
 * there is intentionally no runtime speech-engine fallback.
 */
class AndroidAudioPlayer(
    private val context: Context
) : AudioPlayer {

    private var soundEnabled: Boolean = true
    private var mediaPlayer: MediaPlayer? = null
    private val soundPool: SoundPool
    private val chimeSoundIds: List<Int>
    private val winSoundId: Int
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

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
    }

    override fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        if (!enabled) {
            stopSpeech()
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

    private fun itemRawName(item: TracingItem, uiLanguage: String): String {
        val lang = pronunciationLanguage(item, uiLanguage)
        return "${rawPrefix(lang)}_${item.pronunciationKey}"
    }

    private fun exampleWordRawName(item: TracingItem, uiLanguage: String): String? {
        if (item.category == ScriptCategory.HANZI) return null
        val prefix = if (LocaleHelper.normalize(uiLanguage) == LocaleHelper.LANG_MS) "ms" else "en"
        return "${prefix}_word_${item.glyph.lowercase()}"
    }

    override fun canListen(item: TracingItem, uiLanguage: String): Boolean =
        rawResId(itemRawName(item, uiLanguage)) != 0

    override fun canPlayExampleWord(item: TracingItem, uiLanguage: String): Boolean {
        val rawName = exampleWordRawName(item, uiLanguage) ?: return false
        return rawResId(rawName) != 0
    }

    override fun playItemPronunciation(item: TracingItem, uiLanguage: String) {
        if (!soundEnabled) return
        playSpeechRawIfExists(itemRawName(item, uiLanguage))
    }

    override fun playExampleWord(item: TracingItem, uiLanguage: String) {
        if (!soundEnabled) return
        val rawName = exampleWordRawName(item, uiLanguage) ?: return
        playSpeechRawIfExists(rawName)
    }

    override fun playPraise(uiLanguage: String) {
        if (!soundEnabled) return
        val lang = LocaleHelper.normalize(uiLanguage)
        playSpeechRawIfExists("${rawPrefix(lang)}_great")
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

    private fun playSpeechRawIfExists(name: String): Boolean {
        stopSpeech()
        val resId = rawResId(name)
        if (resId == 0) {
            Log.w(TAG, "Missing bundled speech resource: $name")
            return false
        }
        return try {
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
                prepare()
            }
            mediaPlayer = mp
            mp.start()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing bundled speech resource $name", e)
            false
        }
    }

    override fun stopSpeech() {
        mediaPlayer?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    override fun release() {
        stopSpeech()
        soundPool.release()
        loadedSoundIds.clear()
    }

    companion object {
        private const val TAG = "AbcHanziAudio"
    }
}
