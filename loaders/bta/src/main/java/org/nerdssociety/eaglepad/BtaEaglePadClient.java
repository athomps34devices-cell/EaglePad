package org.nerdssociety.eaglepad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;

import org.nerdssociety.eaglepad.backend.glfw.GlfwControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.BtaControllerBridge;

public final class BtaEaglePadClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("eaglepad_bta");
    private static BtaControllerBridge integration;
    private static long nextStartAttemptNanos;

    @Override
    public void onInitializeClient() {
        LOGGER.info("EaglePad BTA client entrypoint initialized.");
    }

    public static void onClientTick() {
        BtaControllerBridge bridge = integration;
        if (bridge == null) {
            bridge = new BtaControllerBridge(createControllerManager(), null);
            integration = bridge;
        }

        if (!bridge.isStarted()) {
            long now = System.nanoTime();
            if (now < nextStartAttemptNanos) {
                return;
            }

            try {
                bridge.start();
                LOGGER.info("EaglePad BTA controller detection started using {}.",
                    bridge.getManager().getBackendName());
            } catch (Exception exception) {
                nextStartAttemptNanos = now + 5_000_000_000L;
                LOGGER.error("Could not initialize BTA controller detection; will retry.", exception);
                return;
            }
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            LOGGER.error("BTA controller polling failed; stopping detection.", exception);
            stop();
            nextStartAttemptNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    public static void onClientShutdown() {
        stop();
    }

    private static ControllerManager createControllerManager() {
        return new ControllerManager(new GlfwControllerBackend(), new ControllerListener() {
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

    private static void stop() {
        BtaControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }

        try {
            bridge.stop();
            LOGGER.info("EaglePad BTA controller detection stopped.");
        } catch (Exception exception) {
            LOGGER.warn("Could not shut down the BTA controller backend cleanly.", exception);
        } finally {
            integration = null;
        }
    }
}
