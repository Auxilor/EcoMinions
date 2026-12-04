package com.exanthiax.ecominions.api.minion

import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

/**
 * What players, commands and effects do to a placed minion.
 *
 * Every action fires its cancellable event first. A cancelled action changes
 * nothing and returns 0 or false.
 */
interface MinionActionsManager {
    /**
     * Gives [minion] XP toward its next level, running level-ups as it crosses
     * them. Fires `MinionXpGainEvent`, then `MinionLevelUpEvent` per level gained.
     *
     * Does nothing for a type that cannot level, or one already at its highest level.
     *
     * @return Whether any XP was banked.
     */
    fun giveXp(minion: Minion, amount: Double): Boolean

    /**
     * Sets [minion]'s level directly, clearing its banked XP. Fires no events.
     *
     * @return False if its type cannot level or [level] is outside 1 to its highest level.
     */
    fun setLevel(minion: Minion, level: Int): Boolean

    /**
     * Runs [minion]'s owned compactor recipes over its storage, as the
     * `minion_compact` effect does. Fires `MinionCompactEvent`.
     *
     * @return Whether any recipe ran.
     */
    fun compact(minion: Minion): Boolean

    /**
     * Sells [minion]'s storage to its owner, as the sell button does. Fires `MinionSellEvent`.
     *
     * Only an online owner can be paid, so this does nothing otherwise. Items an
     * active compactor recipe takes are kept back to compact.
     *
     * @return How much was paid: the server economy payout plus what EcoShop paid
     *         in each shop item's own currency.
     */
    fun sell(minion: Minion): Double

    /**
     * Moves [minion]'s storage into [player]'s inventory, as the collect button
     * does. What does not fit stays in storage. Fires `MinionExtractEvent`.
     *
     * @return How many items were moved.
     */
    fun collect(minion: Minion, player: Player): Int

    /**
     * Gives [player] the XP [minion] has stored, as the stored XP button does, and
     * empties the store. Fires `MinionExperienceClaimEvent`.
     *
     * @return How much XP was given.
     */
    fun claimExperience(minion: Minion, player: Player): Int

    /**
     * Names [minion] [name], as a name tag does, without the tag's permission or
     * length checks. A null [name] goes back to the type's name. Fires
     * `MinionRenameEvent` with no player.
     *
     * @return False if the event was cancelled.
     */
    fun rename(minion: Minion, name: String?): Boolean

    /**
     * Gives [minion] to [player], or makes it unowned if [player] is null.
     * Fires `MinionOwnerChangeEvent`.
     *
     * @return Whether the owner changed.
     */
    fun setOwner(minion: Minion, player: OfflinePlayer?): Boolean
}
