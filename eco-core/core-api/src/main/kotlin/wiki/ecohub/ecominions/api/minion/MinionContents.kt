package wiki.ecohub.ecominions.api.minion

/** What a minion holds: its storage and its unclaimed XP. */
interface MinionContents {
    /** Slots in the minion's storage. */
    val storageSize: Int

    /** Slots currently holding an item. */
    val usedStorage: Int

    /** Whether every storage slot holds an item. */
    val isStorageFull: Boolean

    /** XP the minion has earned and its owner has not claimed yet. */
    val storedExperience: Int
}
