package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.core.world.BlockLookup
import com.exanthiax.ecominions.minions.model.MinionBlock
import org.bukkit.Material

/**
 * What the plugin knows about vanilla blocks without being told.
 *
 * Oak grows from a sapling under leaves; wheat sits on farmland; cactus is cut
 * at its base. These are facts about Minecraft, not decisions a server makes,
 * so they live in code and `blocks/` stays empty until someone has a custom
 * block to describe or a default to change.
 *
 * A definition in `blocks/` with the same block id wins over anything here, so
 * every one of these remains overridable without touching the jar.
 *
 * Resolved lazily and through [BlockLookup]: a block this server's version does
 * not have is skipped rather than failing the load.
 */
class VanillaBlockDefaults(
    private val blocks: BlockLookup
) {
    private val byLookup: Map<String, MinionBlock> by lazy { build() }

    /** @return The built-in definition for [lookup], or null if there is none. */
    fun forId(lookup: String): MinionBlock? = byLookup[lookup]

    fun all(): Collection<MinionBlock> = byLookup.values

    private fun build(): Map<String, MinionBlock> {
        val definitions = TREES.mapNotNull { tree(it) } +
            CROPS.mapNotNull { crop(it) } +
            COLUMNS.mapNotNull { column(it) } +
            GROUNDED.mapNotNull { grounded(it) } +
            PROMOTIONS.mapNotNull { promotion(it) } +
            UNMINEABLE.mapNotNull { unmineable(it) } +
            ORES.mapNotNull { ore(it) }

        return definitions.associateBy { it.lookup }
    }

    // A tree species: a log that fells to a sapling, with a canopy to harvest.
    private fun tree(spec: Tree): MinionBlock? = define(id = spec.id, lookup = spec.log) { block ->
        block.copy(
            plant = blocks.lookup(spec.sapling),
            leaves = blocks.lookup(spec.leaves),
            surface = blocks.lookup(spec.surface)
        )
    }

    // A crop: harvested ripe, replanted as itself, and fussy about what is beneath.
    private fun crop(spec: Crop): MinionBlock? = define(id = spec.id, lookup = spec.block) { block ->
        block.copy(
            plant = blocks.lookup(spec.block),
            surface = blocks.lookup(spec.surface)
        )
    }

    // A plant that grows upward and is only ever cut at its base.
    private fun column(spec: Column): MinionBlock? =
        define(id = spec.block.lowercase(), lookup = spec.block) {
            it.copy(stackedColumn = true, surface = spec.surface?.let(blocks::lookup))
        }

    // A plant that only survives on one kind of ground.
    private fun grounded(spec: Grounded): MinionBlock? =
        define(id = spec.block.lowercase(), lookup = spec.block) { it.copy(surface = blocks.lookup(spec.surface)) }

    private fun promotion(spec: Promotion): MinionBlock? = define(id = spec.id, lookup = spec.block) {
        it.copy(promotesTo = spec.becomes, stackedColumn = spec.stackedColumn)
    }

    // A block that breaks badly enough that no minion should be pointed at it.
    private fun unmineable(lookup: String): MinionBlock? =
        define(lookup.lowercase(), lookup) { it.copy(mineable = false) }

    // An ore: regenerates in place and is worth the XP vanilla drops for it.
    private fun ore(spec: Ore): MinionBlock? =
        define(id = spec.block.lowercase(), lookup = spec.block) { it.copy(experience = spec.experience) }

    private fun define(id: String, lookup: String, fill: (MinionBlock) -> MinionBlock): MinionBlock? {
        val block = blocks.lookup(lookup) ?: return null
        val base = MinionBlock.regenDefault(id, lookup, block)
            .copy(vanillaMaterial = Material.matchMaterial(lookup)?.takeIf { it.isBlock })
        return fill(base)
    }

    private data class Tree(
        val id: String,
        val log: String,
        val sapling: String,
        val leaves: String,
        val surface: String = "GRASS_BLOCK"
    )

    private data class Crop(val id: String, val block: String, val surface: String)

    private data class Column(val block: String, val surface: String? = null)

    private data class Grounded(val block: String, val surface: String)

    private data class Ore(val block: String, val experience: IntRange)

    private data class Promotion(
        val id: String,
        val block: String,
        val becomes: String,
        val stackedColumn: Boolean = false
    )

    private companion object {
        /**
         * Listed rather than derived from the log's name: mangrove grows from a
         * propagule on mud, and a naming rule that holds for eight species and
         * breaks on the ninth is worse than a table.
         */
        val TREES = listOf(
            Tree(id = "oak", log = "OAK_LOG", sapling = "OAK_SAPLING", leaves = "OAK_LEAVES"),
            Tree(id = "birch", log = "BIRCH_LOG", sapling = "BIRCH_SAPLING", leaves = "BIRCH_LEAVES"),
            Tree(id = "spruce", log = "SPRUCE_LOG", sapling = "SPRUCE_SAPLING", leaves = "SPRUCE_LEAVES"),
            Tree(id = "jungle", log = "JUNGLE_LOG", sapling = "JUNGLE_SAPLING", leaves = "JUNGLE_LEAVES"),
            Tree(id = "acacia", log = "ACACIA_LOG", sapling = "ACACIA_SAPLING", leaves = "ACACIA_LEAVES"),
            Tree(id = "dark_oak", log = "DARK_OAK_LOG", sapling = "DARK_OAK_SAPLING", leaves = "DARK_OAK_LEAVES"),
            Tree(id = "cherry", log = "CHERRY_LOG", sapling = "CHERRY_SAPLING", leaves = "CHERRY_LEAVES"),
            Tree(id = "pale_oak", log = "PALE_OAK_LOG", sapling = "PALE_OAK_SAPLING", leaves = "PALE_OAK_LEAVES"),
            Tree(
                id = "mangrove",
                log = "MANGROVE_LOG",
                sapling = "MANGROVE_PROPAGULE",
                leaves = "MANGROVE_LEAVES",
                surface = "MUD"
            )
        )

        val CROPS = listOf(
            Crop(id = "wheat", block = "WHEAT", surface = "FARMLAND"),
            Crop(id = "carrots", block = "CARROTS", surface = "FARMLAND"),
            Crop(id = "potatoes", block = "POTATOES", surface = "FARMLAND"),
            Crop(id = "beetroots", block = "BEETROOTS", surface = "FARMLAND"),
            Crop(id = "nether_wart", block = "NETHER_WART", surface = "SOUL_SAND")
        )

        val COLUMNS = listOf(
            Column("SUGAR_CANE"),
            Column("CACTUS", surface = "SAND"),
            Column("BAMBOO"),
            Column("KELP")
        )

        /** Mycelium rather than podzol: mushrooms on it grow in any light. */
        val GROUNDED = listOf(
            Grounded(block = "RED_MUSHROOM", surface = "MYCELIUM"),
            Grounded(block = "BROWN_MUSHROOM", surface = "MYCELIUM")
        )

        val PROMOTIONS = listOf(
            Promotion(id = "bamboo_sapling", block = "BAMBOO_SAPLING", becomes = "BAMBOO"),
            Promotion(id = "kelp_plant", block = "KELP_PLANT", becomes = "KELP", stackedColumn = true)
        )

        /**
         * Amethyst buds are here rather than promoting to the cluster: the
         * bundled data used to do both, and promoting one unmineable block to
         * another unmineable block says the same thing twice.
         */
        val UNMINEABLE = listOf(
            "SMALL_AMETHYST_BUD",
            "MEDIUM_AMETHYST_BUD",
            "LARGE_AMETHYST_BUD",
            "AMETHYST_CLUSTER",
            "POINTED_DRIPSTONE",
            "GLOW_LICHEN",
            "SCULK_VEIN",
            "VINE",
            "TWISTING_VINES",
            "TWISTING_VINES_PLANT",
            "WEEPING_VINES",
            "WEEPING_VINES_PLANT"
        )

        /** Vanilla's XP per ore. Deepslate variants drop the same as their stone ones. */
        val ORES = listOf(
            Ore("COAL_ORE", 0..2),
            Ore("DEEPSLATE_COAL_ORE", 0..2),
            Ore("DIAMOND_ORE", 3..7),
            Ore("DEEPSLATE_DIAMOND_ORE", 3..7),
            Ore("EMERALD_ORE", 3..7),
            Ore("DEEPSLATE_EMERALD_ORE", 3..7),
            Ore("LAPIS_ORE", 2..5),
            Ore("DEEPSLATE_LAPIS_ORE", 2..5),
            Ore("REDSTONE_ORE", 1..5),
            Ore("DEEPSLATE_REDSTONE_ORE", 1..5),
            Ore("NETHER_QUARTZ_ORE", 2..5),
            Ore("NETHER_GOLD_ORE", 0..1),
            Ore("SCULK", 1..1)
        )
    }
}
