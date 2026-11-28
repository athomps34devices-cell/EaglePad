package org.nerdssociety.eaglepad.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class ConfigManager {

    private final Map<String, ControllerConfig> profiles = new HashMap<>();

    private String activeProfile;

    public ConfigManager() {
        profiles.put("Default", new ControllerConfig());
        activeProfile = "Default";
    }

    public void createProfile(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Profile name cannot be empty.");
        }

        if (profiles.containsKey(name)) {
            throw new IllegalArgumentException("Profile already exists.");
        }

        profiles.put(name, new ControllerConfig());
    }

    public void deleteProfile(String name) {
        if (name == null || name.equals(activeProfile)) {
            throw new IllegalArgumentException("Cannot delete the active profile.");
        }

        profiles.remove(name);
    }

    public ControllerConfig getActiveConfig() {
        return profiles.get(activeProfile);
    }

    public ControllerConfig getProfile(String name) {
        return profiles.get(name);
    }

    public void setActiveProfile(String name) {
        if (!profiles.containsKey(name)) {
            throw new IllegalArgumentException("Profile does not exist.");
        }

        activeProfile = name;
    }

    public String getActiveProfileName() {
        return activeProfile;
    }

    public Map<String, ControllerConfig> getProfiles() {
        return new HashMap<>(profiles);
    }

    public void save(Path directory) throws IOException {
        Files.createDirectories(directory);

        Properties index = new Properties();

        index.setProperty("activeProfile", activeProfile);

        for (Map.Entry<String, ControllerConfig> entry : profiles.entrySet()) {
            String encodedName = encodeName(entry.getKey());

            Path configFile = directory.resolve(encodedName + ".properties");

            ConfigStorage.save(entry.getValue(), configFile);

            index.setProperty("profile." + encodedName, entry.getKey());
        }

        Path indexFile = directory.resolve("profiles.properties");

        try (OutputStream output = Files.newOutputStream(indexFile)) {
            index.store(output, "EaglePad Profile Index");
        }
    }

    public void load(Path directory) throws IOException {
        Path indexFile = directory.resolve("profiles.properties");

        if (!Files.exists(indexFile)) {
            return;
        }

        Properties index = new Properties();

        try (InputStream input = Files.newInputStream(indexFile)) {
            index.load(input);
        }

        Map<String, ControllerConfig> loadedProfiles = new HashMap<>();

        for (String key : index.stringPropertyNames()) {
            if (!key.startsWith("profile.")) {
                continue;
            }

            String encodedName = key.substring("profile.".length());
            String profileName = index.getProperty(key);

            if (profileName == null || profileName.trim().isEmpty()) {
                continue;
            }

            if (!encodeName(profileName).equals(encodedName)) {
                continue;
            }

            Path configFile = directory.resolve(encodedName + ".properties");

            if (!Files.exists(configFile)) {
                continue;
            }

            ControllerConfig config = new ControllerConfig();
            ConfigStorage.load(config, configFile);

            loadedProfiles.put(profileName, config);
        }

        if (!loadedProfiles.containsKey("Default")) {
            loadedProfiles.put("Default", new ControllerConfig());
        }

        profiles.clear();
        profiles.putAll(loadedProfiles);

        String savedActiveProfile = index.getProperty("activeProfile");

        if (savedActiveProfile != null
                && profiles.containsKey(savedActiveProfile)) {
            activeProfile = savedActiveProfile;
        } else {
            activeProfile = "Default";
        }
    }

    private String encodeName(String name) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}