package org.nerdssociety.eaglepad;

import org.nerdssociety.eaglepad.backend.sdl.SdlControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.nerdssociety.eaglepad.loader.QuiltControllerBridge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

@SuppressWarnings("deprecation")
public final class QuiltEaglePad implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("eaglepad_quilt");
    private QuiltControllerBridge integration;
    private long nextStartAttemptNanos;

    @Override
    public void onInitializeClient() {
        integration = new QuiltControllerBridge(createControllerManager(), null);

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> start());
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> stop());
    }

    private ControllerManager createControllerManager() {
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

    private void start() {
        QuiltControllerBridge bridge = integration;
        if (bridge == null || bridge.isStarted()) {
            return;
        }

        long now = System.nanoTime();
        if (now < nextStartAttemptNanos) {
            return;
        }

        try {
            bridge.start();
            LOGGER.info("EaglePad Quilt controller detection started using {}.",
                bridge.getManager().getBackendName());
        } catch (Exception exception) {
            nextStartAttemptNanos = now + 5_000_000_000L;
            LOGGER.error("Could not start EaglePad Quilt controller detection; will retry.", exception);
        }
    }

    private void tick() {
        QuiltControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }
        if (!bridge.isStarted()) {
            start();
            return;
        }

        try {
            bridge.tick();
        } catch (Exception exception) {
            LOGGER.error("Quilt controller polling failed; stopping detection.", exception);
            stop();
            nextStartAttemptNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    private void stop() {
        QuiltControllerBridge bridge = integration;
        if (bridge == null) {
            return;
        }
        try {
            bridge.stop();
        } catch (Exception exception) {
            LOGGER.warn("Could not stop controller backend cleanly.", exception);
        }
    }
}
