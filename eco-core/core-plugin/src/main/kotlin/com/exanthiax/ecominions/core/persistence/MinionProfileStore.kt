package com.exanthiax.ecominions.core.persistence

import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.data.PersistentDataKey
import wiki.ecohub.data.PersistentDataKeyType
import wiki.ecohub.data.profile.PlayerProfile
import wiki.ecohub.data.profile.ServerProfile
import java.util.UUID

/** The string lists EcoMinions keeps in player and server profiles. */
class MinionProfileStore(plugin: EcoPlugin) {
    private val placedMinionsKey = PersistentDataKey(
        plugin.namespacedKeyFactory.create("placed_minions"),
        PersistentDataKeyType.STRING_LIST,
        emptyList()
    )
    private val limitCapsKey = PersistentDataKey(
        plugin.namespacedKeyFactory.create("limit_caps"),
        PersistentDataKeyType.STRING_LIST,
        emptyList()
    )
    private val islandMinionsKey = PersistentDataKey(
        plugin.namespacedKeyFactory.create("island_minions"),
        PersistentDataKeyType.STRING_LIST,
        emptyList(),
        true
    )
    private val islandLimitsKey = PersistentDataKey(
        plugin.namespacedKeyFactory.create("island_limits"),
        PersistentDataKeyType.STRING_LIST,
        emptyList(),
        true
    )

    fun placedMinions(owner: UUID): List<String> = PlayerProfile.load(owner).read(placedMinionsKey)

    fun writePlacedMinions(owner: UUID, entries: List<String>) {
        PlayerProfile.load(owner).write(placedMinionsKey, entries)
    }

    fun limitCaps(owner: UUID): List<String> = PlayerProfile.load(owner).read(limitCapsKey)

    fun writeLimitCaps(owner: UUID, entries: List<String>) {
        PlayerProfile.load(owner).write(limitCapsKey, entries)
    }

    fun islandMinions(): List<String> = ServerProfile.load().read(islandMinionsKey)

    fun writeIslandMinions(entries: List<String>) {
        ServerProfile.load().write(islandMinionsKey, entries)
    }

    fun islandLimits(): List<String> = ServerProfile.load().read(islandLimitsKey)

    fun writeIslandLimits(entries: List<String>) {
        ServerProfile.load().write(islandLimitsKey, entries)
    }
}
