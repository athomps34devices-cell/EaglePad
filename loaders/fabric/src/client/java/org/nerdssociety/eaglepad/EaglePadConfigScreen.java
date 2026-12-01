package org.nerdssociety.eaglepad;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EaglePadConfigScreen extends Screen {

    private final Screen parent;

    public EaglePadConfigScreen(Screen parent) {
        super(Component.literal("EaglePad Controller Configuration"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(
                Button.builder(
                        Component.literal("Close"),
                        button -> onClose()
                )
                .bounds(width / 2 - 50, height / 2 + 30, 100, 20)
                .build()
        );
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}