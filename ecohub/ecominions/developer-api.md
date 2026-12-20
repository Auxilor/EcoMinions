---
title: "Developer API"
sidebar_position: 10
---

EcoMinions has a Kotlin and Java API for other plugins: read and change minions, upgrades and fuel, open the minion menus, add island plugins, and listen to events. Add `EcoMinions` to `depend` or `softdepend` in your `plugin.yml`.

## Getting the API

The API is registered with Bukkit's services manager when EcoMinions enables.

```kotlin
val api = EcoMinionsApi.instance // Throws if EcoMinions is not enabled.
val apiOrNull = EcoMinionsApi.getOrNull() // Null if EcoMinions is not enabled.
```

| Manager | What it covers |
| --- | --- |
| `api.minions()` | Every placed minion: look up by UUID, entity or location, owners and limits, XP and levels, storage, selling and collecting, minion items, and placing, picking up and destroying minions. |
| `api.upgrades()` | Upgrades: which a minion allows, its tier in each, setting a tier, buying one for a player, and resetting them. |
| `api.fuels()` | Fuels: the fuel matching an item, a minion's active fuel and time left, and applying or clearing fuel. |
| `api.menus()` | Open the main, upgrades or type select menus for a player, or close them. |
| `api.islands()` | Island providers. See [Supported Plugins](supported-plugins#for-developers) to add your own island plugin. |

```kotlin
val minion = api.minions().getByEntity(entity) ?: return
api.minions().giveXp(minion, 50.0)
api.menus().openMain(player, minion)
```

## Events

Every event about a minion that already exists implements `MinionEvent`. Cancellable events are fired before the action, so cancelling stops it.

| Event | Cancellable | Fired |
| --- | --- | --- |
| `MinionPlaceEvent` | Yes | Before a minion is placed in the world. |
| `MinionPickupEvent` | Yes | Before a player picks a minion up. |
| `MinionDestroyEvent` | Yes | Before a minion is removed from the world. |
| `MinionLoadEvent` | No | When a placed minion is loaded back in, because its chunk loaded or the server started. |
| `MinionUnloadEvent` | No | When a minion is saved and unloaded because its chunk unloaded. |
| `MinionOwnerChangeEvent` | Yes | Before a minion's owner changes. |
| `MinionOpenEvent` | Yes | Before a minion menu is shown to a player. |
| `MinionCloseEvent` | No | After a player closes a minion menu. |
| `MinionMineEvent` | Yes | Before a minion breaks a block. |
| `MinionRegenEvent` | No | After a block a minion broke grows back. |
| `MinionKillEvent` | Yes | Before a slayer stores a kill. Listeners may edit the drops and experience. |
| `MinionCatchEvent` | Yes | Before a fishing minion stores a catch. Listeners may edit the drops and experience. |
| `MinionCollectItemEvent` | Yes | Before a collector picks up a dropped item. |
| `MinionBreedEvent` | Yes | Before a breeder takes food from its storage to breed two animals. |
| `MinionFeedEvent` | Yes | Before a feeder takes fuel from its storage to refuel another minion. |
| `MinionDepositEvent` | Yes | Before a player deposits an item into a feeder or breeder's input storage. |
| `MinionExtractEvent` | Yes | Before a player takes items out of a minion's storage. |
| `MinionStorageFullEvent` | No | When a minion's storage fills up. |
| `MinionCompactEvent` | Yes | Before a minion's compactor recipes run, only when at least one has a full batch. |
| `MinionSellEvent` | Yes | Before a minion's storage is sold to its owner. |
| `MinionFuelEvent` | Yes | Before fuel is burnt on a minion. |
| `MinionFuelExpireEvent` | No | When the fuel a minion was burning runs out. |
| `MinionXpGainEvent` | Yes | Before a minion banks XP, from a gain method, an effect or the API. |
| `MinionLevelUpEvent` | No | Once per level a minion gains, after its state and stats are updated. |
| `MinionUpgradeEvent` | Yes | Before a minion's upgrade tier changes. |
| `MinionOfflineProgressEvent` | Yes | Before a minion is credited for the time it spent idle. |
| `MinionGiveEvent` | Yes | Before minion items are given to a player. |
| `MinionTakeEvent` | Yes | Before minion items are taken from a player's inventory. A listener may change the amount. |

<hr/>

## Where to go next

- **Island plugins:** add your own with [Supported Plugins](supported-plugins#for-developers).
- **Commands:** [Commands and Permissions](commands-and-permissions).
