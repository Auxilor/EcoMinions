package wiki.ecohub.ecominions.core.registry

import wiki.ecohub.config.Config
import wiki.ecohub.ecominions.core.error.LoadContext

/**
 * Turns one config file into one validated model object.
 *
 * Implementations live in a slice's `integration` package and are the only place
 * config parsing is allowed. Returning null means "this file is broken"; the
 * loader must have reported at least one violation through [LoadContext] first.
 */
fun interface ConfigLoader<T : Any> {
    fun load(id: String, config: Config, context: LoadContext): T?
}
