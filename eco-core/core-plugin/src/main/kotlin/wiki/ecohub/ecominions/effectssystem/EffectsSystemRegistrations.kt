package wiki.ecohub.ecominions.effectssystem

import org.bukkit.entity.Entity
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.ecominions.compactor.model.CompactorRecipeDefinition
import wiki.ecohub.ecominions.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecominions.core.world.WorldSettings
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionHasFuel
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionHasUpgrade
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionIsType
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionLevelAbove
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionLevelBelow
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionOwnerOnline
import wiki.ecohub.ecominions.effectssystem.conditions.ConditionMinionStorageAbovePercent
import wiki.ecohub.ecominions.effectssystem.effects.EffectGiveMinionXp
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionCapacity
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionCompact
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionEfficiency
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionHeight
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionRadius
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionSellStorage
import wiki.ecohub.ecominions.effectssystem.effects.EffectMinionSpeed
import wiki.ecohub.ecominions.effectssystem.filters.FilterMinionTypes
import wiki.ecohub.ecominions.effectssystem.mutators.MutatorMinionAsDispatcher
import wiki.ecohub.ecominions.effectssystem.mutators.MutatorMinionLocationToTargetBlock
import wiki.ecohub.ecominions.effectssystem.mutators.MutatorMinionOwnerAsDispatcher
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerClickMinion
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerGroupMinionStatic
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionBreed
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionCatchFish
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionCollect
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionCollectItem
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionFeed
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionFuelExpire
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionFuelStart
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionKillMob
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionLevelUp
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionMineBlock
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionPickup
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionPlace
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionRegenBlock
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionSell
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionStorageFull
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionTick
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionUpgrade
import wiki.ecohub.ecominions.effectssystem.triggers.TriggerMinionWithdraw
import wiki.ecohub.ecominions.fuel.model.Fuel
import wiki.ecohub.ecominions.levelling.service.MinionXpService
import wiki.ecohub.ecominions.minions.integration.MinionDefinitionLoader
import wiki.ecohub.ecominions.minions.model.MinionBlock
import wiki.ecohub.ecominions.minions.model.MinionDefinition
import wiki.ecohub.ecominions.minions.service.Minion
import wiki.ecohub.ecominions.minions.service.MinionCompactService
import wiki.ecohub.ecominions.minions.service.SellService
import wiki.ecohub.ecominions.upgrades.model.Upgrade
import wiki.ecohub.rules.condition.Conditions
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.rules.filter.Filters
import wiki.ecohub.rules.mutator.Mutators
import wiki.ecohub.rules.trigger.Triggers

/**
 * Single owner of everything the plugin hands to the effects system.
 *
 * When effects, conditions or triggers are added they are registered here, not in
 * the plugin class.
 */
object EffectsSystemRegistrations {
    /** What the minion effects act through. */
    class EffectServices(
        val selling: SellService,
        val compacting: MinionCompactService,
        val xpService: MinionXpService
    )

    /**
     * `compactorRecipes` must load before `types`: [MinionDefinitionLoader] resolves
     * each type's `compactor-recipes:` list during `load()`, so a type parsed
     * before the catalog is populated silently gets none of them. This ordering
     * has to survive `/minions reload` too, not just first boot - reload calls
     * `clear()` on every category and reloads them in this order.
     *
     * `blocks` goes first for the same reason: a type's `target-blocks:` are
     * resolved against the block definitions while the type is being parsed.
     */
    fun configCategories(
        blocks: ConfigDrivenRegistry<MinionBlock>,
        types: ConfigDrivenRegistry<MinionDefinition>,
        upgrades: ConfigDrivenRegistry<Upgrade>,
        fuels: ConfigDrivenRegistry<Fuel>,
        compactorRecipes: ConfigDrivenRegistry<CompactorRecipeDefinition>
    ): List<NativeConfigCategory> = listOf(blocks, upgrades, fuels, compactorRecipes, types)

    /**
     * Every effects system component this plugin owns.
     *
     * Registered from one place so the plugin class stays wiring-only, and so
     * there is a single answer to "what does EcoMinions add to the effects system?".
     */
    fun registerAll(
        upgrades: ConfigDrivenRegistry<Upgrade>,
        worlds: WorldSettings,
        services: EffectServices,
        minionAt: (Entity) -> Minion?
    ) {
        UpgradePlaceholderProvider(upgrades::all).register()
        MinionHolders(upgrades::find).register(worlds)

        Effects.register(EffectMinionSpeed)
        Effects.register(EffectMinionEfficiency)
        Effects.register(EffectMinionRadius)
        Effects.register(EffectMinionHeight)
        Effects.register(EffectMinionCapacity)
        Effects.register(EffectMinionSellStorage(services.selling))
        Effects.register(EffectMinionCompact(services.compacting))
        Effects.register(EffectGiveMinionXp(services.xpService))

        Mutators.register(MutatorMinionOwnerAsDispatcher)
        Mutators.register(MutatorMinionLocationToTargetBlock)
        Mutators.register(MutatorMinionAsDispatcher(minionAt))

        Triggers.register(TriggerMinionMineBlock)
        Triggers.register(TriggerMinionStorageFull)
        Triggers.register(TriggerMinionRegenBlock)
        Triggers.register(TriggerMinionTick)
        Triggers.register(TriggerMinionCollectItem)
        Triggers.register(TriggerMinionFeed)
        Triggers.register(TriggerMinionBreed)
        Triggers.register(TriggerMinionKillMob)
        Triggers.register(TriggerMinionCatchFish)
        Triggers.register(TriggerGroupMinionStatic)
        Triggers.register(TriggerMinionPlace)
        Triggers.register(TriggerMinionPickup)
        Triggers.register(TriggerMinionUpgrade)
        Triggers.register(TriggerMinionFuelStart)
        Triggers.register(TriggerMinionFuelExpire)
        Triggers.register(TriggerMinionSell)
        Triggers.register(TriggerMinionLevelUp)
        Triggers.register(TriggerMinionCollect)
        Triggers.register(TriggerClickMinion)
        Triggers.register(TriggerMinionWithdraw)

        Filters.register(FilterMinionTypes(minionAt))

        Conditions.register(ConditionMinionLevelAbove)
        Conditions.register(ConditionMinionLevelBelow)
        Conditions.register(ConditionMinionIsType)
        Conditions.register(ConditionMinionHasUpgrade)
        Conditions.register(ConditionMinionStorageAbovePercent)
        Conditions.register(ConditionMinionHasFuel)
        Conditions.register(ConditionMinionOwnerOnline)
    }
}
