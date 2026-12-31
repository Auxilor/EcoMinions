package wiki.ecohub.ecominions.minions.service.activity

import org.bukkit.event.HandlerList
import wiki.ecohub.ecominions.core.event.EventDispatcher
import wiki.ecohub.ecominions.effectssystem.MinionTriggerDispatch
import wiki.ecohub.ecominions.minions.service.ExperienceSink

/** What every activity needs to announce its work and hand over what it earned. */
class ActivityServices(
    val dispatch: MinionTriggerDispatch,
    val events: EventDispatcher,
    val experience: ExperienceSink,
    /** Whether anything listens to an event, so it can be skipped when nothing does. */
    val isListening: (HandlerList) -> Boolean = { it.registeredListeners.isNotEmpty() }
)
