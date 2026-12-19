package wiki.ecohub.ecominions.fuel.service

import wiki.ecohub.ecominions.api.fuel.FuelsManager
import wiki.ecohub.ecominions.fuel.model.Fuel
import wiki.ecohub.ecominions.minions.service.MinionFuelService
import wiki.ecohub.ecominions.minions.service.MinionResolver
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecominions.api.fuel.Fuel as ApiFuel
import wiki.ecohub.ecominions.api.minion.Minion as ApiMinion

/** The public fuels API, over the fuel registry and the fuelling flow. */
class FuelsApiService(
    private val fuels: FuelService,
    private val fuelling: MinionFuelService,
    private val resolver: MinionResolver
) : FuelsManager {

    override fun all(): Collection<ApiFuel> = fuels.all()

    override fun getById(id: String): ApiFuel? = fuels.getById(id)

    override fun matching(item: ItemStack): ApiFuel? = fuels.matching(item)

    override fun activeFuel(minion: ApiMinion): ApiFuel? = fuels.activeFuel(minion)

    override fun remainingMillis(minion: ApiMinion): Long = fuels.remainingMillis(minion)

    override fun applyFuel(minion: ApiMinion, fuel: ApiFuel): Boolean {
        val internal = resolve(fuel)
        return fuelling.applyDirect(resolver.minion(minion), internal, fuelling.unitMillis(internal))
    }

    override fun applyFuel(minion: ApiMinion, fuel: ApiFuel, durationMillis: Long): Boolean =
        fuelling.applyDirect(resolver.minion(minion), resolve(fuel), durationMillis)

    override fun applyFrom(player: Player, minion: ApiMinion): ApiFuel? {
        val outcome = fuelling.fuelFrom(player, resolver.minion(minion))
        return if (outcome is MinionFuelService.Outcome.Applied) outcome.application.fuel else null
    }

    override fun clearFuel(minion: ApiMinion) {
        fuelling.clear(resolver.minion(minion))
    }

    private fun resolve(fuel: ApiFuel): Fuel =
        fuels.getById(fuel.id) ?: throw IllegalArgumentException("Unknown fuel: ${fuel.id}")
}
