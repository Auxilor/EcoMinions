package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.world.BlockLookup
import com.exanthiax.ecominions.minions.model.PlacementSettings
import com.exanthiax.ecominions.minions.model.TargetSet
import com.exanthiax.ecominions.minions.service.SeedingService
import wiki.ecohub.config.Config
import wiki.ecohub.game.block.lookup.TestableBlock

/** Reads a minion's `placement` section: lift-regen, self-seeding and spacing. */
class PlacementSettingsLoader(
    /** Resolves a configured id to a block on this server, vanilla or custom. */
    private val blocks: BlockLookup
) {
    fun load(config: Config, targets: TargetSet, type: MinionType, context: LoadContext): PlacementSettings {
        val section = config.getSubsection("placement")
        if (!type.usesTargetBlocks) {
            return PlacementSettings.NONE.copy(selfSeed = section.getBoolOrNull("self-seed") ?: type.selfSeedsByDefault)
        }
        val regen = readRegenPlacement(section, targets, context)
        val spacing = readSpacing(section, context)

        if (section.getBoolOrNull("self-seed") ?: type.selfSeedsByDefault) {
            readSeedBlocks(section, targets, type, context)
                .takeIf { it.isNotEmpty() }
                ?.let { return regen.copy(selfSeed = true, seedBlocks = it, spacing = spacing) }
        }
        return regen
    }

    /** Empty blocks between self-seeded plants; 0 packs them side by side. */
    private fun readSpacing(section: Config, context: LoadContext): Int {
        val spacing = section.getIntOrNull("spacing") ?: return 0
        if (spacing < 0) {
            return context.invalid<Int>("placement.spacing", spacing.toString(), "0 or more") ?: 0
        }
        return spacing
    }

    private fun readRegenPlacement(
        section: Config?,
        targets: TargetSet,
        context: LoadContext
    ): PlacementSettings {
        if (section != null && section.getBoolOrNull("lift-regen") != null) {
            return readExplicitPlacement(section, context)
        }
        targets.definitions.firstNotNullOfOrNull { it.surface }
            ?.let { return PlacementSettings(true, it) }
        return PlacementSettings.NONE
    }

    /**
     * What self-seeding places: whatever was asked for, else what each target
     * declares as its `plant`, else the target blocks themselves. Every target
     * is seeded, so a coal minion places deepslate coal as well as coal.
     *
     * Seeding the target block back is the point of a self-seeding miner - it
     * supplies its own ore instead of waiting on a player. What keeps that from
     * running away is [SeedingService] seeding only inside the box the minion mines.
     *
     * A woodcutter must plant a sapling rather than a log, so a target with no
     * `plant` gives it nothing to seed and is reported.
     */
    private fun readSeedBlocks(
        section: Config,
        targets: TargetSet,
        type: MinionType,
        context: LoadContext
    ): List<TestableBlock> {
        val raw = section.getStringOrNull("seed-block")
        if (!raw.isNullOrBlank()) {
            return listOfNotNull(
                blocks.lookup(raw)
                    ?: context.invalid("placement.seed-block", raw, "a block or custom block id")
            )
        }

        val plants = targets.definitions.mapNotNull { it.plant }
        val fallback = plants.ifEmpty {
            if (type == MinionType.WOODCUTTER) emptyList() else targets.definitions.map { it.block }
        }

        if (fallback.isEmpty()) {
            context.violation(
                "placement.self-seed",
                "self-seed is on but there is nothing to seed - give the target block a " +
                    "'plant' in blocks/, or set placement.seed-block"
            )
        }
        return fallback
    }

    private fun readExplicitPlacement(section: Config, context: LoadContext): PlacementSettings {
        if (!section.getBool("lift-regen")) {
            return PlacementSettings.NONE
        }

        val raw = section.getStringOrNull("surface-block")
        if (raw.isNullOrBlank()) {
            context.violation("placement.surface-block", "lift-regen is on but no surface block is set")
            return PlacementSettings.NONE
        }

        val surface = blocks.lookup(raw)
        if (surface == null) {
            context.violation("placement.surface-block", "'$raw' is not a block or custom block id")
            return PlacementSettings.NONE
        }
        return PlacementSettings(true, surface)
    }

    private companion object {
        val MinionType.selfSeedsByDefault: Boolean
            get() = this == MinionType.WOODCUTTER || this == MinionType.SLAYER
    }
}
