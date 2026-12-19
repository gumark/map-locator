package com.example.treasurecoords.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.treasurecoords.MapCenters;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	// Vanilla has applied the update on the client thread by this point.
	@Inject(method = "handleMapItemData", at = @At("RETURN"))
	private void treasurecoords$onMapUpdate(ClientboundMapItemDataPacket packet, CallbackInfo callback) {
		if (packet.decorations().isPresent()) {
			MapCenters.observe(packet.mapId(), packet.decorations().get());
		}
	}
}
