package org.nerdssociety.eaglepad.nilloader;

import nilloader.api.ClassTransformer;
import nilloader.api.NilLogger;

public final class EaglePadNilPremain implements Runnable {
    public static final NilLogger LOGGER = NilLogger.get("EaglePad");

    @Override
    public void run() {
        ClassTransformer.register(new EaglePadMinecraftTransformer());
        LOGGER.info("EaglePad NilLoader transformer registered for Minecraft 1.4.7.");
    }
}
