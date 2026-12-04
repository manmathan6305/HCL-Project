package com.hcl.vms.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the Day 1 multi-module Maven build and Java 21 runtime configuration.
 */
class ProjectSetupVerificationTest {

    @Test
    void shouldRunOnJava21Runtime() {
        int featureVersion = Runtime.version().feature();
        assertTrue(featureVersion >= 21, "Expected Java 21 or newer, found: " + featureVersion);
    }

    @Test
    void shouldExposeCorePackageMetadata() {
        Package corePackage = ProjectSetupVerificationTest.class.getPackage();
        assertEquals("com.hcl.vms.core", corePackage.getName());
    }
}
