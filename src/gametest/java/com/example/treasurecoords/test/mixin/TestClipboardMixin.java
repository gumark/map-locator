package com.example.treasurecoords.test.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.treasurecoords.MapGameTest;

import net.minecraft.client.KeyboardHandler;

/** Capture copy requests without changing the developer's clipboard. */
@Mixin(KeyboardHandler.class)
abstract class TestClipboardMixin {
	@Inject(method = "setClipboard", at = @At("HEAD"), cancellable = true)
	private void capture(String text, CallbackInfo callback) {
		MapGameTest.clipboard = text;
		callback.cancel();
	}
}
