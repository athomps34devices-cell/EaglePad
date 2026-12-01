package org.nerdssociety.eaglepad;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class EaglePadKeyBindings {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(
                    Identifier.fromNamespaceAndPath("eaglepad", "main")
            );

    private static final KeyMapping OPEN_CONFIG =
            KeyMappingHelper.registerKeyMapping(
                    new KeyMapping(
                            "key.eaglepad.open_config",
                            InputConstants.Type.KEYBOARD,
                            InputConstants.KEY_X,
                            CATEGORY
                    )
            );

    private EaglePadKeyBindings() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_CONFIG.consumeClick()) {
                client.gui.setScreen(
                        new EaglePadConfigScreen(client.gui.screen())
                );
            }
        });
    }
}