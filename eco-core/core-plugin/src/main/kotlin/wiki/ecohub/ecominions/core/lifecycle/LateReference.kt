package wiki.ecohub.ecominions.core.lifecycle

/** Holds a service that others have to know about before it can be built. */
class LateReference<T : Any> {
    private lateinit var value: T

    fun bind(service: T) {
        value = service
    }

    fun get(): T = value
}
