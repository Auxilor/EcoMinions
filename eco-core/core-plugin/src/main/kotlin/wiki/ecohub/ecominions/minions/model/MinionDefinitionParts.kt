package wiki.ecohub.ecominions.minions.model

import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.rules.holder.Holder

/** What a minion type is called and which kind of work it does. */
data class MinionIdentity(val id: String, val name: String, val type: MinionType)

/** Where, on what and how fast a minion type works. */
data class MinionWork(
    val targetBlocks: TargetSet,
    val baseStats: MinionDefinition.BaseStats,
    val placement: PlacementSettings,
    /** Whether this type is placed and works where its owner cannot build. */
    val bypassAntigrief: Boolean = false,
    /** The most of this minion each player can place, or null for no cap. */
    val limit: Int? = null
)

/** How a minion type looks, in the world and as an item. */
data class MinionAppearance(
    val spawnItem: SpawnItemSpec,
    val crafting: CraftingSpec?,
    val equipment: MinionEquipment,
    val particles: ParticleSettings,
    /** A ModelEngine or BetterModel model shown instead of the armour stand. Null keeps the stand. */
    val model: MinionModel? = null
)

/** What a minion type can grow into and what its goods are worth. */
data class MinionProgression(
    val allowedUpgradeIds: List<String>,
    val prices: PriceList,
    /** Parsed from the type's `levelling:` block. Disabled unless configured. */
    val levelling: LevellingSpec = LevellingSpec.DISABLED,
    /** Compiled from the type's `effects:` block. Always active, no purchase needed. */
    val holder: Holder? = null,
    /**
     * Resolved from this type's `compactor-recipes:` list of catalog ids. Authored
     * order is the order the compactor menu upgrades through - each recipe is
     * still bought and gated independently, so this only controls display order.
     */
    val compactorRecipes: List<CompactorRecipeDefinition> = emptyList()
)

/** The settings only one kind of minion has. Each is null for every other type. */
data class ActivitySettings(
    /** A collector's filter. */
    val collection: CollectionSettings? = null,
    /** What a slayer kills. */
    val slayer: SlayerSettings? = null,
    /** A feeder's fuel filter. */
    val feeder: FeederSettings? = null,
    /** What a breeder breeds and feeds on. */
    val breeder: BreederSettings? = null,
    /** A fishing minion's water and catch table. */
    val fishing: FishingSettings? = null
)
