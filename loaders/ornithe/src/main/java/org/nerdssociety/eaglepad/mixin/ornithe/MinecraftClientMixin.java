package org.nerdssociety.eaglepad.mixin.ornithe;

import java.util.Objects;

import net.minecraft.client.Minecraft;

import org.nerdssociety.eaglepad.OrnitheEaglePadClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class MinecraftClientMixin {

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    public void eaglepad$onClientTick(CallbackInfo callbackInfo) {
        Objects.requireNonNull(callbackInfo);
        OrnitheEaglePadClient.onClientTick();
    }

    @Inject(method = "stop()V", at = @At("HEAD"), remap = false)
    public void eaglepad$onClientShutdown(CallbackInfo callbackInfo) {
        Objects.requireNonNull(callbackInfo);
        OrnitheEaglePadClient.onClientShutdown();
    }
}