package org.nerdssociety.eaglepad.nilloader;

import nilloader.api.lib.mini.MiniTransformer;
import nilloader.api.lib.mini.PatchContext;
import nilloader.api.lib.mini.annotation.Patch;

@Patch.Class("net.minecraft.client.Minecraft")
public final class EaglePadMinecraftTransformer extends MiniTransformer {
    @Patch.Method("runTick()V")
    public void patchRunTick(PatchContext context) {
        context.jumpToLastReturn();
        context.add(
            INVOKESTATIC(
                "org/nerdssociety/eaglepad/nilloader/EaglePadNilRuntime",
                "onClientTick",
                "()V"
            )
        );
    }

    @Patch.Method("shutdownMinecraftApplet()V")
    public void patchShutdown(PatchContext context) {
        context.jumpToLastReturn();
        context.add(
            INVOKESTATIC(
                "org/nerdssociety/eaglepad/nilloader/EaglePadNilRuntime",
                "onClientShutdown",
                "()V"
            )
        );
    }
}
