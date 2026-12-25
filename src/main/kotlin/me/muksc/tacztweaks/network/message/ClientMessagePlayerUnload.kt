package me.muksc.tacztweaks.network.message

import com.tacz.guns.api.TimelessAPI
import com.tacz.guns.api.item.IGun
import com.tacz.guns.api.item.builder.AmmoItemBuilder
import com.tacz.guns.resource.pojo.data.gun.Bolt
import com.tacz.guns.resource.pojo.data.gun.FeedType
import me.muksc.tacztweaks.TaCZTweaks
import me.muksc.tacztweaks.config.Config
import me.muksc.tacztweaks.core.Context.hasInfiniteAmmo
import me.muksc.tacztweaks.core.StackSplitter
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Prediction
import net.neoforged.neoforge.network.handling.IPayloadContext

/** Empty C2S action payload; StreamCodec.unit avoids a fake no-op writer/temporary buffer. */
object ClientMessagePlayerUnload : CustomPacketPayload {
    val TYPE = CustomPacketPayload.Type<ClientMessagePlayerUnload>(
        Identifier.fromNamespaceAndPath(TaCZTweaks.MOD_ID, "client_player_unload")
    )
    val CODEC: StreamCodec<FriendlyByteBuf, ClientMessagePlayerUnload> =
        StreamCodec.unit(ClientMessagePlayerUnload)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    fun handle(msg: ClientMessagePlayerUnload, ctx: IPayloadContext) {
        if (!Config.Gun.allowUnload()) return
        ctx.enqueueWork {
            val player = ctx.player() as? ServerPlayer ?: return@enqueueWork
            if (!player.isAlive || player.isRemoved) return@enqueueWork
            val gunStack = player.mainHandItem
            if (player.inventory.hasInfiniteAmmo(gunStack)) return@enqueueWork

            val gun = IGun.getIGunOrNull(gunStack) ?: return@enqueueWork
            val gunId = gun.getGunId(gunStack)
            val index = TimelessAPI.getCommonGunIndex(gunId).orElse(null) ?: return@enqueueWork
            val gunData = index.getGunData()
            val ammoCount = gun.getCurrentAmmoCount(gunStack)
            if (ammoCount !in 0..StackSplitter.MAX_UNLOAD_AMMO) return@enqueueWork

            val unloadChamber = Config.Gun.unloadBulletInBarrel() &&
                gunData.getBolt() != Bolt.OPEN_BOLT && gun.hasBulletInBarrel(gunStack)
            val inventoryFeed = gun.useInventoryAmmo(gunStack)
            val dummyAmmo = gun.useDummyAmmo(gunStack)
            val fuelFeed = gunData.getReloadData().getType() == FeedType.FUEL

            // Fuel represents a consumed container/charge, not recoverable cartridges.
            if (fuelFeed) {
                if (!inventoryFeed && ammoCount > 0) gun.setCurrentAmmoCount(gunStack, 0)
                if (unloadChamber) gun.setBulletInBarrel(gunStack, false)
                return@enqueueWork
            }

            // Dummy ammo must be returned to its virtual reserve, including the chamber.
            if (dummyAmmo) {
                val magazineRounds = if (inventoryFeed) 0 else ammoCount
                val returned = magazineRounds + if (unloadChamber) 1 else 0
                if (returned > 0) {
                    gun.addDummyAmmoAmount(gunStack, returned)
                    if (magazineRounds > 0) gun.setCurrentAmmoCount(gunStack, 0)
                    if (unloadChamber) gun.setBulletInBarrel(gunStack, false)
                }
                return@enqueueWork
            }

            // Inventory-feed guns do not own a magazine count, but a closed-bolt chambered
            // cartridge is still physical and can be returned.
            val physicalRounds = (if (inventoryFeed) 0 else ammoCount) + if (unloadChamber) 1 else 0
            if (physicalRounds <= 0) return@enqueueWork
            val ammoId = gunData.getAmmoId()
            val ammoIndex = TimelessAPI.getCommonAmmoIndex(ammoId).orElse(null) ?: return@enqueueWork
            val chunks = StackSplitter.split(physicalRounds, ammoIndex.getStackSize()) ?: return@enqueueWork

            // Construct every stack before mutating gun state. A malformed ammo definition
            // therefore cannot clear rounds that were never returned.
            val returnedStacks = chunks.map { count ->
                AmmoItemBuilder.create().setId(ammoId).setCount(count).build()
            }
            // 26.4.1: NeoForge 移除了 ItemHandlerHelper#giveItemToPlayer；改用 vanilla 的
            // Inventory#placeItemBackInInventory(ItemStack, Prediction)（TaCZ_Renovated 26.4.1 同款）。
            returnedStacks.forEach { player.getInventory().placeItemBackInInventory(it, Prediction.SERVER_ONLY) }
            if (!inventoryFeed && ammoCount > 0) gun.setCurrentAmmoCount(gunStack, 0)
            if (unloadChamber) gun.setBulletInBarrel(gunStack, false)
        }
    }
}
