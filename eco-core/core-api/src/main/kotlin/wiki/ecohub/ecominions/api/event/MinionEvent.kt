package wiki.ecohub.ecominions.api.event

import wiki.ecohub.ecominions.api.minion.Minion

/**
 * Implemented by every event about a minion that already exists.
 *
 * Place, give and take events do not implement this: the minion they describe
 * does not exist yet.
 */
interface MinionEvent {
    /**
     * The minion this event is about.
     */
    val minion: Minion
}
