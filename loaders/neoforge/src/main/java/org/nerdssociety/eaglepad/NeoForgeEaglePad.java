package org.nerdssociety.eaglepad;

import java.util.Objects;

import org.nerdssociety.eaglepad.backend.sdl.SdlControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.NeoForgeControllerBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(NeoForgeEaglePad.MOD_ID)
public final class NeoForgeEaglePad {
    public static final String MOD_ID = "eaglepad_neoforge";

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static NeoForgeControllerBridge integration;
    private static long nextStartAttemptNanos;

    public NeoForgeEaglePad() {
        integration = new NeoForgeControllerBridge(createControllerManager(), null);
        NeoForge.EVENT_BUS.addListener(NeoForgeEaglePad::onClientTick);
        NeoForge.EVENT_BUS.addListener(NeoForgeEaglePad::onClientStopping);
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

    private static void onClientTick(ClientTickEvent.Post event) {
        Objects.requireNonNull(event, "Client tick event");
        NeoForgeControllerBridge bridge = integration;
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
                LOGGER.info("EaglePad NeoForge controller detection started using {}.",
                    bridge.getManager().getBackendName());
            } catch (Exception exception) {
                nextStartAttemptNanos = now + 5_000_000_000L;
                LOGGER.error("Could not start EaglePad NeoForge controller detection; will retry.", exception);
                return;
            }
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            LOGGER.error("NeoForge controller polling failed; stopping detection.", exception);
            stop();
            nextStartAttemptNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    private static void onClientStopping(ClientStoppingEvent event) {
        Objects.requireNonNull(event, "Client stopping event");
        stop();
    }

    private static void stop() {
        NeoForgeControllerBridge bridge = integration;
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
