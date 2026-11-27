package org.nerdssociety.eaglepad.nilloader;

import org.nerdssociety.eaglepad.backend.lwjgl2.Lwjgl2ControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.NilLoaderControllerBridge;

public final class EaglePadNilRuntime {
    private static NilLoaderControllerBridge integration;
    private static long nextStartAttemptNanos;

    private EaglePadNilRuntime() {
    }

    public static void onClientTick() {
        NilLoaderControllerBridge bridge = integration;
        if (bridge == null) {
            bridge = new NilLoaderControllerBridge(createControllerManager(), null);
            integration = bridge;
        }

        if (!bridge.isStarted()) {
            long now = System.nanoTime();
            if (now < nextStartAttemptNanos) {
                return;
            }
            try {
                bridge.start();
                EaglePadNilPremain.LOGGER.info(
                    "EaglePad controller detection started using " + bridge.getManager().getBackendName() + "."
                );
            } catch (Exception exception) {
                nextStartAttemptNanos = now + 5_000_000_000L;
                EaglePadNilPremain.LOGGER.info(
                    "Could not initialize the Minecraft 1.4.7 controller backend; will retry: " + exception
                );
                return;
            }
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            EaglePadNilPremain.LOGGER.info(
                "Controller polling failed; stopping detection: " + exception
            );
            onClientShutdown();
            nextStartAttemptNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    public static void onClientShutdown() {
        NilLoaderControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }
        try {
            bridge.stop();
            EaglePadNilPremain.LOGGER.info("EaglePad controller detection stopped.");
        } catch (Exception exception) {
            EaglePadNilPremain.LOGGER.info(
                "Could not shut down the controller backend cleanly: " + exception
            );
        } finally {
            integration = null;
        }
    }

    private static ControllerManager createControllerManager() {
        return new ControllerManager(new Lwjgl2ControllerBackend(), new ControllerListener() {
            @Override
            public void onControllerConnected(Controller controller) {
                EaglePadNilPremain.LOGGER.info(
                    "Controller connected: " + controller.getName()
                        + " (" + controller.getType().getDisplayName() + ")"
                );
            }

            @Override
            public void onControllerDisconnected(Controller controller) {
                EaglePadNilPremain.LOGGER.info("Controller disconnected: " + controller.getName());
            }
        });
    }
}
