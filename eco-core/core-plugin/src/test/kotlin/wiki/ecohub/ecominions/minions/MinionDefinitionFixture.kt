package wiki.ecohub.ecominions.minions

import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.ecominions.minions.model.ActivitySettings
import wiki.ecohub.ecominions.minions.model.BreederSettings
import wiki.ecohub.ecominions.minions.model.CollectionSettings
import wiki.ecohub.ecominions.minions.model.FeederSettings
import wiki.ecohub.ecominions.minions.model.FishingSettings
import wiki.ecohub.ecominions.minions.model.MinionAppearance
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionEquipment
import wiki.ecohub.ecominions.minions.model.MinionIdentity
import wiki.ecohub.ecominions.minions.model.MinionModel
import wiki.ecohub.ecominions.minions.model.MinionProgression
import wiki.ecohub.ecominions.minions.model.MinionWork
import wiki.ecohub.ecominions.minions.model.ParticleSettings
import wiki.ecohub.ecominions.minions.model.PlacementSettings
import wiki.ecohub.ecominions.minions.model.PriceList
import wiki.ecohub.ecominions.minions.model.SlayerSettings
import wiki.ecohub.ecominions.minions.model.SpawnItemSpec
import wiki.ecohub.ecominions.minions.model.TargetSet
import wiki.ecohub.rules.holder.Holder

/**
 * A minimal minion definition for tests.
 *
 * Deliberately avoids Bukkit enums so the pure layers can be tested without a
 * server present.
 */
data class MinionDefinitionFixture(
    val id: String = "stone",
    val type: MinionType = MinionType.MINER,
    val targetBlocks: TargetSet = TargetSet.EMPTY,
    val allowedUpgradeIds: List<String> = listOf("speed", "capacity"),
    val prices: PriceList = PriceList.EMPTY,
    val baseStats: MinionDefinition.BaseStats = MinionDefinition.BaseStats(
        speedTicks = "40",
        efficiencyTicks = "10",
        radius = "2",
        storageSlots = "1",
        maxStorageSlots = "54",
        regenDelayTicks = "60",
        hardSlotCap = 54
    ),
    val placement: PlacementSettings = PlacementSettings.NONE,
    val levelling: LevellingSpec = LevellingSpec.DISABLED,
    val holder: Holder? = null,
    val compactorRecipes: List<CompactorRecipeDefinition> = emptyList(),
    val collection: CollectionSettings? = null,
    val slayer: SlayerSettings? = null,
    val feeder: FeederSettings? = null,
    val breeder: BreederSettings? = null,
    val fishing: FishingSettings? = null,
    val bypassAntigrief: Boolean = false,
    val limit: Int? = null,
    val name: String = "Stone Minion",
    val model: MinionModel? = null
) {
    fun build(): MinionDefinition = MinionDefinition(
        identity = MinionIdentity(id = id, name = name, type = type),
        work = MinionWork(targetBlocks, baseStats, placement, bypassAntigrief, limit),
        appearance = MinionAppearance(
            spawnItem = SpawnItemSpec(itemLookup = "armor_stand", displayName = "Stone Minion", lore = emptyList()),
            crafting = null,
            equipment = MinionEquipment.EMPTY,
            particles = ParticleSettings(
                full = null,
                fullPlayerRadius = 16,
                idle = null,
                idlePlayerRadius = 16,
                blocked = null,
                blockedPlayerRadius = 16
            ),
            model = model
        ),
        progression = MinionProgression(allowedUpgradeIds, prices, levelling, holder, compactorRecipes),
        activities = ActivitySettings(
            collection = collection,
            slayer = slayer,
            feeder = feeder,
            breeder = breeder,
            fishing = fishing
        )
    )
}
