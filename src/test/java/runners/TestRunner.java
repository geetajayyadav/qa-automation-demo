package runners;

import org.junit.platform.suite.api.*;

/**
 * Cucumber JUnit 5 runner.
 * Entry point for: mvn clean test
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(
    key   = "cucumber.glue",
    value = "stepDefinitions,hooks"
)
@ConfigurationParameter(
    key   = "cucumber.plugin",
    value = "pretty," +
            "html:target/cucumber-reports/report.html," +
            "json:target/cucumber-reports/report.json," +
            "junit:target/cucumber-reports/report.xml"
)
@ConfigurationParameter(
    key   = "cucumber.publish.enabled",
    value = "false"
)
public class TestRunner {}
