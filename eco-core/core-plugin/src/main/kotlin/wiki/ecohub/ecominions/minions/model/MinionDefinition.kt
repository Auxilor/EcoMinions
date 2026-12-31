package wiki.ecohub.ecominions.minions.model

import wiki.ecohub.ecominions.api.minion.MinionDefinition as ApiMinionDefinition
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.rules.holder.Holder
import kotlin.math.roundToInt

/**
 * A configured minion. Immutable, fully validated by the time it exists:
 * everything questionable was rejected by the loader.
 */
class MinionDefinition(
    private val identity: MinionIdentity,
    private val work: MinionWork,
    private val appearance: MinionAppearance,
    private val progression: MinionProgression,
    private val activities: ActivitySettings = ActivitySettings()
) : ApiMinionDefinition {
    override val id: String
        get() = identity.id

    override val name: String
        get() = identity.name

    override val type: MinionType
        get() = identity.type

    val targetBlocks: TargetSet
        get() = work.targetBlocks

    val baseStats: BaseStats
        get() = work.baseStats

    val placement: PlacementSettings
        get() = work.placement

    val bypassAntigrief: Boolean
        get() = work.bypassAntigrief

    val limit: Int?
        get() = work.limit

    val spawnItem: SpawnItemSpec
        get() = appearance.spawnItem

    val crafting: CraftingSpec?
        get() = appearance.crafting

    val equipment: MinionEquipment
        get() = appearance.equipment

    val particles: ParticleSettings
        get() = appearance.particles

    val model: MinionModel?
        get() = appearance.model

    override val allowedUpgradeIds: List<String>
        get() = progression.allowedUpgradeIds

    val prices: PriceList
        get() = progression.prices

    val levelling: LevellingSpec
        get() = progression.levelling

    val holder: Holder?
        get() = progression.holder

    val compactorRecipes: List<CompactorRecipeDefinition>
        get() = progression.compactorRecipes

    val collection: CollectionSettings?
        get() = activities.collection

    val slayer: SlayerSettings?
        get() = activities.slayer

    val feeder: FeederSettings?
        get() = activities.feeder

    val breeder: BreederSettings?
        get() = activities.breeder

    val fishing: FishingSettings?
        get() = activities.fishing

    /** Preview value shown before a minion's actual level is known, e.g. in the type-select menu. */
    override val baseSpeedTicks: Int
        get() = baseStats.valueOf(MinionStat.SPEED_TICKS, PREVIEW_LEVEL)

    override val baseStorageSlots: Int
        get() = baseStats.valueOf(MinionStat.INVENTORY_SLOTS, PREVIEW_LEVEL)

    override val targetBlockIds: Set<String>
        get() = targetBlocks.ids

    override val isLevellable: Boolean
        get() = levelling.enabled

    override val maxLevel: Int
        get() = levelling.maxLevel

    /**
     * Base stats as authored, which may be expressions in `%level%`.
     *
     * The evaluator is a constructor parameter so the model layer never reaches
     * for eco's expression engine, and so a test can supply plain arithmetic.
     */
    data class BaseStats(
        val speedTicks: String,
        val efficiencyTicks: String,
        val radius: String,
        /**
         * The work box's vertical span in blocks, from the type's floor upward.
         * The loader fills an unset value from [defaultHeight], so the fallback
         * here only applies to stats built without a type.
         */
        val height: String = FALLBACK_HEIGHT,
        /** The first layer of the work box, relative to the minion. A whole number, never levelled. */
        val floorOffset: Int = FALLBACK_FLOOR_OFFSET,
        val storageSlots: String,
        val maxStorageSlots: String,
        val regenDelayTicks: String,
        /** `minion.hard-slot-cap` at load time - [maxStorageSlots] is clamped to it on every read. */
        val hardSlotCap: Int,
        /** Used only for [maxStorageSlots], which rounds rather than truncates - it is a slot count, not a rate. */
        val evaluateRounded: (String, Int) -> Int = { expression, _ -> expression.trim().toDouble().roundToInt() },
        val evaluate: (String, Int) -> Int = { expression, _ -> expression.trim().toInt() }
    ) {
        fun valueOf(stat: MinionStat, level: Int): Int = when (stat) {
            MinionStat.SPEED_TICKS -> evaluate(speedTicks, level).coerceAtLeast(1)
            MinionStat.EFFICIENCY_TICKS -> evaluate(efficiencyTicks, level).coerceAtLeast(0)
            MinionStat.RADIUS -> evaluate(radius, level).coerceAtLeast(1)
            MinionStat.HEIGHT -> evaluate(height, level).coerceAtLeast(1)
            MinionStat.INVENTORY_SLOTS -> evaluate(
                storageSlots,
                level
            ).coerceIn(minimumValue = 1, maximumValue = maxStorageSlotsAt(level))
        }

        fun regenDelayAt(level: Int): Int = evaluate(regenDelayTicks, level).coerceAtLeast(1)

        fun maxStorageSlotsAt(level: Int): Int = evaluateRounded(
            maxStorageSlots,
            level
        ).coerceIn(minimumValue = 1, maximumValue = hardSlotCap)
    }

    override fun toString(): String = "MinionDefinition(id=$id)"

    companion object {
        private const val PREVIEW_LEVEL = 1

        /** For stats built without a type; the three-block box every type once had. */
        const val FALLBACK_HEIGHT = "3"

        const val FALLBACK_FLOOR_OFFSET = -1

        /**
         * The `base-stats.height` a type gets when its config sets none.
         *
         * Sized to where each type's blocks sit above its floor: ore fills the ring
         * below the minion, a crop stands at the minion's own level, and a tree needs
         * room for its trunk - see [TreeShape.MAX_REACHABLE_TRUNK].
         */
        fun defaultHeight(type: MinionType): String = when (type) {
            MinionType.MINER -> "1"
            MinionType.FARMER -> "1"
            MinionType.WOODCUTTER -> "5"
            MinionType.SLAYER -> "3"
            MinionType.FISHING -> "1"
            MinionType.COLLECTOR -> "3"
            MinionType.FEEDER -> "3"
            MinionType.BREEDER -> "3"
        }

        /** Where a type's work box starts when `placement.floor-offset` is not set. */
        fun defaultFloorOffset(type: MinionType): Int = when (type) {
            MinionType.MINER -> -1
            MinionType.FARMER -> 0
            MinionType.WOODCUTTER -> 0
            MinionType.SLAYER -> 0
            MinionType.FISHING -> -1
            MinionType.COLLECTOR -> -1
            MinionType.FEEDER -> -1
            MinionType.BREEDER -> -1
        }
    }
}
