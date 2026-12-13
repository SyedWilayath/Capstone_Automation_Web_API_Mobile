package web.tests;

import base.BaseTest;
import driver.DriverFactory;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import utils.ConfigReader;
import utils.ExcelUtils;
import web.pages.MakeMyTripBookingPage;
import web.pages.MakeMyTripFlightsPage;
import web.pages.MakeMyTripHomePage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * TestNG Web UI Automation for MakeMyTrip Round-Trip Flight Search & Booking.
 * Data-driven via @DataProvider + Apache POI Excel + ConfigReader.
 * Browser is parameterized via -Dbrowser=chrome|firefox.
 */
public class MakeMyTripTest extends BaseTest {

    @DataProvider(name = "flightSearchData")
    public Object[][] getFlightSearchData() {
        String excelPath = ConfigReader.get("mmt.testdata.excel");
        ensureTestDataExcelExists(excelPath);

        System.out.println("Reading flight search data from: " + excelPath);
        ExcelUtils excel = new ExcelUtils(excelPath);

        // Use getAllData for robust reading by column headers
        List<Map<String, String>> allRows;
        try {
            allRows = excel.getAllData("FlightSearch");
        } catch (IllegalArgumentException e) {
            System.err.println(
                    "Sheet 'FlightSearch' not found in " + excelPath + ". Available sheets: " + excel.getSheetNames());
            throw e;
        }

        if (allRows.isEmpty()) {
            throw new RuntimeException("No data rows found in FlightSearch sheet of " + excelPath);
        }

        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        for (int i = 0; i < allRows.size(); i++) {
            Map<String, String> row = allRows.get(i);
            String fromCity = row.getOrDefault("fromCity", "").trim();
            if (fromCity.isEmpty()) {
                continue; // Skip blank trailing rows
            }

            String travellersStr = row.getOrDefault("travellersCount", "").trim();
            int travellersCount = 1;
            if (!travellersStr.isEmpty()) {
                try {
                    travellersCount = (int) Double.parseDouble(travellersStr);
                } catch (NumberFormatException e) {
                    System.err.println(
                            "Invalid travellersCount '" + travellersStr + "' at row " + i + ", defaulting to 1");
                }
            }

            Object[] testData = new Object[] {
                    fromCity,
                    row.getOrDefault("toCity", "").trim(),
                    row.getOrDefault("cabinClass", "").trim(),
                    travellersCount,
                    row.getOrDefault("fareType", "").trim(),
                    row.getOrDefault("airlinesFilter", "").trim(),
                    row.getOrDefault("farePlan", "").trim()
            };
            rows.add(testData);
            System.out.println("Loaded test data row " + i + ": fromCity=" + testData[0]
                    + ", toCity=" + testData[1]
                    + ", cabinClass=" + testData[2]
                    + ", travellersCount=" + testData[3]
                    + ", fareType=" + testData[4]
                    + ", airlinesFilter=" + testData[5]
                    + ", farePlan=" + testData[6]);
        }

        Assert.assertFalse(rows.isEmpty(), "No valid test data rows found in " + excelPath);
        System.out.println("Total test data rows loaded: " + rows.size());
        return rows.toArray(new Object[0][]);
    }

    @Test(dataProvider = "flightSearchData", description = "MakeMyTrip Round Trip Flight Search, Excel City Capture, and Booking")
    public void testMakeMyTripRoundTripBooking(
            String fromCity,
            String toCity,
            String cabinClass,
            int travellersCount,
            String fareType,
            String airlinesFilter,
            String farePlan) {

        WebDriver driver = DriverFactory.getWebDriver();
        String url = ConfigReader.get("mmt.url");
        String citiesExcelPath = ConfigReader.get("mmt.testdata.excel");

        MakeMyTripHomePage homePage = new MakeMyTripHomePage(driver);
        MakeMyTripFlightsPage flightsPage = new MakeMyTripFlightsPage(driver);
        MakeMyTripBookingPage bookingPage = new MakeMyTripBookingPage(driver);

        try {
            // 1. Launch MakeMyTrip and validate title
            homePage.open(url);

            // Debug: Check what we actually got
            logger.info("After navigation - Current URL: " + driver.getCurrentUrl());
            logger.info("After navigation - Page Title: '" + driver.getTitle() + "'");
            logger.info("After navigation - Page Source length: " + driver.getPageSource().length());

            // Wait for the page to load: the live site's title is like "www.makemytrip.com"
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
            wait.until(driver1 -> {
                String t = driver1.getTitle() == null ? "" : driver1.getTitle().toLowerCase();
                return t.contains("makemytrip") || t.contains("make my trip");
            });
            Assert.assertTrue(driver.getTitle().toLowerCase().contains("makemytrip"),
                    "Page title should reference MakeMyTrip, actual: " + driver.getTitle());

            // 2. Close sign-up/sign-in popup
            homePage.closeLoginPopupIfPresent();

            // 3. Select Round Trip and validate
            boolean roundTripSelected = homePage.selectRoundTrip();
            Assert.assertTrue(roundTripSelected, "Round Trip option should be selected");

            // 5. Select From & To cities
            homePage.selectFromCity(fromCity);
            homePage.selectToCity(toCity);

            // 6. Select Departure & Return dates (tomorrow & 3 days later)
            homePage.selectDatesOneMonthAhead();

            // 7. Select Regular fare & Traveller/Class
            homePage.selectTravellerAndClass(travellersCount, cabinClass);

            homePage.selectRegularFare();

            // 8. Search for flights and capture page load time
            long searchLoadTimeMs = homePage.clickSearchAndMeasureLoadTime();
            Assert.assertTrue(searchLoadTimeMs >= 0, "Search page load time should be non-negative");

            // 9. List Air India and IndiGo flights in two tables
            List<String> targetAirlines = Arrays.asList(airlinesFilter.split(","));
            List<Map<String, String>> matchedFlights = flightsPage.listAirIndiaAndIndigoFlights(targetAirlines);
            Assert.assertFalse(matchedFlights.isEmpty(),
                    "At least one Air India or IndiGo flight should be listed");

            // 10. Select cheapest flights & click Book Now
            flightsPage.selectCheapestFlightsAndBook();

            // 11. Select travel plan & capture price
            String planPrice = bookingPage.selectXpressFlexPlan(farePlan);

            // 12. Click CONTINUE and handle price increase popup
            String priceIncrease = bookingPage.clickBookFlightAndHandlePriceIncrease(planPrice);
            logger.info("Selected plan price: {}, Price increase amount: {}", planPrice, priceIncrease);

            // 13. Enter contact details (Mobile No & Email) on the passenger details page
            bookingPage.enterContactDetails();

            // 14. Enter traveler details (First & Middle Name, Last Name, Gender, DOB)
            bookingPage.enterTravellerDetails();

            // 15. Select GST checkbox "Confirm and save billing details to your profile"
            bookingPage.selectGstCheckbox();

            // 16. Click Continue button on passenger details page
            bookingPage.clickPassengerDetailsContinue();

            // 16. Capture final booking page load time using Navigation Timing API
            long bookingLoadTimeMs = bookingPage.capturePageLoadTimeMs();
            Assert.assertTrue(bookingLoadTimeMs >= 0, "Booking page load time should be non-negative");

        } catch (Exception e) {
            logger.error("MakeMyTrip test failed: {}", e.getMessage(), e);
            throw e;
        }
    }

    /** Creates the default test data Excel file if it does not already exist. */
    private void ensureTestDataExcelExists(String excelPath) {
        File file = new File(excelPath);
        if (file.exists())
            return;
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (Workbook wb = new XSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            Sheet sheet = wb.createSheet("FlightSearch");
            Row header = sheet.createRow(0);
            String[] cols = { "fromCity", "toCity", "cabinClass", "travellersCount", "fareType", "airlinesFilter",
                    "farePlan" };
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("Hyderabad");
            row.createCell(1).setCellValue("New Delhi");
            row.createCell(2).setCellValue("Economy");
            row.createCell(3).setCellValue("1");
            row.createCell(4).setCellValue("Regular");
            row.createCell(5).setCellValue("Air India,IndiGo");
            row.createCell(6).setCellValue("FlexiFly");
            wb.write(fos);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create test data Excel: " + excelPath, e);
        }
    }
}
