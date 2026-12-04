package com.exanthiax.ecominions.api.minion

import com.exanthiax.ecominions.api.island.MinionIsland
import org.bukkit.OfflinePlayer

/** How many minions players and islands may place, and which minions are over a limit. */
interface MinionLimitsManager {
    /** @return How many loaded minions [player] owns. */
    fun countOwnedBy(player: OfflinePlayer): Int

    /** @return How many minions [player] may place, or [Int.MAX_VALUE] if unlimited. */
    fun placementLimit(player: OfflinePlayer): Int

    /**
     * @return How many minions [island] may hold, or [Int.MAX_VALUE] if island
     *         limits are off.
     */
    fun islandLimit(island: MinionIsland): Int

    /** @return How many minions of [type] [player] may place, or [Int.MAX_VALUE] if unlimited. */
    fun typeLimit(player: OfflinePlayer, type: MinionType): Int

    /** @return How many of [type] [player] may place, or [Int.MAX_VALUE] if unlimited. */
    fun minionLimit(player: OfflinePlayer, type: MinionDefinition): Int

    /**
     * @return The limit holding [minion] back, or null when none does. Only ever
     *         set with `limits.over-limit: inactive`.
     */
    fun limitBreach(minion: Minion): LimitBreach?
}
