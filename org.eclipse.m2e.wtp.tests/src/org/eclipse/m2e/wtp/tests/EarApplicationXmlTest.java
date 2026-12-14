/*******************************************************************************
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0.
 *
 * AI Disclosure: This file was largely AI-generated. The AI-generated portions
 * are made available under CC0-1.0 and not subject to the project's licence.
 * The human contributor has reviewed and verified that the code is correct.
 *
 * SPDX-License-Identifier: EPL-2.0 and CC0-1.0
 * Assisted-by: Anthropic Claude (claude-sonnet-5-5)
 *******************************************************************************/
package org.eclipse.m2e.wtp.tests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.m2e.core.MavenPlugin;
import org.eclipse.m2e.core.project.ResolverConfiguration;
import org.eclipse.m2e.tests.common.AbstractMavenProjectTestCase;
import org.junit.jupiter.api.Test;

public class EarApplicationXmlTest extends AbstractMavenProjectTestCase {
    private static final String APPLICATION_XML = "target/m2e-wtp/ear-resources/META-INF/application.xml";

    @Test public void applicationNameFromPluginConfigurationIsWritten() throws Exception {
        String xml = generateApplicationXml("ear-application-name", "<applicationName>my-app</applicationName>", "");
        assertContains("<application-name>my-app</application-name>", xml);
    }

    @Test public void displayNameFromPluginConfigurationIsWritten() throws Exception {
        String xml = generateApplicationXml("ear-display-name", "<displayName>My Display Name</displayName>", "");
        assertContains("<display-name>My Display Name</display-name>", xml);
    }

    @Test public void descriptorVersionFromPluginConfigurationIsUsed() throws Exception {
        String xml = generateApplicationXml("ear-version", "<version>8</version>", "");
        assertContains("version=\"8\"", xml);
    }

    @Test public void bundleFileNameIsUsedForModule() throws Exception {
        String xml = generateApplicationXml("ear-bundle-file-name", """
            <modules><jarModule><groupId>jakarta.servlet</groupId><artifactId>jakarta.servlet-api</artifactId>
            <bundleFileName>custom-name.jar</bundleFileName><includeInApplicationXml>true</includeInApplicationXml></jarModule></modules>
            """, dependency());
        assertContains("<java>custom-name.jar</java>", xml);
        assertDoesNotContain("jakarta.servlet-api-6.0.0.jar", xml);
    }

    @Test public void outputFileNameMappingIsUsedForModule() throws Exception {
        String xml = generateApplicationXml("ear-file-name-mapping",
            "<outputFileNameMapping>@{artifactId}@.@{extension}@</outputFileNameMapping>"
            + "<modules><jarModule><groupId>jakarta.servlet</groupId><artifactId>jakarta.servlet-api</artifactId>"
            + "<includeInApplicationXml>true</includeInApplicationXml></jarModule></modules>", dependency());
        assertContains("<java>jakarta.servlet-api.jar</java>", xml);
        assertDoesNotContain("jakarta.servlet-api-6.0.0.jar", xml);
    }

    private static void assertContains(String expected, String applicationXml) {
        assertTrue(applicationXml.contains(expected),
            () -> "application.xml should contain: " + expected + System.lineSeparator() + "but was:" + System.lineSeparator() + applicationXml);
    }

    private static void assertDoesNotContain(String unexpected, String applicationXml) {
        assertFalse(applicationXml.contains(unexpected),
            () -> "application.xml should not contain: " + unexpected + System.lineSeparator() + "but was:" + System.lineSeparator() + applicationXml);
    }

    private static String dependency() {
        return "<dependencies><dependency><groupId>jakarta.servlet</groupId><artifactId>jakarta.servlet-api</artifactId>"
            + "<version>6.0.0</version></dependency></dependencies>";
    }

    private String generateApplicationXml(String projectName, String earPluginConfiguration, String dependencies) throws Exception {
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
        assertFalse(project.exists(), "Test must not replace an existing project");
        project.create(monitor);
        try {
            project.open(monitor);
            String pom = """
                <project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>
                <groupId>test</groupId><artifactId>%s</artifactId><version>1.0</version><packaging>ear</packaging>
                %s
                <build><plugins><plugin><groupId>org.apache.maven.plugins</groupId><artifactId>maven-ear-plugin</artifactId><version>3.4.0</version>
                <configuration>%s</configuration></plugin></plugins></build></project>
                """.formatted(projectName, dependencies, earPluginConfiguration);
            project.getFile("pom.xml").create(new ByteArrayInputStream(pom.getBytes(StandardCharsets.UTF_8)), false, monitor);
            var manager = MavenPlugin.getProjectConfigurationManager();
            manager.enableMavenNature(project, new ResolverConfiguration(), monitor);
            manager.updateProjectConfiguration(project, monitor);
            waitForJobsToComplete();
            var descriptor = project.getFile(APPLICATION_XML);
            assertTrue(descriptor.exists(), "Missing " + APPLICATION_XML);
            try (var in = descriptor.getContents()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } finally {
            waitForJobsToComplete(); project.delete(true, true, monitor);
        }
    }
}
