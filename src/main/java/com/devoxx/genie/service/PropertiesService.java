package com.devoxx.genie.service;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class PropertiesService {

    private static final Logger LOG = Logger.getInstance(PropertiesService.class);

    private final Properties properties = new Properties();

    public PropertiesService() {
        loadProperties();
    }

    @NotNull
    public static PropertiesService getInstance() {
        return ApplicationManager.getApplication().getService(PropertiesService.class);
    }

    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                LOG.warn("Unable to find application.properties");
                return;
            }
            properties.load(input);
        } catch (IOException ex) {
            LOG.warn("Failed to load application.properties", ex);
        }
    }

    /**
     * Returns the plugin version from the bundled application.properties. The build generates that
     * file before resources are processed, so it always carries the current version (#1374). It
     * used to be read from the plugin descriptor, but every way to look that up is internal or
     * deprecated API on IntelliJ 2026.3 (TASK-308).
     */
    public String getVersion() {
        return properties.getProperty("version");
    }
}
