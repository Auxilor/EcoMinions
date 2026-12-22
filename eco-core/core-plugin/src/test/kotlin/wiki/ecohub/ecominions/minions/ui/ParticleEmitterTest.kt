package wiki.ecohub.ecominions.minions.ui

import io.mockk.mockk
import org.bukkit.Location
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import wiki.ecohub.ecominions.minions.model.ParticleSettings
import wiki.ecohub.game.particle.SpawnableParticle
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs

class ParticleEmitterTest {

    private val emitter = ParticleEmitter()
    private val origin = Location(null, 10.0, 64.0, -5.0)

    /** eco spawns a whole batch on one point, so the spread has to be built here. */
    @Test
    @DisplayName("every particle in the count is spawned individually")
    fun everyParticleCountSpawned() {
        val particle = RecordingParticle()

        emitter.emit(origin, layer(particle, count = 4, offset = 0.4))

        assertEquals(4, particle.spawned.size)
        assertTrue(particle.spawned.all { (_, amount) -> amount == 1 })
    }

    @Test
    @DisplayName("particles are scattered within the layer's offset")
    fun particlesScatteredWithinLayer() {
        val particle = RecordingParticle()

        emitter.emit(origin, layer(particle, count = 50, offset = 0.4))

        assertTrue(
            particle.spawned.all { (location, _) ->
                abs(location.x - origin.x) <= 0.4 &&
                    abs(location.y - origin.y) <= 0.4 &&
                    abs(location.z - origin.z) <= 0.4
            }
        )
    }

    /** A wireframe outline has to land exactly on its point, not near it. */
    @Test
    @DisplayName("a zero offset spawns on the point itself")
    fun zeroOffsetSpawnsPointItself() {
        val particle = RecordingParticle()

        emitter.emit(origin, layer(particle, count = 2, offset = 0.0))

        assertTrue(particle.spawned.all { (location, _) -> location == origin })
    }

    @Test
    @DisplayName("emitting does not move the caller's location")
    fun emittingNotMoveCallerLocation() {
        val particle = RecordingParticle()

        emitter.emit(origin, layer(particle, count = 5, offset = 0.4))

        assertEquals(Location(null, 10.0, 64.0, -5.0), origin)
    }

    @Test
    @DisplayName("targeting a player spawns for that player alone")
    fun targetingPlayerSpawnsPlayer() {
        val particle = RecordingParticle()
        val player = mockk<Player>()

        emitter.emitTo(player, origin, layer(particle, count = 3, offset = 0.0))

        assertEquals(3, particle.targeted.size)
        assertTrue(particle.targeted.all { it === player })
        assertTrue(particle.spawned.isEmpty())
    }

    private fun layer(particle: SpawnableParticle, count: Int, offset: Double) =
        ParticleSettings.Layer(
            particle = particle,
            intervalTicks = 20,
            count = count,
            offset = offset
        )

    private class RecordingParticle : SpawnableParticle {
        val spawned = CopyOnWriteArrayList<Pair<Location, Int>>()
        val targeted = CopyOnWriteArrayList<Player>()

        override fun spawn(location: Location, amount: Int) {
            spawned += location.clone() to amount
        }

        override fun spawnTo(player: Player, location: Location, amount: Int) {
            targeted += player
        }
    }
}
