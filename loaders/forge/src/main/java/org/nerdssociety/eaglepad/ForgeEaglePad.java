package org.nerdssociety.eaglepad;

import java.util.Objects;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.GameShuttingDownEvent;

import org.nerdssociety.eaglepad.backend.sdl.SdlControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.ForgeControllerBridge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ForgeEaglePad.MOD_ID)
public final class ForgeEaglePad {
    public static final String MOD_ID = "eaglepad_forge";

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static ForgeControllerBridge integration;
    private static long nextStartAttemptNanos;

    public ForgeEaglePad() {
        integration = new ForgeControllerBridge(createControllerManager(), null);
        TickEvent.ClientTickEvent.Post.BUS.addListener(ForgeEaglePad::onClientTick);
        GameShuttingDownEvent.BUS.addListener(ForgeEaglePad::onGameShuttingDown);
    }

    private static ControllerManager createControllerManager() {
        return new ControllerManager(new SdlControllerBackend(), new ControllerListener() {
            @Override
            public void onControllerConnected(Controller controller) {
                LOGGER.info("Controller connected: {} ({})", controller.getName(),
                    controller.getType().getDisplayName());
            }

            @Override
            public void onControllerDisconnected(Controller controller) {
                LOGGER.info("Controller disconnected: {}", controller.getName());
            }
        });
    }

    private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Objects.requireNonNull(event, "Client tick event");
        ForgeControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }

        if (!bridge.isStarted()) {
            long now = System.nanoTime();
            if (now < nextStartAttemptNanos) {
                return;
            }
            try {
                bridge.start();
                LOGGER.info("EaglePad Forge controller detection started using {}.",
                    bridge.getManager().getBackendName());
            } catch (Exception exception) {
                nextStartAttemptNanos = now + 5_000_000_000L;
                LOGGER.error("Could not start EaglePad Forge controller detection; will retry.", exception);
                return;
            }
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            LOGGER.error("Forge controller polling failed; stopping detection.", exception);
            stop();
            nextStartAttemptNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    private static void onGameShuttingDown(GameShuttingDownEvent event) {
        Objects.requireNonNull(event, "Game shutdown event");
        stop();
    }

    private static void stop() {
        ForgeControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }
        try {
            bridge.stop();
        } catch (Exception exception) {
            LOGGER.warn("Could not shut down controller backend cleanly.", exception);
        }
    }
}
