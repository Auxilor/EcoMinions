package wiki.ecohub.ecominions.minions.integration

import org.bukkit.Material
import wiki.ecohub.config.Config
import wiki.ecohub.core.platform.NamespacedKeyUtils
import wiki.ecohub.ecominions.api.minion.MinionType
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.core.error.LoadContext
import wiki.ecohub.ecominions.core.registry.ConfigLoader
import wiki.ecohub.ecominions.core.world.BlockLookup
import wiki.ecohub.ecominions.core.world.EcoEntityLookup
import wiki.ecohub.ecominions.core.world.EntityLookup
import wiki.ecohub.ecominions.core.world.ItemLookup
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.levelling.integration.LevellingLoader
import wiki.ecohub.ecominions.minions.model.ActivitySettings
import wiki.ecohub.ecominions.minions.model.CraftingSpec
import wiki.ecohub.ecominions.minions.model.MinionAppearance
import wiki.ecohub.ecominions.minions.model.MinionBlock
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.model.MinionEquipment
import wiki.ecohub.ecominions.minions.model.MinionIdentity
import wiki.ecohub.ecominions.minions.model.MinionModel
import wiki.ecohub.ecominions.minions.model.MinionProgression
import wiki.ecohub.ecominions.minions.model.MinionWork
import wiki.ecohub.ecominions.minions.model.PriceList
import wiki.ecohub.ecominions.minions.model.SpawnItemSpec
import wiki.ecohub.ecominions.minions.model.TargetSet
import wiki.ecohub.ecominions.minions.model.parseMinionType
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.holder.Holder
import wiki.ecohub.rules.holder.SimpleHolder

/** Resolves configured ids to what this server has, vanilla or custom. */
class DefinitionLookups(
    val blocks: BlockLookup,
    val items: ItemLookup,
    val entities: EntityLookup = EcoEntityLookup()
)

/** The other config catalogs a minion type refers to. */
class DefinitionCatalogs(
    /**
     * Looks one entry out of the `blocks/` catalog **by its block id**, not by
     * its file name: `target-blocks` names `OAK_LOG`, while the file that
     * defines it is `oak.yml`.
     */
    val blockDefinition: (String) -> MinionBlock?,
    /** Looks one entry out of the `compactor-recipes/` catalog. */
    val compactorRecipe: (String) -> CompactorRecipeDefinition?,
    /** Every catalog id, for the "known: [...]" half of an unresolvable-id violation. */
    val compactorRecipeIds: () -> Collection<String>,
    /** Every upgrade id, so `allowed-upgrades` can reject one that does not exist. */
    val upgradeIds: () -> Collection<String>,
    /** Resolves a feeder's `fuels:` ids. */
    val fuels: FuelService
)

/** Parses one file in `minions/` into a validated [MinionDefinition]. */
class MinionDefinitionLoader(
    private val lookups: DefinitionLookups,
    private val catalogs: DefinitionCatalogs,
    /** Whether config.yml lets prices come from EcoShop, making sell-prices optional. */
    private val autoPricingEnabled: () -> Boolean,
    /** config.yml's ceiling on any type's declared slots. Read per load, so reloads apply. */
    hardSlotCap: () -> Int
) : ConfigLoader<MinionDefinition> {
    private val particles = ParticleSettingsLoader()
    private val levelling = LevellingLoader()
    private val collectionSettings = CollectionSettingsLoader(lookups.items)
    private val breederSettings = BreederSettingsLoader(lookups.entities, lookups.items)
    private val feederSettings = FeederSettingsLoader(catalogs.fuels)
    private val dropLists = MinionDropListLoader(lookups.items)
    private val slayerSettings = SlayerSettingsLoader(lookups.entities, dropLists)
    private val fishingSettings = FishingSettingsLoader(dropLists)
    private val targetBlocks = TargetBlocksLoader(lookups.blocks, catalogs.blockDefinition)
    private val placementSettings = PlacementSettingsLoader(lookups.blocks)
    private val baseStats = BaseStatsLoader(hardSlotCap)

    override fun load(id: String, config: Config, context: LoadContext): MinionDefinition? {
        val type = parseMinionType(config.getStringOrNull("type"))
        if (type == null) {
            context.violation(
                param = "type",
                message = "must be one of ${MinionType.entries.joinToString(", ") { it.id }}"
            )
            return null
        }

        return targetBlocks.load(type, config, context)
            ?.let { targets -> loadTyped(id, type, targets, config, context) }
    }

    private fun loadTyped(
        id: String,
        type: MinionType,
        targets: TargetSet,
        config: Config,
        context: LoadContext
    ): MinionDefinition? {
        val levelling = levelling.load(config, context)
        val statsValid = baseStats.validate(config, levelling.maxLevel, context)

        val spawnItem = readSpawnItem(config)
        val compactorRecipes = readCompactorRecipes(config, context)
        val allowedUpgrades = readAllowedUpgrades(config, context) + compactorRecipes.map { it.upgrade.id }
        val sellPrices = readSellPrices(config, context)

        if (AUTO_SELL in allowedUpgrades && sellPrices.isEmpty && !autoPricingEnabled()) {
            context.violation(
                param = "sell-prices",
                message = "'$AUTO_SELL' is allowed but no prices are configured, and sell-pricing." +
                    "auto-from-ecoshop is off - auto sell would pay nothing"
            )
        }

        val placement = placementSettings.load(config, targets, type, context)
        val floorOffset = floorOffset(config.getStringOrNull("placement.floor-offset"), type, context)
        val activities = readActivitySettings(type, config, context)
        if (activities == null || !statsValid) {
            return null
        }

        return MinionDefinition(
            identity = MinionIdentity(id = id, name = config.getFormattedString("name"), type = type),
            work = MinionWork(
                targetBlocks = targets,
                baseStats = baseStats.load(config, type, floorOffset),
                placement = placement,
                bypassAntigrief = config.getBool("bypass-antigrief"),
                limit = config.getIntOrNull("limit")?.coerceAtLeast(0)
            ),
            appearance = MinionAppearance(
                spawnItem = spawnItem,
                crafting = readCrafting(config, context),
                equipment = readEquipment(config),
                particles = particles.load(config.getSubsection("particles"), context),
                model = model(config.getSubsection("model"), context)
            ),
            progression = MinionProgression(
                allowedUpgradeIds = allowedUpgrades,
                prices = sellPrices,
                levelling = levelling,
                holder = compileHolder(id, config, context),
                compactorRecipes = compactorRecipes
            ),
            activities = activities
        )
    }

    // Null when the type has settings of its own that did not load.
    private fun readActivitySettings(type: MinionType, config: Config, context: LoadContext): ActivitySettings? =
        when (type) {
            MinionType.SLAYER -> slayerSettings.load(config, context)?.let { ActivitySettings(slayer = it) }
            MinionType.BREEDER -> breederSettings.load(config, context)?.let { ActivitySettings(breeder = it) }
            MinionType.FEEDER -> feederSettings.load(config, context)?.let { ActivitySettings(feeder = it) }
            MinionType.COLLECTOR -> ActivitySettings(collection = collectionSettings.load(config, context))
            MinionType.FISHING -> ActivitySettings(fishing = fishingSettings.load(config, context))
            MinionType.MINER, MinionType.WOODCUTTER, MinionType.FARMER -> ActivitySettings()
        }

    // An id that names no upgrade is dropped with a violation, as it could never be bought.
    private fun readAllowedUpgrades(config: Config, context: LoadContext): List<String> {
        val known = catalogs.upgradeIds()
        return config.getStrings("allowed-upgrades").filter { upgradeId ->
            upgradeId in known || context.unknown<String>(
                param = "allowed-upgrades",
                value = upgradeId,
                known = known
            ) != null
        }
    }

    // Resolves this type's `compactor-recipes:` ids; an unresolvable one is dropped, not fatal.
    private fun readCompactorRecipes(config: Config, context: LoadContext): List<CompactorRecipeDefinition> =
        config.getStrings("compactor-recipes").mapNotNull { recipeId ->
            catalogs.compactorRecipe(recipeId) ?: context.unknown(
                param = "compactor-recipes",
                value = recipeId,
                known = catalogs.compactorRecipeIds()
            )
        }

    private fun compileHolder(id: String, config: Config, context: LoadContext): Holder? {
        val effectConfigs = config.getSubsections("effects")
        if (effectConfigs.isEmpty()) {
            return null
        }

        val violations = context.violationContext

        return SimpleHolder(
            NamespacedKeyUtils.create(namespace = NAMESPACE, key = "type_$id"),
            Effects.compile(effectConfigs, violations.with("effects")),
            Conditions.compile(config.getSubsections("conditions"), violations.with("conditions"))
        )
    }

    private fun readSpawnItem(config: Config): SpawnItemSpec =
        SpawnItemSpec(
            itemLookup = config.getStringOrNull("spawn-item.item") ?: DEFAULT_SPAWN_ITEM,
            displayName = config.getString("spawn-item.display-name"),
            lore = config.getStrings("spawn-item.lore")
        )

    private fun readCrafting(config: Config, context: LoadContext): CraftingSpec? {
        if (!config.getBool("spawn-item.crafting.enabled")) {
            return null
        }

        val recipe = CraftingSpec.normalise(config.getStrings("spawn-item.crafting.recipe"))
        return if (recipe == null) {
            context.violation(
                param = "spawn-item.crafting.recipe",
                message = "a recipe needs between one and ${CraftingSpec.GRID_SIZE} entries, " +
                    "at least one of them an item"
            )
            null
        } else {
            CraftingSpec(
                recipe = recipe,
                shapeless = config.getBool("spawn-item.crafting.shapeless"),
                permission = config.getStringOrNull("spawn-item.crafting.permission")?.takeIf { it.isNotBlank() },
                giveAmount = (config.getIntOrNull("spawn-item.crafting.give-amount") ?: 1).coerceAtLeast(1)
            )
        }
    }

    private fun readEquipment(config: Config): MinionEquipment {
        val section = config.getSubsection("equipment")
        return MinionEquipment(
            helmet = section.getStringOrNull("helmet"),
            chestplate = section.getStringOrNull("chestplate"),
            leggings = section.getStringOrNull("leggings"),
            boots = section.getStringOrNull("boots"),
            hand = section.getStringOrNull("hand")
        )
    }

    // Keys are item ids, so a custom drop is as priceable as a vanilla one.
    private fun readSellPrices(config: Config, context: LoadContext): PriceList {
        val section = config.getSubsection("sell-prices")
        return PriceList(
            section.getKeys(false).mapNotNull { key ->
                val item = lookups.items.lookup(key)
                if (item == null) {
                    context.invalid<PriceList.Entry>(
                        param = "sell-prices",
                        value = key,
                        expected = "an item or custom item id"
                    )
                } else {
                    PriceList.Entry(
                        item = item,
                        price = section.getDouble(key),
                        vanillaMaterial = Material.matchMaterial(key)
                    )
                }
            }
        )
    }

    internal companion object {
        private const val AUTO_SELL = "auto_sell"
        private const val DEFAULT_SPAWN_ITEM = "ARMOR_STAND"
        private const val NAMESPACE = "ecominions"

        /** A blank or missing `id` means no model; an unknown `plugin` is reported and the stand is kept. */
        internal fun model(section: Config?, context: LoadContext): MinionModel? {
            val id = section?.getStringOrNull("id")?.takeIf { it.isNotBlank() } ?: return null
            val pluginName = section.getString("plugin")

            return MinionModel.Provider.entries
                .firstOrNull { it.configName.equals(pluginName, ignoreCase = true) }
                ?.let { provider ->
                    MinionModel(
                        provider = provider,
                        id = id,
                        idleAnimation = section.getStringOrNull("animations.idle")?.takeIf { it.isNotBlank() },
                        workingAnimation = section.getStringOrNull("animations.working")?.takeIf { it.isNotBlank() },
                        fullAnimation = section.getStringOrNull("animations.full")?.takeIf { it.isNotBlank() },
                        offlineAnimation = section.getStringOrNull("animations.offline")?.takeIf { it.isNotBlank() },
                        blockedAnimation = section.getStringOrNull("animations.blocked")?.takeIf { it.isNotBlank() }
                    )
                }
                ?: context.unknown(
                    param = "model.plugin",
                    value = pluginName,
                    known = MinionModel.Provider.entries.map { it.configName }
                )
        }

        internal fun floorOffset(raw: String?, type: MinionType, context: LoadContext): Int {
            val trimmed = raw?.run { trim().takeIf { it.isNotEmpty() } }
                ?: return MinionDefinition.defaultFloorOffset(type)
            return trimmed.toIntOrNull()
                ?: context.invalid<Int>(param = "placement.floor-offset", value = trimmed, expected = "a whole number")
                ?: MinionDefinition.defaultFloorOffset(type)
        }
    }
}
