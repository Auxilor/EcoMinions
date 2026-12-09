package com.exanthiax.ecominions.minions.integration

import com.exanthiax.ecominions.minions.model.MenuSettings
import wiki.ecohub.config.Config
import wiki.ecohub.modules.menus.helper.getGUIRows

/** Reads the `gui` section of `config.yml` into [MenuSettings]. */
class MenuSettingsLoader(
    private val config: Config
) {
    fun load(): MenuSettings = MenuSettings(
        mainRows = config.getGUIRows("gui.main").coerceIn(minimumValue = 1, maximumValue = MAX_ROWS),
        mainTitle = config.getString("gui.main.title"),
        storageDisplay = readStorageDisplay(),
        storageSlots = config.getInt("gui.main.storage-slots").coerceAtLeast(0),
        typeSelectRows = config.getGUIRows("gui.type-select").coerceIn(minimumValue = 1, maximumValue = MAX_ROWS),
        typeSelectTitle = config.getString("gui.type-select.title"),
        mainSection = config.getSubsection("gui.main"),
        typeSelectSection = config.getSubsection("gui.type-select"),
        showStoredXp = !config.has("gui.main.show-stored-xp") || config.getBool("gui.main.show-stored-xp"),
        showDropAll = config.getBool("gui.main.drop-all.enabled")
    )

    private fun readStorageDisplay(): MenuSettings.StorageDisplay {
        val configured = config.getString("gui.main.storage-display").uppercase()
        return MenuSettings.StorageDisplay.entries.firstOrNull { it.name == configured }
            ?: MenuSettings.StorageDisplay.LORE
    }

    private companion object {
        const val MAX_ROWS = 6
    }
}
