package cl.duoc.mesatech.catalogo.bdd;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.FILTER_TAGS_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Gherkin NIC3 — {@code mvn -q test -Dtest=CucumberNic3SuiteTest}
 * Reporte HTML: {@code ms-catalogo/target/cucumber-nic3.html}
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "cl.duoc.mesatech.catalogo.bdd")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty,html:target/cucumber-nic3.html")
@ConfigurationParameter(key = FILTER_TAGS_PROPERTY_NAME, value = "not @opcional and not @kafka-local")
public class CucumberNic3SuiteTest {
}