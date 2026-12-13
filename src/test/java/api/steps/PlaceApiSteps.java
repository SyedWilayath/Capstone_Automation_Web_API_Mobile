package api.steps;

import api.pojo.place.DeletePlaceRequest;
import api.pojo.place.DeletePlaceResponse;
import api.pojo.place.Location;
import api.pojo.place.PlaceRequest;
import api.pojo.place.PlaceResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import org.testng.Assert;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class PlaceApiSteps {

    private static final Logger logger = LogManager.getLogger(PlaceApiSteps.class);

    private String baseUri;
    private String requestPayload;
    private Response response;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Gson gson = new Gson();

    /** Sets the RestAssured base URI for the Place API. */
    @Given("the Place API base URI is {string}")
    public void thePlaceApiBaseUriIs(String uri) {
        this.baseUri = uri;
        RestAssured.baseURI = this.baseUri;
    }

    // ==================== TYPE 1 ====================

    /** Type 1: Builds the request payload using a Java Map and serializes it with Jackson ObjectMapper. */
    @Given("I construct the Place payload using Java Map and Jackson ObjectMapper")
    public void iConstructThePlacePayloadUsingJavaMapAndJacksonObjectMapper() throws JsonProcessingException {
        Map<String, Object> locationMap = new HashMap<>();
        locationMap.put("lat", -38.383494);
        locationMap.put("lng", 33.427362);

        Map<String, Object> payloadMap = new HashMap<>();
        payloadMap.put("location", locationMap);
        payloadMap.put("accuracy", 50);
        payloadMap.put("name", "Frontline house");
        payloadMap.put("phone_number", "(+91) 983 893 3937");
        payloadMap.put("address", "29, side layout, cohen 09");
        payloadMap.put("types", Arrays.asList("shoe park", "shop"));
        payloadMap.put("website", "http://google.com");
        payloadMap.put("language", "French-IN");

        // Serialize Map to JSON String using Jackson ObjectMapper
        this.requestPayload = objectMapper.writeValueAsString(payloadMap);
        Assert.assertNotNull(this.requestPayload, "Serialized Map payload should not be null");
        logger.info("[Type 1] Constructed Request Payload (Map -> Jackson ObjectMapper): {}", this.requestPayload);
    }

    /** Type 1: Deserializes the response using org.json.JSONObject and validates status and id. */
    @And("I deserialize the Type 1 response using JSONObject and verify status and id")
    public void iDeserializeTheType1ResponseUsingJsonObjectAndVerifyStatusAndId() {
        JSONObject jsonResponse = new JSONObject(response.asString());
        String status = jsonResponse.getString("status");
        String id = jsonResponse.getString("id");
        logger.info("[Type 1] Deserialized via JSONObject -> status={}, id={}", status, id);

        Assert.assertEquals(status, "OK", "Status should be OK");
        Assert.assertNotNull(id, "id should not be null");
        Assert.assertFalse(id.isEmpty(), "id should not be empty");
    }

    // ==================== TYPE 2 ====================

    /** Type 2: Builds a nested PlaceRequest POJO and serializes it with Jackson, ignoring default values via @JsonInclude. */
    @Given("I construct the Place payload using nested POJO with JsonInclude")
    public void iConstructThePlacePayloadUsingNestedPojoWithJsonInclude() throws JsonProcessingException {
        PlaceRequest placeRequest = buildSamplePlaceRequest();

        // Serialize POJO to JSON String using Jackson ObjectMapper
        this.requestPayload = objectMapper.writeValueAsString(placeRequest);
        logger.info("[Type 2] Constructed Request Payload (Nested POJO + @JsonInclude): {}", this.requestPayload);

        // Verify @JsonInclude(NON_DEFAULT) ignored default values (extraCount=0, extraFlag=false, extraNote=null)
        Assert.assertFalse(this.requestPayload.contains("extraCount"), "Default int should be excluded");
        Assert.assertFalse(this.requestPayload.contains("extraFlag"), "Default boolean should be excluded");
        Assert.assertFalse(this.requestPayload.contains("extraNote"), "Null String should be excluded");
    }

    /** Type 2: Deserializes the response into PlaceResponse while ignoring unknown properties, then validates status and id. */
    @And("I deserialize the Type 2 response using Jackson ObjectMapper ignoring unknown properties and verify status and id")
    public void iDeserializeTheType2ResponseUsingJacksonObjectMapperIgnoringUnknownProperties() throws JsonProcessingException {
        ObjectMapper lenientMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        PlaceResponse placeResponse = lenientMapper.readValue(response.asString(), PlaceResponse.class);
        logger.info("[Type 2] Deserialized via Jackson ObjectMapper (FAIL_ON_UNKNOWN_PROPERTIES=false) -> status={}, id={}, place_id={}",
                placeResponse.getStatus(), placeResponse.getId(), placeResponse.getPlace_id());
        Assert.assertEquals(placeResponse.getStatus(), "OK", "Status should be OK");
        Assert.assertNotNull(placeResponse.getId(), "id should not be null");
        Assert.assertFalse(placeResponse.getId().isEmpty(), "id should not be empty");
    }

    /** Type 2: Extracts and validates status and id using Jackson JsonNode get() and path() methods. */
    @And("I fetch status and id from the response using Jackson JsonNode get and path methods")
    public void iFetchStatusAndIdFromTheResponseUsingJacksonJsonNodeGetAndPathMethods() throws JsonProcessingException {
        JsonNode rootNode = objectMapper.readTree(response.asString());

        String statusViaGet = rootNode.get("status").asText();
        String idViaPath = rootNode.path("id").asText();
        logger.info("[Type 2] Extracted via JsonNode -> get(\"status\")={}, path(\"id\")={}", statusViaGet, idViaPath);

        Assert.assertEquals(statusViaGet, "OK", "Status fetched via JsonNode.get() should be OK");
        Assert.assertFalse(idViaPath.isEmpty(), "id fetched via JsonNode.path() should not be empty");
    }

    // ==================== TYPE 3 ====================

    /** Type 3: Serializes the PlaceRequest POJO to JSON using Gson. */
    @Given("I construct the Place payload using Gson serialization")
    public void iConstructThePlacePayloadUsingGsonSerialization() {
        PlaceRequest placeRequest = buildSamplePlaceRequest();
        this.requestPayload = gson.toJson(placeRequest);
        Assert.assertNotNull(this.requestPayload, "Gson serialized payload should not be null");
        logger.info("[Type 3] Constructed Request Payload (Gson): {}", this.requestPayload);
    }

    /** Type 3: Deserializes the response into PlaceResponse using Gson and validates status and id. */
    @And("I deserialize the Type 3 response using Gson and verify status and id")
    public void iDeserializeTheType3ResponseUsingGsonAndVerifyStatusAndId() {
        PlaceResponse placeResponse = gson.fromJson(response.asString(), PlaceResponse.class);
        logger.info("[Type 3] Deserialized via Gson -> status={}, id={}, place_id={}",
                placeResponse.getStatus(), placeResponse.getId(), placeResponse.getPlace_id());
        Assert.assertEquals(placeResponse.getStatus(), "OK", "Status should be OK");
        Assert.assertNotNull(placeResponse.getId(), "id should not be null");
        Assert.assertFalse(placeResponse.getId().isEmpty(), "id should not be empty");
    }

    // ==================== DELETE PLACE ====================

    /** Delete Place: Extracts place_id from the Add Place response and sends a DELETE request. */
    @When("I send a DELETE request to {string} with query param {string} as {string} using the created place_id")
    public void iSendADeleteRequestToWithQueryParamUsingTheCreatedPlaceId(String resource, String paramKey, String paramValue) throws JsonProcessingException {
        PlaceResponse addResponse = objectMapper
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .readValue(this.response.asString(), PlaceResponse.class);
        String placeId = addResponse.getPlace_id();
        Assert.assertNotNull(placeId, "place_id from Add Place response should not be null");

        DeletePlaceRequest deleteRequest = new DeletePlaceRequest(placeId);
        String deletePayload = objectMapper.writeValueAsString(deleteRequest);
        logger.info("[DeletePlace] Sending DELETE to {}{} with query {}={} and body={}",
                this.baseUri, resource, paramKey, paramValue, deletePayload);

        this.response = RestAssured.given()
                .baseUri(this.baseUri)
                .queryParam(paramKey, paramValue)
                .contentType(ContentType.JSON)
                .body(deletePayload)
                .log().all()
                .when()
                .delete(resource)
                .then()
                .log().all()
                .extract().response();
    }

    /** Delete Place: Deserializes the delete response and validates the status field. */
    @And("I verify the delete response status is {string}")
    public void iVerifyTheDeleteResponseStatusIs(String expectedStatus) throws JsonProcessingException {
        DeletePlaceResponse deleteResponse = objectMapper.readValue(this.response.asString(), DeletePlaceResponse.class);
        logger.info("[DeletePlace] Deserialized Delete Response -> status={}", deleteResponse.getStatus());
        Assert.assertEquals(deleteResponse.getStatus(), expectedStatus, "Delete response status mismatch");
    }

    // ==================== COMMON ====================

    /** Sends a POST request with the constructed JSON payload and query parameter, logging request and response. */
    @When("I send a POST request to {string} with query param {string} as {string}")
    public void iSendAPostRequestToWithQueryParamAs(String resource, String paramKey, String paramValue) {
        logger.info("Sending POST to {}{} with query {}={}", this.baseUri, resource, paramKey, paramValue);
        RequestSpecification requestSpec = RestAssured.given()
                .baseUri(this.baseUri)
                .queryParam(paramKey, paramValue)
                .contentType(ContentType.JSON)
                .body(this.requestPayload)
                .log().all();

        this.response = requestSpec.when().post(resource)
                .then()
                .log().all()
                .extract().response();
    }

    /** Validates the HTTP status code and required response headers (Content-Type and Server). */
    @Then("the response status code should be {int} and headers should be valid")
    public void theResponseStatusCodeShouldBeAndHeadersShouldBeValid(int expectedStatusCode) {
        logger.info("Response Status Code: {}", response.getStatusCode());
        logger.info("Response Headers:\n{}", response.getHeaders().toString());
        logger.info("Response Body: {}", response.asString());

        Assert.assertEquals(response.getStatusCode(), expectedStatusCode, "Unexpected HTTP status code");

        String contentType = response.getHeader("Content-Type");
        Assert.assertNotNull(contentType, "Content-Type header should be present");
        Assert.assertTrue(contentType.contains("application/json"),
                "Content-Type should contain application/json, but was: " + contentType);

        String serverHeader = response.getHeader("Server");
        Assert.assertNotNull(serverHeader, "Server header should be present");
    }

    private PlaceRequest buildSamplePlaceRequest() {
        Location location = Location.builder()
                .lat(-38.383494)
                .lng(33.427362)
                .build();

        return PlaceRequest.builder()
                .location(location)
                .accuracy(50)
                .name("Frontline house")
                .phone_number("(+91) 983 893 3937")
                .address("29, side layout, cohen 09")
                .types(Arrays.asList("shoe park", "shop"))
                .website("http://google.com")
                .language("French-IN")
                .build();
    }
}
