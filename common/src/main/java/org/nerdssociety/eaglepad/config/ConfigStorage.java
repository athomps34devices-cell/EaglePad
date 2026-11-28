package org.nerdssociety.eaglepad.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.nerdssociety.eaglepad.controller.ControllerAxis;
import org.nerdssociety.eaglepad.controller.ControllerButton;

public final class ConfigStorage {

    private ConfigStorage() {
    }

    public static void save(ControllerConfig config, Path path) throws IOException {
        Properties properties = new Properties();

        for (Map.Entry<ControllerButton, ControllerAction> entry
                : config.getMappings().entrySet()) {
            properties.setProperty(
                    "button." + entry.getKey().name(),
                    entry.getValue().name()
            );
        }

        for (ControllerAxis axis : ControllerAxis.values()) {
            properties.setProperty(
                    "sensitivity." + axis.name(),
                    Float.toString(config.getSensitivity(axis))
            );

            properties.setProperty(
                    "deadZone." + axis.name(),
                    Float.toString(config.getDeadZone(axis))
            );

            properties.setProperty(
                    "inverted." + axis.name(),
                    Boolean.toString(config.isAxisInverted(axis))
            );
        }

        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (OutputStream output = Files.newOutputStream(path)) {
            properties.store(output, "EaglePad Controller Configuration");
        }
    }

    public static void load(ControllerConfig config, Path path) throws IOException {
        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        }

        config.resetToDefaults();

        for (ControllerButton button : ControllerButton.values()) {
            String value = properties.getProperty("button." + button.name());

            if (value != null) {
                try {
                    config.setMapping(button, ControllerAction.valueOf(value));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        for (ControllerAxis axis : ControllerAxis.values()) {
            String sensitivity = properties.getProperty(
                    "sensitivity." + axis.name()
            );

            if (sensitivity != null) {
                try {
                    config.setSensitivity(axis, Float.parseFloat(sensitivity));
                } catch (IllegalArgumentException ignored) {
                }
            }

            String deadZone = properties.getProperty(
                    "deadZone." + axis.name()
            );

            if (deadZone != null) {
                try {
                    config.setDeadZone(axis, Float.parseFloat(deadZone));
                } catch (IllegalArgumentException ignored) {
                }
            }

            String inverted = properties.getProperty(
                    "inverted." + axis.name()
            );

            if (inverted != null) {
                config.setAxisInverted(axis, Boolean.parseBoolean(inverted));
            }
        }
    }
}