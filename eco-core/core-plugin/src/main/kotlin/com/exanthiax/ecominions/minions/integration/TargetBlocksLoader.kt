package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.api.minion.MinionType
import com.exanthiax.ecominions.core.error.LoadContext
import com.exanthiax.ecominions.core.world.BlockLookup
import com.exanthiax.ecominions.minions.model.MinionBlock
import com.exanthiax.ecominions.minions.model.TargetSet
import org.bukkit.Material
import wiki.ecohub.config.Config

/** Reads a minion's `target-blocks`, resolved against the `blocks/` catalog. */
class TargetBlocksLoader(
    /** Resolves a configured id to a block on this server, vanilla or custom. */
    private val blocks: BlockLookup,
    /**
     * Looks one entry out of the `blocks/` catalog **by its block id**, not by
     * its file name: `target-blocks` names `OAK_LOG`, while the file that
     * defines it is `oak.yml`.
     */
    private val blockDefinition: (String) -> MinionBlock?
) {
    /**
     * @return The targets of a type that mines, [TargetSet.EMPTY] for one that does not, or null
     *         after a violation when a type that mines has nothing it can mine.
     */
    fun load(type: MinionType, config: Config, context: LoadContext): TargetSet? =
        if (type.usesTargetBlocks) {
            readBlockTargets(type, config, context)
        } else {
            reportUnusedTargets(type, config, context)
            TargetSet.EMPTY
        }

    // Lift-regen and self-seeding defaults, taken from the blocks being farmed.
    //
    // A target that declares a `surface` in `blocks/` wants to be lifted onto
    // it - that is how a crop lands on farmland without anyone configuring it.
    // Self-seeding is off unless asked for, except on woodcutters, which have
    // always planted their own saplings.
    private fun readBlockTargets(type: MinionType, config: Config, context: LoadContext): TargetSet? {
        val configured = readTargetBlocks(config)
        val targets = resolveTargets(configured, context)
        val problem = when {
            configured.isEmpty() -> "no valid blocks - the minion would never mine"
            targets.isEmpty -> "every configured block is an invalid mining target"
            else -> null
        }
        problem?.let { context.violation(param = "target-blocks", message = it) }
        return targets.takeIf { problem == null && rejectUnfellableTargets(type, it, context) }
    }

    private fun reportUnusedTargets(type: MinionType, config: Config, context: LoadContext) {
        if (readTargetBlocks(config).isNotEmpty()) {
            context.violation(param = "target-blocks", message = "is not used by type: ${type.id}")
        }
    }

    // Ids as authored - eco resolves them, so a custom block id is as valid as a material.
    private fun readTargetBlocks(config: Config): List<String> =
        config.getStrings("target-blocks").filter { it.isNotBlank() }

    // Every configured id, resolved to its `blocks/` definition.
    //
    // An id with no definition file gets a plain regen default rather than
    // being dropped, which is the behaviour `blocks/_example.yml` has always
    // promised. A definition that promotes - a seed to its crop - is followed
    // once, and one that is not mineable is dropped with a violation, so a
    // config asking a minion to farm dripstone says why it will not.
    private fun resolveTargets(configured: List<String>, context: LoadContext): TargetSet {
        val resolved = configured.mapNotNull { id ->
            val definition = resolve(id, context)
            val promoted = definition?.promotesTo?.let { resolve(it, context) } ?: definition
            if (promoted == null || promoted.mineable) {
                promoted
            } else {
                context.invalid<MinionBlock>(
                    param = "target-blocks",
                    value = id,
                    expected = "a block a minion can mine"
                )
            }
        }
        return TargetSet(resolved.distinctBy { it.lookup })
    }

    // Returns [id]'s definition, or a plain regen default if no file defines it.
    private fun resolve(id: String, context: LoadContext): MinionBlock? =
        blockDefinition(id)
            ?: blocks.lookup(id)?.let { block ->
                MinionBlock.regenDefault(id = id.lowercase(), lookup = id, block = block)
                    .copy(vanillaMaterial = Material.matchMaterial(id)?.takeIf { m -> m.isBlock })
            }
            ?: context.invalid(param = "target-blocks", value = id, expected = "a block or custom block id")

    // Returns false if this is a woodcutter aimed at something that is not a tree.
    //
    // Fatal rather than a warning, because a woodcutter clears what it breaks
    // instead of regenerating it. Loading one anyway would let it strip a block
    // it can never replant - it would eat a player's build and then sit blocked.
    private fun rejectUnfellableTargets(
        type: MinionType,
        targets: TargetSet,
        context: LoadContext
    ): Boolean {
        val unfellable = targets.definitions
            .filter { it.plant == null || it.leaves == null }
            .takeIf { type == MinionType.WOODCUTTER }
            .orEmpty()
        if (unfellable.isNotEmpty()) {
            context.violation(
                param = "target-blocks",
                message = unfellable.joinToString(", ") { it.lookup } +
                    " is not a tree - a woodcutter fells what it breaks and never puts it back, so it " +
                    "would destroy this permanently. Give it a 'plant' and 'leaves' in blocks/, or use " +
                    "type: miner."
            )
        }
        return unfellable.isEmpty()
    }
}

/** Whether this type works the blocks named in its `target-blocks`. */
internal val MinionType.usesTargetBlocks: Boolean
    get() = when (this) {
        MinionType.MINER, MinionType.FARMER, MinionType.WOODCUTTER -> true
        MinionType.SLAYER, MinionType.FISHING, MinionType.COLLECTOR,
        MinionType.FEEDER, MinionType.BREEDER -> false
    }
