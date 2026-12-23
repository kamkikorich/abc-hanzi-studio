package my.abchanzi.studio.ui.tracing

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight pre-allocated particle pool for 60fps stroke sparks and reward confetti.
 */
class ParticlePool(private val capacity: Int = 120) {
    class Particle {
        var active: Boolean = false
        var x: Float = 0f
        var y: Float = 0f
        var vx: Float = 0f
        var vy: Float = 0f
        var size: Float = 12f
        var color: Color = Color.Yellow
        var life: Float = 0f
        var maxLife: Float = 1f
        var rotation: Float = 0f
        var vRot: Float = 0f
        var isStar: Boolean = false
    }

    val particles: Array<Particle> = Array(capacity) { Particle() }

    private val palette = listOf(
        Color(0xFFFFCA28),
        Color(0xFF29B6F6),
        Color(0xFFFF7043),
        Color(0xFF26A69A),
        Color(0xFFAB47BC),
        Color(0xFF66BB6A)
    )

    fun hasActive(): Boolean = particles.any { it.active }

    fun clear() {
        for (p in particles) p.active = false
    }

    fun emitBurst(originX: Float, originY: Float, count: Int = 18, speed: Float = 260f, starsOnly: Boolean = true) {
        var spawned = 0
        for (p in particles) {
            if (!p.active) {
                val angle = Random.nextFloat() * (2f * PI.toFloat())
                val spd = speed * (0.45f + Random.nextFloat() * 0.75f)
                p.active = true
                p.x = originX
                p.y = originY
                p.vx = cos(angle) * spd
                p.vy = sin(angle) * spd - 90f
                p.size = 10f + Random.nextFloat() * 14f
                p.color = palette[Random.nextInt(palette.size)]
                p.maxLife = 0.55f + Random.nextFloat() * 0.45f
                p.life = p.maxLife
                p.rotation = Random.nextFloat() * 360f
                p.vRot = (Random.nextFloat() - 0.5f) * 360f
                p.isStar = starsOnly || Random.nextBoolean()
                spawned++
                if (spawned >= count) break
            }
        }
    }

    fun emitConfettiShower(width: Float, count: Int = 60) {
        var spawned = 0
        for (p in particles) {
            if (!p.active) {
                p.active = true
                p.x = Random.nextFloat() * width
                p.y = -20f - Random.nextFloat() * 180f
                p.vx = (Random.nextFloat() - 0.5f) * 140f
                p.vy = 180f + Random.nextFloat() * 260f
                p.size = 12f + Random.nextFloat() * 14f
                p.color = palette[Random.nextInt(palette.size)]
                p.maxLife = 2.0f + Random.nextFloat() * 1.4f
                p.life = p.maxLife
                p.rotation = Random.nextFloat() * 360f
                p.vRot = (Random.nextFloat() - 0.5f) * 420f
                p.isStar = Random.nextInt(3) == 0
                spawned++
                if (spawned >= count) break
            }
        }
    }

    fun update(dtSeconds: Float, gravity: Float = 520f) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dtSeconds
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy += gravity * dtSeconds
            p.x += p.vx * dtSeconds
            p.y += p.vy * dtSeconds
            p.rotation += p.vRot * dtSeconds
        }
    }
}
