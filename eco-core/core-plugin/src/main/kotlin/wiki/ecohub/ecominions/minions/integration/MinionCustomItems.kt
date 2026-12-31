package wiki.ecohub.ecominions.minions.integration

import org.bukkit.NamespacedKey
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecominions.minions.model.MinionState
import wiki.ecohub.ecominions.minions.service.MinionItemFactory
import wiki.ecohub.ecominions.minions.service.MinionService
import wiki.ecohub.game.item.CustomItem
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.lookup.LookupKey

/**
 * Exposes every minion's spawn item to eco's item lookup system as
 * `ecominions:<id>`, so shops, crates, recipes and rewards can hand one out.
 *
 * The lookup yields a level one item, matching what `/minions give` produces. The
 * test matches any minion item of that type whatever its stored level or owner,
 * so a levelled-up minion still resolves.
 */
class MinionCustomItems(
    private val plugin: EcoPlugin,
    private val minions: MinionService,
    private val itemFactory: MinionItemFactory
) {
    fun registerAll() {
        for (type in minions.types.all()) {
            val key = NamespacedKey(plugin, type.id)
            Items.registerCustom(
                key,
                @LookupKey("ecominions:<id>")
                CustomItem(
                    key,
                    { itemFactory.read(it)?.run { definition.id } == type.id },
                    itemFactory.build(MinionState(definition = type))
                )
            )
        }
    }
}
