package wiki.ecohub.ecominions

import org.bukkit.Bukkit
import org.bukkit.entity.LivingEntity
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.ConfigYml
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecominions.api.EcoMinionsApi
import wiki.ecohub.ecominions.commands.CommandServices
import wiki.ecohub.ecominions.commands.minionsCommand
import wiki.ecohub.ecominions.compactor.integration.CompactorRecipeLoader
import wiki.ecohub.ecominions.compactor.service.CompactorService
import wiki.ecohub.ecominions.core.api.EcoMinionsServices
import wiki.ecohub.ecominions.core.api.MinionManagers
import wiki.ecohub.ecominions.core.config.SettingsHolder
import wiki.ecohub.ecominions.core.error.LoadReport
import wiki.ecohub.ecominions.core.event.BukkitEventDispatcher
import wiki.ecohub.ecominions.core.islands.IslandLimits
import wiki.ecohub.ecominions.core.islands.IslandMemberCache
import wiki.ecohub.ecominions.core.islands.IslandMemberListener
import wiki.ecohub.ecominions.core.islands.IslandMinionIndex
import wiki.ecohub.ecominions.core.islands.IslandMinionTracker
import wiki.ecohub.ecominions.core.islands.IslandProviderRegistrar
import wiki.ecohub.ecominions.core.islands.IslandRegistry
import wiki.ecohub.ecominions.core.islands.MinionAccess
import wiki.ecohub.ecominions.core.lifecycle.LateReference
import wiki.ecohub.ecominions.core.lifecycle.LifecycleManager
import wiki.ecohub.ecominions.core.persistence.MinionDataKeys
import wiki.ecohub.ecominions.core.persistence.MinionProfileStore
import wiki.ecohub.ecominions.core.placeholders.PlaceholderRegistrar
import wiki.ecohub.ecominions.core.placeholders.TemplateContext
import wiki.ecohub.ecominions.core.placeholders.TemplateRenderer
import wiki.ecohub.ecominions.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecominions.core.text.Messages
import wiki.ecohub.ecominions.core.world.EcoBlockLookup
import wiki.ecohub.ecominions.core.world.EcoItemLookup
import wiki.ecohub.ecominions.core.world.VanillaWorld
import wiki.ecohub.ecominions.core.world.WorldSettings
import wiki.ecohub.ecominions.effectssystem.EffectsSystemRegistrations
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.effectssystem.ownerPlayer
import wiki.ecohub.ecominions.effectssystem.triggers.dispatchMinionWithdraw
import wiki.ecohub.ecominions.fuel.integration.FuelLoader
import wiki.ecohub.ecominions.fuel.model.Fuel
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.fuel.service.FuelsApiService
import wiki.ecohub.ecominions.levelling.integration.LevellingPlaceholders
import wiki.ecohub.ecominions.levelling.service.MinionXpService
import wiki.ecohub.ecominions.minions.integration.DefinitionCatalogs
import wiki.ecohub.ecominions.minions.integration.DefinitionLookups
import wiki.ecohub.ecominions.minions.integration.MenuSettingsLoader
import wiki.ecohub.ecominions.minions.integration.MinionBlockLoader
import wiki.ecohub.ecominions.minions.integration.MinionBreedListener
import wiki.ecohub.ecominions.minions.integration.MinionCharts
import wiki.ecohub.ecominions.minions.integration.MinionChunkListener
import wiki.ecohub.ecominions.minions.integration.MinionCustomItems
import wiki.ecohub.ecominions.minions.integration.MinionDefinitionLoader
import wiki.ecohub.ecominions.minions.integration.MinionLimitsListener
import wiki.ecohub.ecominions.minions.integration.MinionOwnerListener
import wiki.ecohub.ecominions.minions.integration.MinionPickListener
import wiki.ecohub.ecominions.minions.integration.MinionPistonListener
import wiki.ecohub.ecominions.minions.integration.MinionPlaceholders
import wiki.ecohub.ecominions.minions.integration.MinionPlacementListener
import wiki.ecohub.ecominions.minions.integration.MinionRecipes
import wiki.ecohub.ecominions.minions.integration.MinionRenameListener
import wiki.ecohub.ecominions.minions.integration.MinionSettingsLoader
import wiki.ecohub.ecominions.minions.integration.MinionSlayerListener
import wiki.ecohub.ecominions.minions.integration.PaperMinionAttackListener
import wiki.ecohub.ecominions.minions.integration.PaperMinionPickListener
import wiki.ecohub.ecominions.minions.integration.SpigotMinionDamageListener
import wiki.ecohub.ecominions.minions.integration.VanillaBlockDefaults
import wiki.ecohub.ecominions.minions.integration.items.EcoItemsIntegrationService
import wiki.ecohub.ecominions.minions.integration.model.EcoModelProvider
import wiki.ecohub.ecominions.minions.integration.shop.ShopIntegrationService
import wiki.ecohub.ecominions.minions.model.MinionModel
import wiki.ecohub.ecominions.minions.service.BukkitWorkAreaEntities
import wiki.ecohub.ecominions.minions.service.ExperienceSink
import wiki.ecohub.ecominions.minions.service.FishingLootRoller
import wiki.ecohub.ecominions.minions.service.IslandMinionLimits
import wiki.ecohub.ecominions.minions.service.MiningTargetFinder
import wiki.ecohub.ecominions.minions.service.MinionActionsApiService
import wiki.ecohub.ecominions.minions.service.MinionActivityService
import wiki.ecohub.ecominions.minions.service.MinionBlockIndex
import wiki.ecohub.ecominions.minions.service.MinionCleanup
import wiki.ecohub.ecominions.minions.service.MinionCollectService
import wiki.ecohub.ecominions.minions.service.MinionCompactService
import wiki.ecohub.ecominions.minions.service.MinionDropTables
import wiki.ecohub.ecominions.minions.service.MinionFactory
import wiki.ecohub.ecominions.minions.service.MinionFuelService
import wiki.ecohub.ecominions.minions.service.MinionHydrationService
import wiki.ecohub.ecominions.minions.service.MinionIdentityService
import wiki.ecohub.ecominions.minions.service.MinionInput
import wiki.ecohub.ecominions.minions.service.MinionItemFactory
import wiki.ecohub.ecominions.minions.service.MinionItemService
import wiki.ecohub.ecominions.minions.service.MinionItemsApiService
import wiki.ecohub.ecominions.minions.service.MinionLimits
import wiki.ecohub.ecominions.minions.service.MinionLimitsApiService
import wiki.ecohub.ecominions.minions.service.MinionMiningLoop
import wiki.ecohub.ecominions.minions.service.MinionModels
import wiki.ecohub.ecominions.minions.service.MinionPlacementApiService
import wiki.ecohub.ecominions.minions.service.MinionProtection
import wiki.ecohub.ecominions.minions.service.MinionResolver
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.ecominions.minions.service.MinionSpawner
import wiki.ecohub.ecominions.minions.service.MinionStateRepository
import wiki.ecohub.ecominions.minions.service.MinionTicker
import wiki.ecohub.ecominions.minions.service.MinionUpgradeService
import wiki.ecohub.ecominions.minions.service.MinionsApiService
import wiki.ecohub.ecominions.minions.service.OfflineProgressService
import wiki.ecohub.ecominions.minions.service.OwnerCapsService
import wiki.ecohub.ecominions.minions.service.PlacedMinionRegistry
import wiki.ecohub.ecominions.minions.service.PlacementLimits
import wiki.ecohub.ecominions.minions.service.PlacementRules
import wiki.ecohub.ecominions.minions.service.PlacementService
import wiki.ecohub.ecominions.minions.service.RegenService
import wiki.ecohub.ecominions.minions.service.SeedingService
import wiki.ecohub.ecominions.minions.service.SellPricingService
import wiki.ecohub.ecominions.minions.service.SellService
import wiki.ecohub.ecominions.minions.service.TreeService
import wiki.ecohub.ecominions.minions.service.activity.ActivityServices
import wiki.ecohub.ecominions.minions.service.activity.ActivitySignals
import wiki.ecohub.ecominions.minions.service.activity.BlockActivity
import wiki.ecohub.ecominions.minions.service.activity.BreederActivity
import wiki.ecohub.ecominions.minions.service.activity.CollectionActivity
import wiki.ecohub.ecominions.minions.service.activity.FeederActivity
import wiki.ecohub.ecominions.minions.service.activity.FeederTargets
import wiki.ecohub.ecominions.minions.service.activity.FishingActivity
import wiki.ecohub.ecominions.minions.service.activity.MinionActivities
import wiki.ecohub.ecominions.minions.service.activity.SlayerActivity
import wiki.ecohub.ecominions.minions.service.activity.SlayerMobs
import wiki.ecohub.ecominions.minions.service.behaviour.FarmerBehaviour
import wiki.ecohub.ecominions.minions.service.behaviour.MinerBehaviour
import wiki.ecohub.ecominions.minions.service.behaviour.MinionBehaviours
import wiki.ecohub.ecominions.minions.service.behaviour.WoodcutterBehaviour
import wiki.ecohub.ecominions.minions.ui.FuelButton
import wiki.ecohub.ecominions.minions.ui.LimitButton
import wiki.ecohub.ecominions.minions.ui.MainMenu
import wiki.ecohub.ecominions.minions.ui.MenuChrome
import wiki.ecohub.ecominions.minions.ui.MenuViewers
import wiki.ecohub.ecominions.minions.ui.MinionAnimator
import wiki.ecohub.ecominions.minions.ui.MinionHologram
import wiki.ecohub.ecominions.minions.ui.MinionMenus
import wiki.ecohub.ecominions.minions.ui.MinionRenderLoop
import wiki.ecohub.ecominions.minions.ui.MinionStorageView
import wiki.ecohub.ecominions.minions.ui.ParticleEmitter
import wiki.ecohub.ecominions.minions.ui.PickupButton
import wiki.ecohub.ecominions.minions.ui.StorageButtons
import wiki.ecohub.ecominions.minions.ui.TypeSelectMenu
import wiki.ecohub.ecominions.upgrades.integration.UpgradeLoader
import wiki.ecohub.ecominions.upgrades.integration.UpgradeMenuSettingsLoader
import wiki.ecohub.ecominions.upgrades.integration.UpgradePlaceholders
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.ecominions.upgrades.service.UpgradeCatalogue
import wiki.ecohub.ecominions.upgrades.service.UpgradeService
import wiki.ecohub.ecominions.upgrades.service.UpgradesApiService
import wiki.ecohub.ecominions.upgrades.ui.CostSelectMenu
import wiki.ecohub.ecominions.upgrades.ui.UpgradeListMenu
import wiki.ecohub.ecominions.upgrades.ui.UpgradeMenu
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.item.Items
import wiki.ecohub.math.toNumeral
import wiki.ecohub.provider.content.ExternalModelService
import wiki.ecohub.provider.metrics.EcoMetricsChart
import wiki.ecohub.provider.protection.ExternalAntigriefService

/**
 * Composition root: the only class that constructs anything.
 *
 * Wiring only. If a decision about how minions behave appears below, it is in the
 * wrong file.
 */
class EcoMinionsPlugin : EcoPlugin() {

    // Core
    private val report = LoadReport().apply { quiet = true }
    private val events = BukkitEventDispatcher
    private val dataKeys = MinionDataKeys(this)
    private val profiles = MinionProfileStore(this)
    private val placeholderRegistrar = PlaceholderRegistrar(this)
    private val renderer = TemplateRenderer(placeholderRegistrar)
    private val messages = Messages(langYml, renderer)
    private val levellingPlaceholders = LevellingPlaceholders { langYml.getFormattedString("infinity") }
    private val worlds = WorldSettings(this)

    // Settings
    private val minionSettingsLoader = MinionSettingsLoader(configYml, logger::warning)
    private val menuSettingsLoader = MenuSettingsLoader(configYml)
    private val upgradeMenuSettingsLoader = UpgradeMenuSettingsLoader(configYml)
    private val minionSettings = SettingsHolder(minionSettingsLoader.load())
    private val sellPricingSettings = SettingsHolder(minionSettings.value.sellPricing)
    private val menuSettings = SettingsHolder(menuSettingsLoader.load())
    private val upgradeMenuSettings = SettingsHolder(upgradeMenuSettingsLoader.load())

    // Registries
    private val compactorRecipes = ConfigDrivenRegistry(
        id = "compactor_recipe",
        directory = "compactor-recipes",
        displayName = "compactor recipes",
        loader = CompactorRecipeLoader(),
        report = report
    )
    private val blockLookup = EcoBlockLookup()
    private val itemLookup = EcoItemLookup()
    private val blockDefinitions = ConfigDrivenRegistry(
        id = "minion_block",
        directory = "blocks",
        displayName = "block definitions",
        loader = MinionBlockLoader(blockLookup),
        report = report,
        onBeforeReload = { refreshSettings() }
    )
    private val vanillaBlocks = VanillaBlockDefaults(blockLookup)
    private val blockIndex = MinionBlockIndex({ blockDefinitions.all() }, vanillaBlocks)
    private val fuels = ConfigDrivenRegistry<Fuel>(
        id = "fuel",
        directory = "fuels",
        displayName = "fuels",
        loader = FuelLoader(),
        report = report
    )
    private val fuelService = FuelService(fuels)
    private val upgrades = ConfigDrivenRegistry<Upgrade>(
        id = "upgrade",
        directory = "upgrades",
        displayName = "upgrades",
        loader = UpgradeLoader(),
        report = report
    )
    private val minionTypes = ConfigDrivenRegistry(
        id = "minion_type",
        directory = "minions",
        displayName = "minion types",
        loader = MinionDefinitionLoader(
            lookups = DefinitionLookups(blockLookup, itemLookup),
            catalogs = DefinitionCatalogs(
                blockDefinition = blockIndex::forLookup,
                compactorRecipe = compactorRecipes::find,
                compactorRecipeIds = compactorRecipes::ids,
                upgradeIds = upgrades::ids,
                fuels = fuelService
            ),
            autoPricingEnabled = { minionSettings.value.sellPricing.autoFromEcoShop },
            hardSlotCap = { minionSettings.value.hardSlotCap }
        ),
        report = report
    )

    // Services
    private val lateMinions = LateReference<MinionService>()
    private val xpService: MinionXpService = MinionXpService(
        applyState = { minion, state -> lateMinions.get().updateState(minion, state) },
        onLevelChanged = { minion -> lateMinions.get().onLevelChanged(minion) },
        events = events,
        notifyLevelUp = { minion, level ->
            val message = messages.line(
                "messages.level-up",
                TemplateContext.from(
                    "minion_name" to minion.state.name,
                    "level" to level,
                    "level_numeral" to level.toNumeral()
                )
            )

            if (message.isNotBlank()) {
                minion.ownerPlayer()?.sendMessage(message)
            }
        }
    )
    private val triggerDispatch = MinionTriggerDispatch(xpService)
    private val upgradeService = UpgradeService(upgrades)
    private val compactorService = CompactorService()
    private val compactService = MinionCompactService(compactorService, events)
    private val repository = MinionStateRepository(dataKeys) { minionTypes.find(it) }
    private val minionFactory = MinionFactory()
    private val minionModels = MinionModels()
    private val itemFactory = MinionItemFactory(repository, renderer)
    private val playerLimits = PlacementLimits(minionSettings)
    private val shopIntegration = ShopIntegrationService(minionSettings)
    private val sellPricing = SellPricingService(sellPricingSettings) { shopIntegration.unitsFor(it) }
    private val sellService = SellService(sellPricing, shopIntegration, events, compactService::isInput)
    private val dropTables = MinionDropTables(
        resolve = VanillaWorld::drops,
        resolveItem = { id -> Items.lookup(id).getItem().takeIf { !Items.isEmpty(it) }?.clone() }
    )
    private val islandMemberCache = IslandMemberCache()
    private val protection = MinionProtection(builderOf = { minion ->
        minion.ownerPlayer() ?: minion.takeIf { minionSettings.value.activeWhileMemberOnline }
            ?.let { islandMemberCache.membersOf(it.uuid).firstNotNullOfOrNull(Bukkit::getPlayer) }
    })
    private val seedingService = SeedingService(protection::allows)
    private val regenService = RegenService(minionSettings, triggerDispatch, events)
    private val behaviours = MinionBehaviours(
        miner = MinerBehaviour(regenService, seedingService),
        woodcutter = WoodcutterBehaviour(TreeService(), protection::allows),
        farmer = FarmerBehaviour(regenService, seedingService)
    )
    private val miningTargets = MiningTargetFinder(protection::allows)
    private val experienceSink = ExperienceSink(minionSettings, VanillaWorld::spawnXpOrb)
    private val activityServices = ActivityServices(triggerDispatch, events, experienceSink)
    private val blockActivity = BlockActivity(
        miningTargets, blockIndex, regenService, behaviours, activityServices, dropTables
    )
    private val workAreaEntities = BukkitWorkAreaEntities()
    private val islandRegistry = IslandRegistry(logger::warning)
    private val islandProviders = IslandProviderRegistrar(this, islandRegistry) {
        minionSettings.value.islandPrivileges
    }
    private val collectionActivity = CollectionActivity(
        workAreaEntities, activityServices,
        { item -> item.itemMeta?.run { repository.isMinion(persistentDataContainer) } == true },
        canWork = protection::allows
    )
    private val slayerActivity = SlayerActivity(
        mobs = SlayerMobs(
            entities = workAreaEntities,
            spawner = { mob, location -> mob.spawn(location) as? LivingEntity },
            spawnedByKey = dataKeys.spawnedBy,
            canWork = protection::allows
        ),
        services = activityServices
    )
    private val minionFuelService = MinionFuelService(fuelService, repository, triggerDispatch, events)
    private val minionInput = MinionInput(fuelService, repository::save, events)
    private val activitySignals = ActivitySignals(events, triggerDispatch)
    private val feederActivity = FeederActivity(
        targets = FeederTargets(
            entities = workAreaEntities,
            fuels = fuelService,
            minionOf = { lateMinions.get().live.getByEntity(it) },
            isActive = { lateMinions.get().isActive(it) },
            islandAt = { location ->
                if (minionSettings.value.islandPrivileges) islandRegistry.islandAt(location) else null
            },
            takesInput = minionInput::takesInput
        ),
        fuels = fuelService,
        fuelService = minionFuelService,
        storageSaved = { repository.save(it) },
        signals = activitySignals,
        canWork = protection::allows
    )
    private val breederActivity = BreederActivity(
        entities = workAreaEntities,
        storageSaved = { repository.save(it) },
        spawnedByKey = dataKeys.spawnedBy,
        signals = activitySignals,
        canWork = protection::allows
    )
    private val ecoItemsIntegration = EcoItemsIntegrationService()
    private val fishingActivity = FishingActivity(
        FishingLootRoller(ecoItemsIntegration, VanillaWorld::fishingLoot),
        activityServices,
        canWork = protection::allows
    )
    private val activities = MinionActivities(
        blockActivity, collectionActivity, slayerActivity, fishingActivity, feederActivity, breederActivity
    )
    private val offlineProgress = OfflineProgressService(
        minionSettings, fuelService, triggerDispatch, events, experienceSink, activities::get
    )
    private val ticker = MinionTicker(
        worlds, fuelService, triggerDispatch, events, MinionTicker.TypeWork(activities::get, minionInput::takesInput)
    )
    private val placedMinions = PlacedMinionRegistry(
        read = profiles::placedMinions,
        write = profiles::writePlacedMinions
    )
    private val islandIndex = IslandMinionIndex(
        readMinions = profiles::islandMinions,
        writeMinions = profiles::writeIslandMinions,
        readLimits = profiles::islandLimits,
        writeLimits = profiles::writeIslandLimits
    )
    private val islandLimits = IslandLimits(minionSettings, islandIndex) { Bukkit.getPlayer(it) }
    private val minionLimits = MinionLimits(
        minionSettings, placedMinions, minionTypes::find,
        OwnerCapsService(
            minionSettings, minionTypes::all, { Bukkit.getPlayer(it) },
            readCaps = profiles::limitCaps,
            writeCaps = profiles::writeLimitCaps
        ),
        playerLimits,
        IslandMinionLimits(minionSettings, islandIndex, islandLimits, islandRegistry::islandAt)
    )
    private val activityService: MinionActivityService = MinionActivityService(
        repository, offlineProgress, minionSettings,
        { Bukkit.getPlayer(it) != null },
        { islandMemberCache.membersOf(it.uuid) },
        { minionLimits.breachOf(it) }
    )
    private val islandTracker = IslandMinionTracker(islandRegistry, islandIndex, islandMemberCache)
    private val minionService = MinionService(
        minionTypes, placedMinions, repository, activityService, this,
        MinionService.Hooks(
            onRegister = { minion ->
                minionModels.attach(minion)
                islandTracker.register(minion)
                activityService.noteLoaded(minion)
            },
            onRetire = islandTracker::retire,
            onPlacedChanged = minionLimits::invalidate
        )
    ).also(lateMinions::bind)
    private val hydration = MinionHydrationService(
        minionService, minionFactory, repository, activityService, events, this
    )
    private val minionAccess = MinionAccess(islandRegistry, minionSettings)
    private val placementService = PlacementService(
        minionService,
        MinionSpawner(minionService, minionFactory, repository, itemFactory, minionSettings),
        PlacementRules(
            worlds, minionLimits, minionAccess, islandRegistry, minionSettings, ExternalAntigriefService::canPlaceBlock
        ),
        MinionCleanup(minionSettings), triggerDispatch, events
    )
    private val purchases = MinionUpgradeService(minionService, triggerDispatch, events)
    private val minionItems = MinionItemService(itemFactory, events)
    private val collector = MinionCollectService(repository, events, ::dispatchMinionWithdraw)
    private val identity = MinionIdentityService(minionService, events) { Bukkit.getOfflinePlayer(it) }

    private val placeholderSources by lazy {
        val minionPlaceholders = MinionPlaceholders(minionService, fuelService, minionLimits, messages)
        listOf(minionPlaceholders, UpgradePlaceholders(), levellingPlaceholders)
    }
    private val charts = MinionCharts(minionService.live::all, minionSettings) {
        islandRegistry.providers().map { it.id }
    }

    // Presentation
    private val chrome by lazy { MenuChrome(messages) }
    private val costSelectMenu by lazy { CostSelectMenu(upgradeMenuSettings, messages, chrome, purchases, events) }
    private val upgradeMenu by lazy {
        UpgradeMenu(upgradeMenuSettings, chrome, upgradeService, purchases, costSelectMenu, events)
    }
    private val upgradeListMenu by lazy {
        UpgradeListMenu(upgradeMenuSettings, messages, chrome, upgradeService, upgradeMenu, events)
    }
    private val menuViewers by lazy { MenuViewers { menu, player -> player.runOwned(this) { menu.refresh(player) } } }
    private val mainMenu by lazy {
        MainMenu(
            menuSettings, chrome,
            MainMenu.Buttons(
                StorageButtons(messages, chrome, MinionStorageView(messages), collector, minionInput, fuelService),
                FuelButton(messages, chrome, fuelService, minionFuelService),
                PickupButton(chrome, placementService),
                LimitButton(chrome, minionLimits),
                upgradeListMenu
            ),
            menuViewers, events
        )
    }
    private val typeSelectMenu by lazy {
        TypeSelectMenu(menuSettings, messages, chrome, minionService, itemFactory, minionItems)
    }

    // API
    private val api by lazy {
        val resolver = MinionResolver(minionService)
        EcoMinionsServices(
            MinionManagers(
                MinionsApiService(minionService, activityService, repository, resolver),
                MinionLimitsApiService(minionService, islandLimits, minionLimits, resolver),
                MinionItemsApiService(itemFactory, minionItems, resolver),
                MinionPlacementApiService(minionService, placementService, itemFactory, minionAccess, resolver),
                MinionActionsApiService(xpService, compactService, sellService, collector, identity, resolver)
            ),
            UpgradesApiService(upgradeService, UpgradeCatalogue(upgradeService, minionService), purchases, resolver),
            FuelsApiService(fuelService, minionFuelService, resolver),
            MinionMenus(mainMenu, upgradeListMenu, typeSelectMenu, resolver, this),
            islandRegistry
        )
    }

    // Lifecycle
    private val placementListener by lazy {
        MinionPlacementListener(minionService, placementService, itemFactory, mainMenu, messages, minionAccess)
    }
    private val customItems = MinionCustomItems(this, minionService, itemFactory)
    private val recipes by lazy { MinionRecipes(this, minionService, itemFactory) }
    private val lifecycle by lazy {
        LifecycleManager(
            this,
            listOf(
                MinionMiningLoop(minionService, ticker, activityService, this),
                MinionRenderLoop(
                    minionService, MinionAnimator(minionModels),
                    MinionHologram(messages, minionSettings, activityService),
                    ParticleEmitter(), activityService, this
                ),
                menuViewers, minionLimits
            )
        )
    }

    /** Keeps keys the default config lacks, as `limits.per-type.types` can list any minion type. */
    override fun createConfigYml(): ConfigYml = ConfigYml(this, false)

    override fun loadConfigCategories(): List<NativeConfigCategory> =
        EffectsSystemRegistrations.configCategories(blockDefinitions, minionTypes, upgrades, fuels, compactorRecipes)

    override fun handleLoad() {
        islandProviders.prepare()
    }

    /** Menus form a cycle, so their navigation is wired here rather than injected. */
    override fun handleEnable() {
        islandProviders.registerAll()
        MinionModel.Provider.entries
            .filter { ExternalModelService.getProvider(it.configName) != null }
            .forEach { minionModels.register(EcoModelProvider(it)) }
        EffectsSystemRegistrations.registerAll(
            upgrades,
            worlds,
            EffectsSystemRegistrations.EffectServices(sellService, compactService, xpService),
            minionService.live::getByEntity
        )
        shopIntegration.init()
        ecoItemsIntegration.init()
        upgradeListMenu.onBack = { player, minion -> mainMenu.open(player, minion) }
        upgradeMenu.onBack = { player, minion -> upgradeListMenu.open(player, minion) }
        costSelectMenu.onResult = upgradeMenu::finishPurchase
        placeholderRegistrar.registerAll(placeholderSources)
        Bukkit.getServicesManager().register(EcoMinionsApi::class.java, api, this, ServicePriority.Normal)

        customItems.registerAll()
        recipes.registerAll()
        lifecycle.start()
    }

    override fun handleReload() {
        blockIndex.invalidate()
        refreshSettings()
        placeholderRegistrar.registerAll(placeholderSources)
        dropTables.clear()

        customItems.registerAll()
        recipes.registerAll()
        minionLimits.invalidateAll()
        minionService.refreshAll()
        hydration.hydrateLoadedWorlds()
        lifecycle.restart()

        if (!report.quiet) {
            logger.info(report.summary())
        }
        report.reset()
    }

    override fun handleAfterLoad() {
        report.quiet = false
    }

    override fun handleDisable() {
        lifecycle.stop()
        hydration.shutdownAll()
    }

    override fun loadListeners(): List<Listener> = listOfNotNull(
        placementListener,
        MinionRenameListener(minionService, identity, minionAccess, minionSettings, messages),
        PaperMinionAttackListener(minionService, placementListener).takeIf { PaperMinionAttackListener.isSupported },
        SpigotMinionDamageListener(minionService, minionSettings).takeIf { SpigotMinionDamageListener.isNeeded },
        MinionPickListener(minionService),
        if (PaperMinionPickListener.isSupported) PaperMinionPickListener(minionService) else null,
        MinionChunkListener(hydration),
        MinionSlayerListener(slayerActivity, minionService),
        MinionBreedListener(minionService, experienceSink, dataKeys.bredBy),
        MinionPistonListener(minionService),
        MinionOwnerListener(minionService, activityService, this),
        MinionLimitsListener(minionLimits),
        IslandMemberListener(minionService, activityService, islandRegistry, islandIndex, minionSettings, this)
    ) + MinionSlayerListener.trackingListener(slayerActivity, minionService)

    override fun loadPluginCommands(): List<EcoCommand> = listOf(
        minionsCommand(CommandServices(typeSelectMenu, minionService, minionItems, placementService, messages)) {
            minionTypes.values().size
        }
    )

    override fun getCustomCharts(): List<EcoMetricsChart> = listOf(
        EcoMetricsChart.SingleLine("total_minion_types") { minionTypes.values().size },
        EcoMetricsChart.SingleLine("total_upgrades") { upgrades.values().size },
        EcoMetricsChart.SingleLine("total_fuels") { fuels.values().size },
        EcoMetricsChart.SingleLine("total_compactor_recipes") { compactorRecipes.values().size }
    ) + charts.all()

    private fun refreshSettings() {
        minionSettings.update(minionSettingsLoader.load())
        sellPricingSettings.update(minionSettings.value.sellPricing)
        menuSettings.update(menuSettingsLoader.load())
        upgradeMenuSettings.update(upgradeMenuSettingsLoader.load())
    }
}
