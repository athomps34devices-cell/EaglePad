package org.nerdssociety.eaglepad.mixin.bta;

import org.nerdssociety.eaglepad.BtaEaglePadClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;

@Mixin(value = Minecraft.class, remap = false)
@SuppressWarnings({"unused", "all"})
public abstract class MinecraftMixin {

    @Inject(method = "runTick()V", at = @At("TAIL"), remap = false)
    private void eaglepad$onClientTick(@SuppressWarnings("unused") CallbackInfo callbackInfo) {
        BtaEaglePadClient.onClientTick();
    }

    @Inject(method = "shutdownMinecraftApplet()V", at = @At("HEAD"), remap = false)
    private void eaglepad$onClientShutdown(@SuppressWarnings("unused") CallbackInfo callbackInfo) {
        BtaEaglePadClient.onClientShutdown();
    }
}