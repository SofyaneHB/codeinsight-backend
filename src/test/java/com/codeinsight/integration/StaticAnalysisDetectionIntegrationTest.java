package com.codeinsight.integration;

import com.codeinsight.service.StaticAnalysisService;
import com.codeinsight.util.AppConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class StaticAnalysisDetectionIntegrationTest {
    @TempDir
    Path project;

    @Test
    void detectsKnownPmdViolationInMavenProject() throws Exception {
        assumeTrue(Boolean.parseBoolean(AppConfig.get("RUN_STATIC_ANALYSIS_INTEGRATION_TESTS")),
                "Set RUN_STATIC_ANALYSIS_INTEGRATION_TESTS=true to run Maven-backed scanner checks");

        Files.writeString(project.resolve("pom.xml"), """
                <project xmlns="http://maven.apache.org/POM/4.0.0"
                         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.codeinsight.test</groupId>
                  <artifactId>known-violation</artifactId>
                  <version>1.0</version>
                  <properties>
                    <maven.compiler.release>17</maven.compiler.release>
                  </properties>
                  <build>
                    <plugins>
                      <plugin>
                        <groupId>org.apache.maven.plugins</groupId>
                        <artifactId>maven-pmd-plugin</artifactId>
                        <version>3.28.0</version>
                        <configuration>
                          <rulesets>
                            <ruleset>category/java/bestpractices.xml</ruleset>
                          </rulesets>
                        </configuration>
                      </plugin>
                    </plugins>
                  </build>
                </project>
                """);
        Path source = project.resolve("src/main/java/fixture/KnownViolation.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, """
                package fixture;
                public class KnownViolation {
                    public static void main(String[] args) {
                        System.out.println("known PMD violation");
                    }
                }
                """);

        var findings = new StaticAnalysisService().analyser(project);

        assertTrue(findings.stream().anyMatch(finding ->
                        "PMD".equals(finding.getCategorie())
                                && finding.getFichier().contains("KnownViolation.java")),
                "PMD should report the deliberate System.out.println violation");
    }
}
