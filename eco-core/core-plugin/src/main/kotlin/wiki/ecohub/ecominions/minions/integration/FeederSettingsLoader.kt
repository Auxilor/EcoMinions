package wiki.ecohub.ecominions.minions.integration

import wiki.ecohub.ecominions.core.error.LoadContext
import wiki.ecohub.ecominions.fuel.service.FuelService
import wiki.ecohub.ecominions.minions.model.FeederSettings
import wiki.ecohub.config.Config

/**
 * Reads a feeder's `fuels` filter, dropping ids that name no registered fuel.
 *
 * An empty list means every fuel. A list whose ids are all invalid rejects the minion rather than
 * quietly accepting every fuel.
 */
class FeederSettingsLoader(
    private val fuels: FuelService
) {
    fun load(config: Config, context: LoadContext): FeederSettings? {
        val configured = config.getStrings("fuels").filter { it.isNotBlank() }
        val resolved = configured.mapNotNull { id ->
            fuels.getById(id)?.id ?: context.invalid(param = "fuels", value = id, expected = "a fuel id")
        }
        val rejected = configured.isNotEmpty() && resolved.isEmpty()
        if (rejected) {
            context.violation(param = "fuels", message = "every configured fuel is invalid")
        }
        return if (rejected) null else FeederSettings(fuelIds = resolved)
    }
}
