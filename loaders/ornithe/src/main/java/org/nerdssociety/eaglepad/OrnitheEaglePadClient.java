package org.nerdssociety.eaglepad;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.ornithemc.osl.entrypoints.api.client.ClientModInitializer;

import org.nerdssociety.eaglepad.backend.glfw.GlfwControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.OrnitheControllerBridge;

public final class OrnitheEaglePadClient implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("EaglePad Ornithe");
    private static OrnitheControllerBridge integration;
    private static long nextStartAttemptNanos;

    @Override
    public void initClient() {
        LOGGER.info("EaglePad Ornithe client entrypoint initialized.");
    }

    public static void onClientTick() {
        OrnitheControllerBridge bridge = integration;
        if (bridge == null) {
            bridge = new OrnitheControllerBridge(createControllerManager(), null);
            integration = bridge;
        }

        if (!bridge.isStarted()) {
            long now = System.nanoTime();
            if (now < nextStartAttemptNanos) {
                return;
            }
            try {
                bridge.start();
                LOGGER.info("EaglePad Ornithe controller detection started using {}.",
                    bridge.getManager().getBackendName());
            } catch (Exception exception) {
                nextStartAttemptNanos = now + 5_000_000_000L;
                LOGGER.error("Could not initialize Ornithe controller detection; will retry.", exception);
                return;
            }
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            LOGGER.error("Ornithe controller polling failed; stopping detection.", exception);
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
        OrnitheControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }
        try {
            bridge.stop();
            LOGGER.info("EaglePad Ornithe controller detection stopped.");
        } catch (Exception exception) {
            LOGGER.warn("Could not shut down the Ornithe controller backend cleanly.", exception);
        } finally {
            integration = null;
        }
    }
}
