package com.eformconverter.ui.service;

import com.eformconverter.config.AppConfig;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ProfileManager {

    private static final Path PROFILES_DIR = Path.of(
            System.getProperty("user.home"), ".eform-converter", "profiles");
    private static final Path ACTIVE_FILE = PROFILES_DIR.resolve(".active");

    public ProfileManager() {
        try {
            Files.createDirectories(PROFILES_DIR);
        } catch (IOException ignored) {}
    }

    public List<String> listProfiles() {
        List<String> names = new ArrayList<>();
        if (!Files.exists(PROFILES_DIR)) return names;
        try (Stream<Path> stream = Files.list(PROFILES_DIR)) {
            stream.filter(p -> p.toString().endsWith(".properties"))
                    .map(p -> p.getFileName().toString().replace(".properties", ""))
                    .sorted()
                    .forEach(names::add);
        } catch (IOException ignored) {}
        return names;
    }

    public AppConfig loadProfile(String name) throws IOException {
        Path path = PROFILES_DIR.resolve(name + ".properties");
        return AppConfig.load(path.toString());
    }

    public void saveProfile(String name, AppConfig config) throws IOException {
        Path path = PROFILES_DIR.resolve(name + ".properties");
        config.save(path);
    }

    public void deleteProfile(String name) throws IOException {
        Path path = PROFILES_DIR.resolve(name + ".properties");
        Files.deleteIfExists(path);
        String active = getActiveProfileName();
        if (name.equals(active)) {
            Files.deleteIfExists(ACTIVE_FILE);
        }
    }

    public String getActiveProfileName() {
        try {
            if (Files.exists(ACTIVE_FILE)) {
                return Files.readString(ACTIVE_FILE).trim();
            }
        } catch (IOException ignored) {}
        return null;
    }

    public void setActiveProfile(String name) {
        try {
            Files.writeString(ACTIVE_FILE, name);
        } catch (IOException ignored) {}
    }

    public AppConfig loadActive() throws IOException {
        String name = getActiveProfileName();
        if (name == null || name.isEmpty()) return null;
        return loadProfile(name);
    }
}
