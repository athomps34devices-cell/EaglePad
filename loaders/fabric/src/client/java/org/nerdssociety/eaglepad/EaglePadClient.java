package org.nerdssociety.eaglepad;

import org.nerdssociety.eaglepad.backend.sdl.SdlControllerBackend;
import org.nerdssociety.eaglepad.controller.Controller;
import org.nerdssociety.eaglepad.controller.ControllerListener;
import org.nerdssociety.eaglepad.controller.ControllerManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class EaglePadClient implements ClientModInitializer {
    public static final String MOD_ID = "eaglepad";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private ControllerManager controllerManager;

    @Override
    public void onInitializeClient() {
        LOGGER.info("EaglePad Fabric integration initialized.");

        EaglePadKeyBindings.register();

        controllerManager = new ControllerManager(
            new SdlControllerBackend(),
            new ControllerListener() {
                @Override
                public void onControllerConnected(Controller controller) {
                    LOGGER.info(
                        "Controller connected: {} | Type: {} | ID: {}",
                        controller.getName(),
                        controller.getType().getDisplayName(),
                        controller.getInstanceId()
                    );
                }

                @Override
                public void onControllerDisconnected(Controller controller) {
                    LOGGER.info(
                        "Controller disconnected: {} | ID: {}",
                        controller.getName(),
                        controller.getInstanceId()
                    );
                }
            }
        );

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            try {
                controllerManager.initialize();
                LOGGER.info(
                    "EaglePad controller engine started using {}.",
                    controllerManager.getBackendName()
                );
            } catch (Exception exception) {
                LOGGER.error(
                    "EaglePad could not start controller detection.",
                    exception
                );
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                controllerManager.tick();
            } catch (Exception exception) {
                LOGGER.error(
                    "EaglePad controller polling failed; stopping the controller engine.",
                    exception
                );

                try {
                    controllerManager.shutdown();
                } catch (Exception shutdownException) {
                    LOGGER.error(
                        "EaglePad could not shut down the controller engine cleanly.",
                        shutdownException
                    );
                }
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try {
                controllerManager.shutdown();
                LOGGER.info("EaglePad controller engine stopped.");
            } catch (Exception exception) {
                LOGGER.error(
                    "EaglePad could not shut down the controller engine cleanly.",
                    exception
                );
            }
        });
    }
}