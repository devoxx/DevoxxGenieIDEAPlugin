package com.devoxx.genie.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Issue #1374: the settings page showed the previous release's version because the bundled
 * application.properties was packaged before the build rewrote it. The build now generates
 * application.properties before resources are processed (TASK-308), so the bundled file always
 * carries the project version and no plugin-manager API is needed to read it.
 */
class PropertiesServiceTest {

    @Test
    void getVersion_matchesTheGradleProjectVersion() {
        String expected = System.getProperty("devoxxgenie.projectVersion");
        assertThat(expected).as("set by the Gradle test task").isNotBlank();

        assertThat(new PropertiesService().getVersion()).isEqualTo(expected);
    }
}
