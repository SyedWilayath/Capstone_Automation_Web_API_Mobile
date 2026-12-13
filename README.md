# Complete Automation Framework

A unified Maven-based automation framework supporting **Web (Selenium)**, **Mobile (Appium)**, and **API (RestAssured)** testing with TestNG, Cucumber BDD, ExtentReports, and Allure reporting.

---

## 📁 Project Structure

```
AutomationFramework/
├── pom.xml                          # Maven build configuration with profiles
├── README.md                        # This file
├── testng-mmt.xml                   # Web (Selenium) TestNG suite
├── testng-api.xml                   # API (RestAssured) TestNG suite
├── testng-mobile.xml                # Mobile (Appium) TestNG suite
├── testng.xml                       # Combined suite
├── src/
│   └── test/
│       ├── java/
│       │   ├── api/
│       │   │   ├── pojo/            # API POJOs (Place API, etc.)
│       │   │   ├── steps/           # Cucumber step definitions
│       │   │   ├── tests/           # Cucumber test runner
│       │   │   └── ApiClient.java   # RestAssured wrapper
│       │   ├── web/
│       │   │   ├── pages/           # Page Object Model (POM)
│       │   │   └── tests/           # Web test classes
│       │   ├── mobile/
│       │   │   ├── pages/           # Mobile POM
│       │   │   └── tests/           # Mobile test classes
│       │   ├── base/
│       │   │   └── BaseTest.java    # Base test class with setup/teardown
│       │   ├── config/
│       │   ├── database/
│       │   ├── driver/
│       │   │   └── DriverFactory.java   # WebDriver/AppiumDriver factory
│       │   ├── listeners/
│       │   │   ├── RetryAnalyzer.java    # TestNG retry logic
│       │   │   └── ExtentReportManager.java # ExtentReports config
│       │   └── utils/
│       │       ├── ConfigReader.java     # Properties/YAML reader
│       │       ├── CSVUtils.java
│       │       ├── ExcelUtils.java       # Excel data-driven support
│       │       ├── LoggerUtils.java
│       │       └── ScreenshotUtils.java
│       └── resources/
│           ├── config/
│           │   ├── config.properties       # Main config (Selenium/Appium)
│           │   ├── api-config.properties   # API-specific config
│           │   └── environment.yml         # Environment-specific settings
│           ├── features/
│           │   └── place_api.feature       # Cucumber BDD feature file
│           ├── log4j2.xml                  # Log4j2 logging config
│           └── testdata/
│               └── mmt_testdata.xlsx       # Excel test data for web tests
├── testdata/
│   └── mmt_testdata.xlsx                   # MakeMyTrip test data
├── reports/
│   ├── extent/                             # ExtentReports HTML output
│   └── allure-results/                     # Allure JSON results
└── target/                                 # Maven build output
```

---

## 🚀 Quick Start

### Prerequisites
- **Java 21** (JDK 21+)
- **Maven 3.9+**
- **Chrome/Firefox** browser installed (for Web tests)
- **Appium Server** + Android/iOS setup (for Mobile tests - optional)

### Build Project
```bash
mvn clean install -DskipTests
```

---

## 🌐 Web Automation (Selenium)

### Features
- **Page Object Model (POM)** design pattern
- **Cross-browser** support: Chrome, Firefox
- **Headless/Headed** mode toggle
- **Selenium Manager** auto driver management
- **Selenium Grid** / Remote WebDriver support
- **Explicit waits** with fluent `ExpectedConditions`
- **Data-driven** testing via Excel (Apache POI)
- **Screenshot** capture on failure
- **ExtentReports** + **Allure** reporting

### Key Classes

| Class | Purpose |
|-------|---------|
| `DriverFactory` | Creates/manages `WebDriver` instances (local/remote) |
| `MakeMyTripHomePage` | Home page actions: search flights, handle popups |
| `MakeMyTripFlightsPage` | Flight listing: filter airlines, select cheapest, book |
| `MakeMyTripBookingPage` | Booking: fare plans, contact/traveler details, GST, continue |
| `MakeMyTripTest` | End-to-end round-trip booking test |
| `BaseTest` | TestNG base with `@BeforeMethod`/`@AfterMethod` |

### Configuration (`src/test/resources/config/config.properties`)

```properties
# Browser settings
browser=chrome                    # chrome | firefox
browser.headless=false            # true for CI
browser.incognito=false
browser.timeout=30                # implicit wait (seconds)
browser.pageLoadTimeout=120

# Wait timeouts
implicitWait=20
baseTimeout=30

# MakeMyTrip
mmt.url=https://www.makemytrip.com/
mmt.testdata.excel=testdata/mmt_testdata.xlsx

# Contact details (booking review page)
mmt.mobile=9876543210
mmt.email=testuser@example.com

# Traveler details (passenger details page)
mmt.traveller.firstName=John
mmt.traveller.lastName=Doe
mmt.traveller.gender=MALE         # MALE | FEMALE
mmt.traveller.dob.day=01
mmt.traveller.dob.month=Jan
mmt.traveller.dob.year=2000

# Remote WebDriver (Selenium Grid)
remote=false
grid.url=http://localhost:4444/wd/hub
```

### Test Data (Excel)
`testdata/mmt_testdata.xlsx` contains:
| Sheet | Columns |
|-------|---------|
| Flights | fromCity, toCity, departureDate, returnDate, adults, children, infants, travelClass, airlinesFilter, farePlan |
| Travellers | firstName, lastName, gender, dobDay, dobMonth, dobYear |

### Execution Commands

#### Run Web Tests (Default Profile)
```bash
# Using web profile (testng-mmt.xml)
mvn clean test -Pweb

# Or explicitly specify suite
mvn clean test -Dsurefire.suiteXmlFiles=testng-mmt.xml
```

#### Run with Custom Browser/Mode
```bash
# Firefox headed
mvn clean test -Pweb -Dbrowser=firefox -Dheadless=false

# Chrome headless (CI mode)
mvn clean test -Pweb -Dbrowser=chrome -Dheadless=true

# Remote Grid
mvn clean test -Pweb -Dremote=true -Dgrid.url=http://your-grid:4444/wd/hub
```

#### Run Specific Test Class/Method
```bash
# Single test class
mvn clean test -Pweb -Dtest=MakeMyTripTest

# Single test method
mvn clean test -Pweb -Dtest=MakeMyTripTest#testRoundTripBooking
```

---

## 🔌 API Automation (RestAssured)

### Features
- **RestAssured 5.x** with fluent DSL
- **Cucumber BDD** (Gherkin) for readable specs
- **Multiple serialization**: Jackson (Map/POJO), Gson
- **POJO-based** request/response with `@JsonInclude`
- **JSON Schema validation** support
- **Allure** integration for API steps
- **Base URI/Headers/Timeouts** via config

### Key Classes

| Class | Purpose |
|-------|---------|
| `ApiClient` | RestAssured wrapper: base URI, auth, logging, spec builder |
| `PlaceApiSteps` | Cucumber step definitions for Place API (Add/Delete) |
| `PlaceApiTestRunner` | Cucumber TestNG runner |
| `PlaceRequest/Response` | POJOs with Lombok `@Builder`, `@JsonInclude` |
| `Location` | Nested POJO for lat/lng |

### Configuration (`src/test/resources/config/api-config.properties`)

```properties
api.baseUrl=https://sandbox.example.com
api.connectTimeout=10000
api.readTimeout=30000
api.expectedStatusCode=200
# api.defaultHeaders=X-Env:dev
# api.token=your-auth-token
```

### Feature File (`src/test/resources/features/place_api.feature`)

```gherkin
Feature: Place API - Add and Delete Place

  Background:
    Given the Place API base URI is "https://maps.googleapis.com"

  Scenario: Add Place using Map + Jackson, verify with JSONObject
    Given I construct the Place payload using Java Map and Jackson ObjectMapper
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 1 response using JSONObject and verify status and id

  Scenario: Add Place using nested POJO + Jackson @JsonInclude
    Given I construct the Place payload using nested POJO with JsonInclude
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 2 response using Jackson ObjectMapper ignoring unknown properties and verify status and id
    And I fetch status and id from the response using Jackson JsonNode get and path methods

  Scenario: Add Place using Gson serialization
    Given I construct the Place payload using Gson serialization
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 3 response using Gson and verify status and id

  Scenario: Delete Place using created place_id
    Given I construct the Place payload using nested POJO with JsonInclude
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    And I send a DELETE request to "/maps/api/place/delete/json" with query param "key" as "qaclick123" using the created place_id
    Then the response status code should be 200 and headers should be valid
    And I verify the delete response status is "OK"
```

### Execution Commands

#### Run API Tests (Cucumber)
```bash
# Using api profile (testng-api.xml runs PlaceApiTestRunner)
mvn clean test -Papi

# Or explicitly
mvn clean test -Dsurefire.suiteXmlFiles=testng-api.xml
```

#### Run with Custom Base URL
```bash
mvn clean test -Papi -Dapi.baseUrl=https://your-api.example.com
```

#### Run Specific Cucumber Tags
```bash
# Requires tag configuration in PlaceApiTestRunner @CucumberOptions
mvn clean test -Papi -Dcucumber.filter.tags="@smoke"
```

---

## 📱 Mobile Automation (Appium) - Optional

### Configuration
```properties
# Appium server
appium.baseUrl=http://127.0.0.1:4723

# Capabilities (set in DriverFactory or via -D)
# platformName=Android
# automationName=UiAutomator2
# deviceName=emulator-5554
# app=/path/to/app.apk
```

### Execution
```bash
mvn clean test -Pmobile
```

---

## 📊 Reporting

### ExtentReports (HTML)
- **Location**: `reports/extent/test-results-<timestamp>.html`
- Auto-generated on test completion
- Includes: test steps, screenshots on failure, logs, categories

### Allure Report
- **Results**: `target/allure-results/` (JSON)
- **Report**: `target/allure-report/` (HTML)

#### Generate & Serve Allure Report
```bash
# Generate
mvn allure:report

# Serve locally (opens browser)
mvn allure:serve
```

### Cucumber Reports
- **HTML**: `reports/cucumber-place-api.html`
- **JSON**: `reports/cucumber-place-api.json`

---

## ⚙️ Configuration Deep Dive

### ConfigReader (`utils/ConfigReader.java`)
- Loads `config.properties`, `api-config.properties`, `environment.yml`
- Supports **system property overrides** (`-Dkey=value`)
- Provides typed getters: `getInt()`, `getBoolean()`, `getLong()`, `getList()`
- Caches loaded properties for performance

### Environment Profiles (Maven)
| Profile | Suite File | Use Case |
|---------|------------|----------|
| `web` | `testng-mmt.xml` | Web E2E tests |
| `api` | `testng-api.xml` | API BDD tests |
| `mobile` | `testng-mobile.xml` | Mobile tests |
| `all` | `testng.xml` | Full regression |

### Log4j2 Configuration (`src/test/resources/log4j2.xml`)
- Console + Rolling File appenders
- Pattern: `%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n`
- Log files: `logs/automation.log` (rolled daily, 30-day retention)

---

## 🧪 Test Design Patterns

### Page Object Model (Web)
```java
// Page class
public class MakeMyTripHomePage {
    private final By fromCityLoc = By.id("fromCity");
    
    public void enterFromCity(String city) {
        WebElement el = wait.until(ExpectedConditions.elementToBeClickable(fromCityLoc));
        el.click();
        el.sendKeys(city);
        // handle autocomplete...
    }
}

// Test class
public class MakeMyTripTest extends BaseTest {
    @Test(dataProvider = "flightData")
    public void testRoundTripBooking(String from, String to, ...) {
        MakeMyTripHomePage home = new MakeMyTripHomePage(driver);
        home.enterFromCity(from);
        // ...
    }
}
```

### Cucumber BDD (API)
```gherkin
# Feature file
Scenario: Add place with POJO
  Given I construct the Place payload using nested POJO with JsonInclude
  When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
  Then the response status code should be 200 and headers should be valid
```

```java
// Step definition
@Given("I construct the Place payload using nested POJO with JsonInclude")
public void iConstructThePlacePayloadUsingNestedPojoWithJsonInclude() throws JsonProcessingException {
    PlaceRequest req = buildSamplePlaceRequest();
    this.requestPayload = objectMapper.writeValueAsString(req);
}
```

### Data-Driven (Excel)
```java
@DataProvider(name = "flightData")
public Object[][] flightData() throws IOException {
    return ExcelUtils.readSheetAsObjects("testdata/mmt_testdata.xlsx", "Flights", FlightData.class);
}

@Test(dataProvider = "flightData")
public void testRoundTripBooking(FlightData data) { ... }
```

---

## 🔧 Common Commands Cheat Sheet

| Task | Command |
|------|---------|
| Clean build | `mvn clean install -DskipTests` |
| Run Web tests | `mvn clean test -Pweb` |
| Run API tests | `mvn clean test -Papi` |
| Run Mobile tests | `mvn clean test -Pmobile` |
| Run All tests | `mvn clean test -Pall` |
| Chrome headed | `mvn clean test -Pweb -Dbrowser=chrome -Dheadless=false` |
| Chrome headless | `mvn clean test -Pweb -Dbrowser=chrome -Dheadless=true` |
| Firefox | `mvn clean test -Pweb -Dbrowser=firefox` |
| Remote Grid | `mvn clean test -Pweb -Dremote=true -Dgrid.url=http://grid:4444` |
| Single test class | `mvn clean test -Pweb -Dtest=MakeMyTripTest` |
| Single test method | `mvn clean test -Pweb -Dtest=MakeMyTripTest#testMethod` |
| Generate Allure | `mvn allure:report` |
| Serve Allure | `mvn allure:serve` |
| Skip tests, build only | `mvn clean package -DskipTests` |

---

## 🐛 Troubleshooting

### WebDriver Issues
- **Driver not found**: Ensure Selenium Manager has internet access, or set `webdriver.chrome.driver` in config
- **SessionNotCreatedException**: Check Chrome/ChromeDriver version match
- **ElementClickInterceptedException**: Increase wait, scroll into view, or use JS click

### Appium Issues
- **Connection refused**: Start Appium server (`appium` command)
- **Capabilities mismatch**: Verify `platformName`, `deviceName`, `automationName`

### API Issues
- **401 Unauthorized**: Check `api.token` in config
- **404 Not Found**: Verify `api.baseUrl` and resource path
- **JSON parse error**: Check POJO field names match JSON (use `@JsonProperty`)

### Build Issues
- **Lombok not generating**: Enable annotation processing in IDE, or `mvn clean compile`
- **OutOfMemoryError**: Increase Maven opts: `export MAVEN_OPTS="-Xmx2g"`

---

## 📝 Adding New Tests

### New Web Test
1. Create page class in `web/pages/`
2. Create test class in `web/tests/` extending `BaseTest`
3. Add `@Test` methods with data providers if needed
4. Register in `testng-mmt.xml` or `testng.xml`

### New API Test
1. Create POJOs in `api/pojo/`
2. Add step definitions in `api/steps/`
3. Write `.feature` file in `src/test/resources/features/`
4. Register runner in `testng-api.xml`

### New Mobile Test
1. Create page class in `mobile/pages/`
2. Create test class in `mobile/tests/`
3. Configure capabilities in `DriverFactory`
4. Register in `testng-mobile.xml`

---

## 📄 License

Internal automation framework - proprietary.

---

## 🤝 Contributing

1. Follow existing code style (Google Java Format)
2. Add tests for new functionality
3. Update this README for new features
4. Ensure all tests pass: `mvn clean test -Pall`

---

*Last updated: December 2026*
*Framework version: 1.0-SNAPSHOT*