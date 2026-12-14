package com.exanthiax.ecominions

import com.exanthiax.ecominions.api.EcoMinionsApi
import com.exanthiax.ecominions.commands.CommandServices
import com.exanthiax.ecominions.commands.minionsCommand
import com.exanthiax.ecominions.compactor.integration.CompactorRecipeLoader
import com.exanthiax.ecominions.compactor.service.CompactorService
import com.exanthiax.ecominions.core.api.EcoMinionsServices
import com.exanthiax.ecominions.core.api.MinionManagers
import com.exanthiax.ecominions.core.config.SettingsHolder
import com.exanthiax.ecominions.core.error.LoadReport
import com.exanthiax.ecominions.core.event.BukkitEventDispatcher
import com.exanthiax.ecominions.core.islands.IslandLimits
import com.exanthiax.ecominions.core.islands.IslandMemberCache
import com.exanthiax.ecominions.core.islands.IslandMemberListener
import com.exanthiax.ecominions.core.islands.IslandMinionIndex
import com.exanthiax.ecominions.core.islands.IslandMinionTracker
import com.exanthiax.ecominions.core.islands.IslandProviderRegistrar
import com.exanthiax.ecominions.core.islands.IslandRegistry
import com.exanthiax.ecominions.core.islands.MinionAccess
import com.exanthiax.ecominions.core.lifecycle.LifecycleManager
import com.exanthiax.ecominions.core.persistence.MinionDataKeys
import com.exanthiax.ecominions.core.persistence.MinionProfileStore
import com.exanthiax.ecominions.core.placeholders.PlaceholderRegistrar
import com.exanthiax.ecominions.core.placeholders.TemplateContext
import com.exanthiax.ecominions.core.placeholders.TemplateRenderer
import com.exanthiax.ecominions.core.registry.ConfigDrivenRegistry
import com.exanthiax.ecominions.core.text.Messages
import com.exanthiax.ecominions.core.world.EcoBlockLookup
import com.exanthiax.ecominions.core.world.EcoItemLookup
import com.exanthiax.ecominions.core.world.VanillaWorld
import com.exanthiax.ecominions.core.world.WorldSettings
import com.exanthiax.ecominions.fuel.integration.FuelLoader
import com.exanthiax.ecominions.fuel.model.Fuel
import com.exanthiax.ecominions.fuel.service.FuelService
import com.exanthiax.ecominions.fuel.service.FuelsApiService
import com.exanthiax.ecominions.levelling.integration.LevellingLoader
import com.exanthiax.ecominions.levelling.integration.LevellingPlaceholders
import com.exanthiax.ecominions.levelling.service.MinionXpService
import com.exanthiax.ecominions.libreforge.LibreforgeRegistrations
import com.exanthiax.ecominions.libreforge.MinionTriggerDispatch
import com.exanthiax.ecominions.libreforge.ownerPlayer
import com.exanthiax.ecominions.libreforge.triggers.dispatchMinionWithdraw
import com.exanthiax.ecominions.minions.integration.MenuSettingsLoader
import com.exanthiax.ecominions.minions.integration.MinionBlockLoader
import com.exanthiax.ecominions.minions.integration.MinionBreedListener
import com.exanthiax.ecominions.minions.integration.MinionChunkListener
import com.exanthiax.ecominions.minions.integration.MinionCustomItems
import com.exanthiax.ecominions.minions.integration.MinionDefinitionLoader
import com.exanthiax.ecominions.minions.integration.MinionLimitsListener
import com.exanthiax.ecominions.minions.integration.MinionOwnerListener
import com.exanthiax.ecominions.minions.integration.MinionPickListener
import com.exanthiax.ecominions.minions.integration.MinionPistonListener
import com.exanthiax.ecominions.minions.integration.MinionPlaceholders
import com.exanthiax.ecominions.minions.integration.MinionPlacementListener
import com.exanthiax.ecominions.minions.integration.MinionRecipes
import com.exanthiax.ecominions.minions.integration.MinionRenameListener
import com.exanthiax.ecominions.minions.integration.MinionSettingsLoader
import com.exanthiax.ecominions.minions.integration.MinionSlayerListener
import com.exanthiax.ecominions.minions.integration.PaperMinionAttackListener
import com.exanthiax.ecominions.minions.integration.PaperMinionPickListener
import com.exanthiax.ecominions.minions.integration.ParticleSettingsLoader
import com.exanthiax.ecominions.minions.integration.VanillaBlockDefaults
import com.exanthiax.ecominions.minions.integration.items.EcoItemsIntegrationService
import com.exanthiax.ecominions.minions.integration.model.EcoModelProvider
import com.exanthiax.ecominions.minions.integration.shop.ShopIntegrationService
import com.exanthiax.ecominions.minions.model.MinionModel
import com.exanthiax.ecominions.minions.service.BukkitWorkAreaEntities
import com.exanthiax.ecominions.minions.service.ExperienceSink
import com.exanthiax.ecominions.minions.service.FishingLootRoller
import com.exanthiax.ecominions.minions.service.MiningTargetFinder
import com.exanthiax.ecominions.minions.service.MinionActionsApiService
import com.exanthiax.ecominions.minions.service.MinionActivityService
import com.exanthiax.ecominions.minions.service.MinionBlockIndex
import com.exanthiax.ecominions.minions.service.MinionCollectService
import com.exanthiax.ecominions.minions.service.MinionCompactService
import com.exanthiax.ecominions.minions.service.MinionDropTables
import com.exanthiax.ecominions.minions.service.MinionFactory
import com.exanthiax.ecominions.minions.service.MinionFuelService
import com.exanthiax.ecominions.minions.service.MinionIdentityService
import com.exanthiax.ecominions.minions.service.MinionInput
import com.exanthiax.ecominions.minions.service.MinionItemFactory
import com.exanthiax.ecominions.minions.service.MinionItemService
import com.exanthiax.ecominions.minions.service.MinionItemsApiService
import com.exanthiax.ecominions.minions.service.MinionLimits
import com.exanthiax.ecominions.minions.service.MinionLimitsApiService
import com.exanthiax.ecominions.minions.service.MinionMiningLoop
import com.exanthiax.ecominions.minions.service.MinionModels
import com.exanthiax.ecominions.minions.service.MinionPlacementApiService
import com.exanthiax.ecominions.minions.service.MinionProtection
import com.exanthiax.ecominions.minions.service.MinionResolver
import com.exanthiax.ecominions.minions.service.MinionService
import com.exanthiax.ecominions.minions.service.MinionStateRepository
import com.exanthiax.ecominions.minions.service.MinionTicker
import com.exanthiax.ecominions.minions.service.MinionUpgradeService
import com.exanthiax.ecominions.minions.service.MinionsApiService
import com.exanthiax.ecominions.minions.service.OfflineProgressService
import com.exanthiax.ecominions.minions.service.PlacedMinionRegistry
import com.exanthiax.ecominions.minions.service.PlacementLimits
import com.exanthiax.ecominions.minions.service.PlacementService
import com.exanthiax.ecominions.minions.service.RegenService
import com.exanthiax.ecominions.minions.service.SeedingService
import com.exanthiax.ecominions.minions.service.SellPricingService
import com.exanthiax.ecominions.minions.service.SellService
import com.exanthiax.ecominions.minions.service.TreeService
import com.exanthiax.ecominions.minions.service.activity.ActivitySignals
import com.exanthiax.ecominions.minions.service.activity.BlockActivity
import com.exanthiax.ecominions.minions.service.activity.BreederActivity
import com.exanthiax.ecominions.minions.service.activity.CollectionActivity
import com.exanthiax.ecominions.minions.service.activity.FeederActivity
import com.exanthiax.ecominions.minions.service.activity.FeederTargets
import com.exanthiax.ecominions.minions.service.activity.FishingActivity
import com.exanthiax.ecominions.minions.service.activity.MinionActivities
import com.exanthiax.ecominions.minions.service.activity.SlayerActivity
import com.exanthiax.ecominions.minions.service.behaviour.FarmerBehaviour
import com.exanthiax.ecominions.minions.service.behaviour.MinerBehaviour
import com.exanthiax.ecominions.minions.service.behaviour.MinionBehaviours
import com.exanthiax.ecominions.minions.service.behaviour.WoodcutterBehaviour
import com.exanthiax.ecominions.minions.ui.FuelButton
import com.exanthiax.ecominions.minions.ui.MainMenu
import com.exanthiax.ecominions.minions.ui.MenuChrome
import com.exanthiax.ecominions.minions.ui.MenuViewers
import com.exanthiax.ecominions.minions.ui.MinionAnimator
import com.exanthiax.ecominions.minions.ui.MinionHologram
import com.exanthiax.ecominions.minions.ui.MinionMenus
import com.exanthiax.ecominions.minions.ui.MinionRenderLoop
import com.exanthiax.ecominions.minions.ui.MinionStorageView
import com.exanthiax.ecominions.minions.ui.ParticleEmitter
import com.exanthiax.ecominions.minions.ui.StorageButtons
import com.exanthiax.ecominions.minions.ui.TypeSelectMenu
import com.exanthiax.ecominions.upgrades.integration.UpgradeLoader
import com.exanthiax.ecominions.upgrades.integration.UpgradeMenuSettingsLoader
import com.exanthiax.ecominions.upgrades.integration.UpgradePlaceholders
import com.exanthiax.ecominions.upgrades.model.Upgrade
import com.exanthiax.ecominions.upgrades.service.UpgradeCatalogue
import com.exanthiax.ecominions.upgrades.service.UpgradeService
import com.exanthiax.ecominions.upgrades.service.UpgradesApiService
import com.exanthiax.ecominions.upgrades.ui.CostSelectMenu
import com.exanthiax.ecominions.upgrades.ui.UpgradeListMenu
import com.exanthiax.ecominions.upgrades.ui.UpgradeMenu
import org.bukkit.Bukkit
import org.bukkit.entity.LivingEntity
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.item.Items
import wiki.ecohub.math.toNumeral
import wiki.ecohub.provider.content.ExternalModelService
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
    private val minionTypes = ConfigDrivenRegistry(
        id = "minion_type",
        directory = "minions",
        displayName = "minion types",
        loader = MinionDefinitionLoader(
            blocks = blockLookup,
            blockDefinition = blockIndex::forLookup,
            items = itemLookup,
            particles = ParticleSettingsLoader(),
            levelling = LevellingLoader(),
            autoPricingEnabled = { minionSettings.value.sellPricing.autoFromEcoShop },
            hardSlotCap = { minionSettings.value.hardSlotCap },
            compactorRecipe = compactorRecipes::find,
            compactorRecipeIds = compactorRecipes::ids,
            upgradeIds = { upgrades.ids() },
            fuels = fuelService
        ),
        report = report
    )
    private val upgrades = ConfigDrivenRegistry<Upgrade>(
        id = "upgrade",
        directory = "upgrades",
        displayName = "upgrades",
        loader = UpgradeLoader(),
        report = report
    )

    // Services
    private val xpService: MinionXpService = MinionXpService(
        applyState = { minion, state -> minionService.updateState(minion, state) },
        onLevelChanged = { minion -> minionService.onLevelChanged(minion) },
        events = events,
        notifyLevelUp = { minion, level ->
            val message = messages.line(
                "messages.level-up",
                TemplateContext.of(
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
    private val limits = PlacementLimits(minionSettings)
    private val shopIntegration = ShopIntegrationService(minionSettings)
    private val sellPricingSettings = SettingsHolder(minionSettings.value.sellPricing)
    private val sellPricing = SellPricingService(sellPricingSettings) { shopIntegration.unitsFor(it) }
    private val sellService = SellService(sellPricing, shopIntegration, events, compactService::isInput)
    private val dropTables = MinionDropTables(
        resolve = VanillaWorld::drops,
        resolveItem = { id -> Items.lookup(id).getItem().takeIf { !Items.isEmpty(it) }?.clone() }
    )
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
    private val blockActivity = BlockActivity(
        miningTargets, blockIndex, regenService, behaviours, triggerDispatch, events, dropTables, experienceSink
    )
    private val workAreaEntities = BukkitWorkAreaEntities()
    private val islandRegistry = IslandRegistry(logger::warning)
    private val islandProviders = IslandProviderRegistrar(this, islandRegistry) {
        minionSettings.value.islandPrivileges
    }
    private val collectionActivity = CollectionActivity(
        workAreaEntities, triggerDispatch, events, experienceSink,
        { item -> item.itemMeta?.run { repository.isMinion(persistentDataContainer) } == true },
        canWork = protection::allows
    )
    private val slayerActivity = SlayerActivity(
        entities = workAreaEntities,
        spawner = { mob, location -> mob.spawn(location) as? LivingEntity },
        dispatch = triggerDispatch,
        events = events,
        experience = experienceSink,
        spawnedByKey = dataKeys.spawnedBy,
        canWork = protection::allows
    )
    private val minionFuelService = MinionFuelService(fuelService, repository, triggerDispatch, events)
    private val minionInput = MinionInput(fuelService, repository::save, events)
    private val activitySignals = ActivitySignals(events, triggerDispatch)
    private val feederActivity = FeederActivity(
        targets = FeederTargets(
            entities = workAreaEntities,
            fuels = fuelService,
            minionOf = { minionService.getByEntity(it) },
            isActive = { minionService.isActive(it) },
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
        triggerDispatch, events, experienceSink,
        canWork = protection::allows
    )
    private val activities = MinionActivities(
        blockActivity, collectionActivity, slayerActivity, fishingActivity, feederActivity, breederActivity
    )
    private val offlineProgress = OfflineProgressService(
        minionSettings, fuelService, triggerDispatch, events, experienceSink, activities::get
    )
    private val ticker = MinionTicker(
        worlds, fuelService, triggerDispatch, events, activities::get, takesInput = minionInput::takesInput
    )
    private val activityService: MinionActivityService = MinionActivityService(
        repository, offlineProgress, minionSettings,
        { Bukkit.getPlayer(it) != null },
        { islandMemberCache.membersOf(it.uuid) },
        { minionLimits.breachOf(it) }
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
    private val islandMemberCache = IslandMemberCache()
    private val islandTracker = IslandMinionTracker(islandRegistry, islandIndex, islandMemberCache)
    private val minionService: MinionService = MinionService(
        minionTypes, minionFactory, repository,
        limits, activityService, minionSettings, events, this, placedMinions,
        onRegister = { minion ->
            minionModels.attach(minion)
            islandTracker.register(minion)
            activityService.noteLoaded(minion)
        },
        onRetire = islandTracker::retire,
        onPlacedChanged = { minionLimits.invalidate(it) }
    )
    private val minionAccess = MinionAccess(islandRegistry, minionSettings)
    private val islandLimits = IslandLimits(minionSettings, islandIndex) { Bukkit.getPlayer(it) }
    private val minionLimits = MinionLimits(
        minionSettings, placedMinions, minionTypes::find, minionTypes::all,
        islandIndex, islandLimits, islandRegistry::islandAt, { Bukkit.getPlayer(it) },
        readCaps = profiles::limitCaps,
        writeCaps = profiles::writeLimitCaps
    )
    private val placementService = PlacementService(
        minionService, minionFactory, itemFactory, repository, minionLimits, worlds, minionSettings,
        triggerDispatch, events, minionAccess, islandRegistry, ExternalAntigriefService::canPlaceBlock
    )
    private val purchases = MinionUpgradeService(minionService, triggerDispatch, events)
    private val minionItems = MinionItemService(itemFactory, events)
    private val collector = MinionCollectService(repository, events, ::dispatchMinionWithdraw)
    private val identity = MinionIdentityService(minionService, events) { Bukkit.getOfflinePlayer(it) }

    // Presentation
    private val chrome by lazy { MenuChrome(messages) }
    private val costSelectMenu by lazy { CostSelectMenu(upgradeMenuSettings, messages, chrome, purchases, events) }
    private val upgradeMenu by lazy {
        UpgradeMenu(upgradeMenuSettings, messages, chrome, upgradeService, purchases, costSelectMenu, events)
    }
    private val upgradeListMenu by lazy {
        UpgradeListMenu(upgradeMenuSettings, messages, chrome, upgradeService, upgradeMenu, events)
    }
    private val menuViewers by lazy { MenuViewers { menu, player -> player.runOwned(this) { menu.refresh(player) } } }
    private val mainMenu by lazy {
        MinionStorageView(messages).let { storageView ->
            MainMenu(
                menuSettings, messages, chrome, storageView,
                StorageButtons(messages, chrome, storageView, collector, minionInput, fuelService),
                FuelButton(messages, chrome, fuelService, minionFuelService),
                placementService, upgradeListMenu, menuViewers, events, minionLimits
            )
        }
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
                    ParticleEmitter(), minionSettings, activityService, this
                ),
                menuViewers, minionLimits
            )
        )
    }

    override fun loadConfigCategories(): List<NativeConfigCategory> =
        LibreforgeRegistrations.configCategories(blockDefinitions, minionTypes, upgrades, fuels, compactorRecipes)

    override fun handleLoad() {
        islandProviders.prepare()
    }

    override fun handleEnable() {
        islandProviders.registerAll()
        MinionModel.Provider.entries
            .filter { ExternalModelService.getProvider(it.configName) != null }
            .forEach { minionModels.register(EcoModelProvider(it)) }
        LibreforgeRegistrations.registerAll(
            upgrades,
            worlds,
            sellService,
            compactService,
            xpService,
            minionService::getByEntity
        )
        shopIntegration.init()
        ecoItemsIntegration.init()
        wireMenuNavigation()
        registerPlaceholders()
        registerApi()

        customItems.registerAll()
        recipes.registerAll()
        lifecycle.start()
    }

    override fun handleReload() {
        blockIndex.invalidate()
        refreshSettings()
        registerPlaceholders()
        dropTables.clear()

        customItems.registerAll()
        recipes.registerAll()
        minionLimits.invalidateAll()
        minionService.refreshAll()
        minionService.hydrateLoadedWorlds()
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
        minionService.shutdownAll()
    }

    override fun loadListeners(): List<Listener> = listOfNotNull(
        placementListener,
        MinionRenameListener(minionService, identity, minionAccess, minionSettings, messages),
        PaperMinionAttackListener(minionService, placementListener).takeIf { PaperMinionAttackListener.isSupported },
        MinionPickListener(minionService),
        if (PaperMinionPickListener.isSupported) PaperMinionPickListener(minionService) else null,
        MinionChunkListener(minionService),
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

    // Menus form a cycle, so navigation is wired here rather than injected.
    private fun wireMenuNavigation() {
        upgradeListMenu.onBack = { player, minion -> mainMenu.open(player, minion) }
        upgradeMenu.onBack = { player, minion -> upgradeListMenu.open(player, minion) }
        costSelectMenu.onResult = upgradeMenu::finishPurchase
    }

    private fun registerPlaceholders() {
        placeholderRegistrar.registerAll(
            listOf(
                MinionPlaceholders(minionService, fuelService, minionLimits, messages),
                UpgradePlaceholders(),
                levellingPlaceholders
            )
        )
    }

    private fun registerApi() {
        Bukkit.getServicesManager().register(
            EcoMinionsApi::class.java,
            api,
            this,
            ServicePriority.Normal
        )
    }

    private fun refreshSettings() {
        minionSettings.update(minionSettingsLoader.load())
        sellPricingSettings.update(minionSettings.value.sellPricing)
        menuSettings.update(menuSettingsLoader.load())
        upgradeMenuSettings.update(upgradeMenuSettingsLoader.load())
    }
}
