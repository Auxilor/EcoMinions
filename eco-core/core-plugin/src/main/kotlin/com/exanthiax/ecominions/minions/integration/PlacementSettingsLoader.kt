package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.world.BlockLookup
import com.exanthiax.ecominions.minions.model.PlacementSettings
import com.exanthiax.ecominions.minions.model.TargetSet
import wiki.ecohub.config.Config
import wiki.ecohub.game.block.lookup.TestableBlock

/** Reads a minion's `placement` section: lift-regen, self-seeding and spacing. */
class PlacementSettingsLoader(
    /** Resolves a configured id to a block on this server, vanilla or custom. */
    private val blocks: BlockLookup
) {
    fun load(config: Config, targets: TargetSet, type: MinionType, context: LoadContext): PlacementSettings {
        val section = config.getSubsection("placement")
        val selfSeed = section.getBoolOrNull("self-seed") ?: type.selfSeedsByDefault
        if (!type.usesTargetBlocks) {
            return PlacementSettings.NONE.copy(selfSeed = selfSeed)
        }
        val regen = readRegenPlacement(section, targets, context)
        val spacing = readSpacing(section, context)

        val seeds = if (selfSeed) readSeedBlocks(section, targets, type, context) else emptyList()
        return if (seeds.isEmpty()) regen else regen.copy(selfSeed = true, seedBlocks = seeds, spacing = spacing)
    }

    // Empty blocks between self-seeded plants; 0 packs them side by side.
    private fun readSpacing(section: Config, context: LoadContext): Int {
        val spacing = section.getIntOrNull("spacing") ?: 0
        return if (spacing < 0) {
            context.invalid<Int>(param = "placement.spacing", value = spacing.toString(), expected = "0 or more") ?: 0
        } else {
            spacing
        }
    }

    private fun readRegenPlacement(
        section: Config?,
        targets: TargetSet,
        context: LoadContext
    ): PlacementSettings {
        val surface = targets.definitions.firstNotNullOfOrNull { it.surface }
        return when {
            section != null && section.getBoolOrNull("lift-regen") != null -> readExplicitPlacement(section, context)
            surface != null -> PlacementSettings(true, surface)
            else -> PlacementSettings.NONE
        }
    }

    // What self-seeding places: whatever was asked for, else what each target
    // declares as its `plant`, else the target blocks themselves. Every target
    // is seeded, so a coal minion places deepslate coal as well as coal.
    //
    // Seeding the target block back is the point of a self-seeding miner - it
    // supplies its own ore instead of waiting on a player. What keeps that from
    // running away is [SeedingService] seeding only inside the box the minion mines.
    //
    // A woodcutter must plant a sapling rather than a log, so a target with no
    // `plant` gives it nothing to seed and is reported.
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
                    ?: context.invalid(
                        param = "placement.seed-block",
                        value = raw,
                        expected = "a block or custom block id"
                    )
            )
        }

        val plants = targets.definitions.mapNotNull { it.plant }
        val fallback = plants.ifEmpty {
            if (type == MinionType.WOODCUTTER) emptyList() else targets.definitions.map { it.block }
        }

        if (fallback.isEmpty()) {
            context.violation(
                param = "placement.self-seed",
                message = "self-seed is on but there is nothing to seed - give the target block a " +
                    "'plant' in blocks/, or set placement.seed-block"
            )
        }
        return fallback
    }

    private fun readExplicitPlacement(section: Config, context: LoadContext): PlacementSettings {
        val liftRegen = section.getBool("lift-regen")
        val raw = section.getStringOrNull("surface-block")?.takeIf { liftRegen }
        val surface = raw?.takeIf { it.isNotBlank() }?.let { blocks.lookup(it) }
        val problem = when {
            !liftRegen || surface != null -> null
            raw.isNullOrBlank() -> "lift-regen is on but no surface block is set"
            else -> "'$raw' is not a block or custom block id"
        }
        problem?.let { context.violation(param = "placement.surface-block", message = it) }
        return if (surface != null) PlacementSettings(true, surface) else PlacementSettings.NONE
    }

    private companion object {
        val MinionType.selfSeedsByDefault: Boolean
            get() = this == MinionType.WOODCUTTER || this == MinionType.SLAYER
    }
}
