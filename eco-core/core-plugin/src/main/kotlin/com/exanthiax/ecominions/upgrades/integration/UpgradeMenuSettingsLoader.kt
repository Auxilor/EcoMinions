package com.exanthiax.ecominions.upgrades.integration

import com.exanthiax.ecominions.upgrades.model.UpgradeMenuSettings
import wiki.ecohub.config.Config
import wiki.ecohub.modules.menus.helper.getGUIRows

/** Reads the upgrade menu layout out of `config.yml`. */
class UpgradeMenuSettingsLoader(
    private val config: Config
) {
    fun load(): UpgradeMenuSettings = UpgradeMenuSettings(
        listRows = config.getGUIRows("gui.upgrade-list").coerceIn(minimumValue = 1, maximumValue = MAX_ROWS),
        listTitle = config.getString("gui.upgrade-list.title"),
        upgradeRows = config.getGUIRows("gui.upgrade").coerceIn(minimumValue = 1, maximumValue = MAX_ROWS),
        upgradeTitle = config.getString("gui.upgrade.title"),
        costSelectRows = config.getGUIRows("gui.cost-select").coerceIn(minimumValue = 1, maximumValue = MAX_ROWS),
        costSelectTitle = config.getString("gui.cost-select.title"),
        upgradeListSection = config.getSubsection("gui.upgrade-list"),
        upgradeSection = config.getSubsection("gui.upgrade"),
        costSelectSection = config.getSubsection("gui.cost-select")
    )

    private companion object {
        const val MAX_ROWS = 6
    }
}
