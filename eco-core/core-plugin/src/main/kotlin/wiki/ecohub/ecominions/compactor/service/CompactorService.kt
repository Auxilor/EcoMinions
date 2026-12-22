package wiki.ecohub.ecominions.compactor.service

import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.compactor.model.CompactorRecipe
import wiki.ecohub.ecominions.core.items.takeFromSlots
import wiki.ecohub.ecominions.minions.model.MinionStorage
import wiki.ecohub.ecominions.minions.model.occupiedSlots
import wiki.ecohub.game.item.Items

/** Compresses bulk drops in a minion's storage into their block form. */
class CompactorService {
    /**
     * Applies every recipe until nothing more can be compacted, so nine iron ore
     * becoming a block can in turn feed a block-of-blocks recipe.
     *
     * @return Items that did not fit back into [storage].
     */
    fun compact(storage: MinionStorage, recipes: List<CompactorRecipe>): List<ItemStack> {
        val ordered = orderByChain(recipes)
        val overflow = mutableListOf<ItemStack>()
        var changed = true

        while (changed) {
            changed = false
            for (recipe in ordered) {
                while (countMatching(storage, recipe) >= recipe.inputAmount) {
                    if (!consume(storage, recipe)) {
                        break
                    }
                    storage.add(outputOf(recipe))?.let { overflow += it }
                    changed = true
                }
            }
        }

        return overflow
    }

    /** @return Whether [storage] holds a full batch of [recipe]'s input. */
    fun canCompact(storage: MinionStorage, recipe: CompactorRecipe): Boolean =
        countMatching(storage, recipe) >= recipe.inputAmount

    // Runs a recipe after the one it's a `higher-level-of`, e.g. coal -> coal_block first.
    private fun orderByChain(recipes: List<CompactorRecipe>): List<CompactorRecipe> {
        val byId = recipes.associateBy { it.id }
        val ordered = mutableListOf<CompactorRecipe>()
        val visited = mutableSetOf<String>()

        fun visit(recipe: CompactorRecipe) {
            if (!visited.add(recipe.id)) {
                return
            }
            recipe.higherLevelOf?.let { byId[it] }?.let(::visit)
            ordered += recipe
        }

        recipes.forEach(::visit)
        return ordered
    }

    private fun outputOf(recipe: CompactorRecipe): ItemStack {
        val item = Items.lookup(recipe.outputLookup).getItem().clone()
        item.amount = recipe.outputAmount
        return item
    }

    private fun countMatching(storage: MinionStorage, recipe: CompactorRecipe): Int {
        val input = Items.lookup(recipe.inputLookup)
        return storage.count { input.matches(it) }
    }

    private fun consume(storage: MinionStorage, recipe: CompactorRecipe): Boolean {
        val input = Items.lookup(recipe.inputLookup)
        val matching = storage.occupiedSlots().filter { (_, item) -> input.matches(item) }
        val taken = takeFromSlots(matching, recipe.inputAmount) { slot, item, left ->
            if (left > 0) {
                item.amount = left
            } else {
                storage.setItem(slot, null)
            }
        }
        return taken >= recipe.inputAmount
    }
}
