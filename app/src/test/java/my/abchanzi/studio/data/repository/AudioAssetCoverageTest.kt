package my.abchanzi.studio.data.repository

import my.abchanzi.studio.data.model.ScriptCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class AudioAssetCoverageTest {

    private fun repoFile(relativePath: String): File {
        val direct = File(relativePath)
        return if (direct.exists()) direct else File("..", relativePath)
    }

    private fun openAssetFromDisk(relativePath: String): FileInputStream {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Asset not found: $relativePath (cwd=${File(".").absolutePath})")
        return FileInputStream(file)
    }

    private fun expectedAudioIds(): Set<String> {
        val repo = CharacterRepository(::openAssetFromDisk)
        val all = repo.loadAll()
        val expected = linkedSetOf<String>()

        for (item in all) {
            when (item.category) {
                ScriptCategory.HANZI -> expected += "zh_${item.id.lowercase()}"
                ScriptCategory.LOWER, ScriptCategory.UPPER -> {
                    val letter = item.glyph.lowercase()
                    expected += "ms_$letter"
                    expected += "en_$letter"
                    if (item.word.ms.isNotBlank()) expected += "ms_word_$letter"
                    if (item.word.en.isNotBlank()) expected += "en_word_$letter"
                }
            }
        }

        expected += setOf(
            "ms_great",
            "en_great",
            "zh_great",
            "sfx_chime_1",
            "sfx_chime_2",
            "sfx_chime_3",
            "sfx_chime_4",
            "sfx_chime_5",
            "sfx_win"
        )
        return expected
    }

    @Test
    fun everyRequiredBundledAudioFileExists() {
        val missing = expectedAudioIds().filter { id ->
            val file = repoFile("app/src/main/res/raw/$id.ogg")
            !file.isFile || file.length() < 500L
        }
        assertTrue(
            "Missing or invalid bundled audio resources: ${missing.joinToString(", ")}",
            missing.isEmpty()
        )
    }

    @Test
    fun audioManifestCoversExactlyEveryRuntimeSpeechClip() {
        val expectedSpeech = expectedAudioIds().filterNot { it.startsWith("sfx_") }.toSet()
        val manifestIds = repoFile("tools/audio_manifest.csv")
            .readLines(Charsets.UTF_8)
            .drop(1)
            .filter { it.isNotBlank() }
            .map { it.substringBefore(',') }
            .toSet()

        val missingFromManifest = expectedSpeech - manifestIds
        val unexpectedInManifest = manifestIds - expectedSpeech
        assertTrue(
            "Manifest missing ids: ${missingFromManifest.joinToString(", ")}",
            missingFromManifest.isEmpty()
        )
        assertTrue(
            "Manifest has ids not required at runtime: ${unexpectedInManifest.joinToString(", ")}",
            unexpectedInManifest.isEmpty()
        )
    }

    @Test
    fun runtimeAudioPlayerHasNoRuntimeTtsFallback() {
        val source = repoFile("app/src/main/java/my/abchanzi/studio/audio/AndroidAudioPlayer.kt")
            .readText(Charsets.UTF_8)
        assertFalse("Runtime Android TTS API must not be referenced", source.contains("TextToSpeech"))
        assertFalse("Runtime Android TTS package must not be imported", source.contains("android.speech.tts"))
    }
}
