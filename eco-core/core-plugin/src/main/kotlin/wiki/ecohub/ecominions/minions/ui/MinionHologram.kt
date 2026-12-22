package wiki.ecohub.ecominions.minions.ui

import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.minions.integration.MinionPlaceholders
import wiki.ecohub.ecominions.minions.model.MinionSettings
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionActivityService
import wiki.ecohub.provider.hologram.HologramManager
import wiki.ecohub.provider.hologram.HologramOptions

/**
 * The floating label above a minion: an eco hologram, sent to nearby players as packets, so it
 * follows the minion without a real entity to lose on a chunk unload or orphan on a crash.
 */
class MinionHologram(
    private val messages: Messages,
    private val settings: SettingsHolder<MinionSettings>,
    private val activity: MinionActivityService
) {
    /** How often the label is redrawn. */
    val refreshTicks: Int
        get() = settings.value.hologramRefreshTicks

    fun refresh(minion: Minion) {
        val background = settings.value.hologramBackground
        val existing = minion.hologram

        if (existing != null && minion.hologramBackground == background) {
            existing.setContents(linesFor(minion))
            existing.setLocation(anchorOf(minion))
            return
        }

        existing?.remove()

        if (minion.entity.isDead) {
            minion.hologram = null
            return
        }

        minion.hologram = HologramManager.createHologram(
            anchorOf(minion),
            HologramOptions.builder()
                .contents(linesFor(minion))
                .backgroundColor(background)
                .build()
        )
        minion.hologramBackground = background
    }

    fun remove(minion: Minion) {
        minion.hologram?.remove()
        minion.hologram = null
    }

    private fun anchorOf(minion: Minion) =
        minion.entity.location.clone().add(0.0, settings.value.hologramOffset, 0.0)

    private fun linesFor(minion: Minion): List<String> {
        val context = TemplateContext.from(MinionPlaceholders.MINION to minion)
        val lines = mutableListOf(
            messages.line("hologram.line-1", context),
            messages.line("hologram.line-2", context)
        )
        generateSequence(FIRST_EXTRA_LINE) { it + 1 }
            .map { "hologram.line-$it" }
            .takeWhile { messages.has(it) }
            .forEach { lines += messages.line(it, context) }

        val status = when {
            activity.isLimited(minion) -> "hologram.limited"
            !activity.isActive(minion) -> "hologram.idle"
            minion.animation == Minion.AnimationState.FULL -> "hologram.full"
            minion.animation == Minion.AnimationState.BLOCKED || minion.blockedReason != Minion.NO_TARGET ->
                statusPath(minion)
            else -> null
        }

        return lines + listOfNotNull(status?.let { messages.line(it, context) })
    }

    // A reason with no lang line falls back to the original "No Blocks to Mine" text.
    private fun statusPath(minion: Minion): String =
        "hologram.${minion.blockedReason}".takeIf { messages.has(it) } ?: "hologram.no-target"
}

// Lines 1 and 2 are always shown; any numbered line after them is optional.
private const val FIRST_EXTRA_LINE = 3
