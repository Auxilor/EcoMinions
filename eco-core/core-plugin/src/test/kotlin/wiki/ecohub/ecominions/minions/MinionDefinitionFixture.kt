package wiki.ecohub.ecominions.minions

import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.levelling.model.LevellingSpec
import wiki.ecohub.ecominions.minions.model.BreederSettings
import wiki.ecohub.ecominions.minions.model.CollectionSettings
import wiki.ecohub.ecominions.minions.model.FeederSettings
import wiki.ecohub.ecominions.minions.model.FishingSettings
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionEquipment
import wiki.ecohub.ecominions.minions.model.MinionModel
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
object MinionDefinitionFixture {

    fun build(
        id: String = "stone",
        type: MinionType = MinionType.MINER,
        targetBlocks: TargetSet = TargetSet.EMPTY,
        allowedUpgradeIds: List<String> = listOf("speed", "capacity"),
        prices: PriceList = PriceList.EMPTY,
        baseStats: MinionDefinition.BaseStats = MinionDefinition.BaseStats(
            speedTicks = "40",
            efficiencyTicks = "10",
            radius = "2",
            storageSlots = "1",
            maxStorageSlots = "54",
            regenDelayTicks = "60",
            hardSlotCap = 54
        ),
        placement: PlacementSettings = PlacementSettings.NONE,
        levelling: LevellingSpec = LevellingSpec.DISABLED,
        holder: Holder? = null,
        compactorRecipes: List<CompactorRecipeDefinition> = emptyList(),
        collection: CollectionSettings? = null,
        slayer: SlayerSettings? = null,
        feeder: FeederSettings? = null,
        breeder: BreederSettings? = null,
        fishing: FishingSettings? = null,
        bypassAntigrief: Boolean = false,
        limit: Int? = null,
        name: String = "Stone Minion",
        model: MinionModel? = null
    ) = MinionDefinition(
        id = id,
        name = name,
        targetBlocks = targetBlocks,
        allowedUpgradeIds = allowedUpgradeIds,
        type = type,
        baseStats = baseStats,
        spawnItem = SpawnItemSpec(
            itemLookup = "armor_stand",
            displayName = "Stone Minion",
            lore = emptyList()
        ),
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
        placement = placement,
        prices = prices,
        levelling = levelling,
        holder = holder,
        compactorRecipes = compactorRecipes,
        collection = collection,
        slayer = slayer,
        feeder = feeder,
        breeder = breeder,
        fishing = fishing,
        bypassAntigrief = bypassAntigrief,
        limit = limit,
        model = model
    )
}
