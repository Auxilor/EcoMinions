package wiki.ecohub.ecominions.minions.integration

import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.core.config.IntRanges
import wiki.ecohub.ecominions.core.error.LoadContext
import wiki.ecohub.ecominions.core.world.ItemLookup
import wiki.ecohub.ecominions.minions.model.MinionDropList

/** Parses a `drops:` list once at load. A bad entry is reported and skipped, never fatal. */
class MinionDropListLoader(
    private val items: ItemLookup
) {
    fun load(sections: List<Config>, path: String, context: LoadContext): MinionDropList =
        MinionDropList(sections.mapNotNull { entry(it, path, context) })

    private fun entry(section: Config, path: String, context: LoadContext): MinionDropList.Entry? {
        val raw = section.getStringOrNull("item")?.takeIf { it.isNotBlank() }
        val item = raw?.let { items.lookup(it)?.getItem() }
        if (raw == null || item == null) {
            return context.invalid(param = path, value = raw.orEmpty(), expected = "an item or custom item id")
        }

        return MinionDropList.Entry(
            item = item,
            chance = readChance(section, path, context),
            amount = readRange(section, "amount", path, context) ?: 1..1,
            experience = readRange(section, "xp", path, context)
        )
    }

    private fun readChance(section: Config, path: String, context: LoadContext): Double {
        val chance = section.getDoubleOrNull("chance") ?: return 1.0
        if (chance !in 0.0..1.0) {
            context.violation(param = path, message = "chance $chance is outside 0 to 1 - it is clamped")
        }
        return chance.coerceIn(minimumValue = 0.0, maximumValue = 1.0)
    }

    private fun readRange(section: Config, key: String, path: String, context: LoadContext): IntRange? {
        val raw = section.getStringOrNull(key)?.takeIf { it.isNotBlank() } ?: return null
        return IntRanges.parse(raw) ?: context.invalid(
            param = path,
            value = raw,
            expected = "a whole number or a range like 1-3 for $key"
        )
    }
}
