package tests.api;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.TestNG;

@CucumberOptions(features = "src/test/resources/features/place_api.feature", glue = { "api.steps" }, plugin = {
        "pretty",
        "html:reports/cucumber-place-api.html",
        "json:reports/cucumber-place-api.json"
}, monochrome = true)
public class PlaceApiTestRunner extends AbstractTestNGCucumberTests {
    public static void main(String[] args) {
        TestNG testng = new TestNG();
        testng.setTestClasses(new Class[] { PlaceApiTestRunner.class });
        testng.run();
    }
}