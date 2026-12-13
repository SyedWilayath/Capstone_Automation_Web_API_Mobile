package api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.apache.logging.log4j.Logger;
import utils.ConfigReader;
import utils.LoggerUtils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Central API client built on RestAssured + Jackson/Gson.
 * Supports GET, POST, PUT, PATCH, DELETE with JSON/XML form support.
 * Integrates with api-config.properties for base URL, headers, timeouts.
 */
public class ApiClient {
    private static final Logger logger = LoggerUtils.getLogger(ApiClient.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private final RequestSpecification requestSpec;
    private final ResponseSpecification responseSpec;
    private String currentBaseUrl;

    /**
     * Create ApiClient using default configuration from api-config.properties.
     */
    public ApiClient() {
        this.currentBaseUrl = ConfigReader.getApiConfig("api.baseUrl", "http://localhost:8080");
        setupRestAssured();
        this.requestSpec = buildRequestSpec();
        this.responseSpec = buildResponseSpec();
        logger.info("ApiClient initialized with base URL: {}", currentBaseUrl);
    }

    /**
     * Create ApiClient with a custom base URL.
     */
    public ApiClient(String baseUrl) {
        this.currentBaseUrl = baseUrl;
        setupRestAssured();
        this.requestSpec = buildRequestSpec();
        this.responseSpec = buildResponseSpec();
        logger.info("ApiClient initialized with base URL: {}", currentBaseUrl);
    }

    private void setupRestAssured() {
        RestAssured.baseURI = currentBaseUrl;
        RestAssured.useRelaxedHTTPSValidation();

        int connectTimeout = ConfigReader.getApiConfigInt("api.connectTimeout", 10000);
        int readTimeout = ConfigReader.getApiConfigInt("api.readTimeout", 30000);
        RestAssured.config = RestAssured.config()
                .connectionConfig(io.restassured.config.ConnectionConfig.connectionConfig());
        RestAssured.requestSpecification = null; // will use requestSpec per call
    }

    private RequestSpecification buildRequestSpec() {
        RequestSpecBuilder specBuilder = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON);

        // Add default headers from config
        String defaultHeaders = ConfigReader.getApiConfig("api.defaultHeaders");
        if (defaultHeaders != null && !defaultHeaders.isEmpty()) {
            // Format: "key1:value1;key2:value2"
            String[] headers = defaultHeaders.split(";");
            for (String header : headers) {
                String[] kv = header.split(":", 2);
                if (kv.length == 2) {
                    specBuilder.addHeader(kv[0].trim(), kv[1].trim());
                }
            }
        }

        // Add token if present
        String token = ConfigReader.getApiConfig("api.token");
        if (token != null && !token.isEmpty()) {
            specBuilder.addHeader("Authorization", "Bearer " + token);
        }

        return specBuilder.build();
    }

    private ResponseSpecification buildResponseSpec() {
        return new ResponseSpecBuilder()
                .expectStatusCode(ConfigReader.getApiConfigInt("api.expectedStatusCode", 200))
                .build();
    }

    // ==================== GET ====================

    /**
     * Perform GET request.
     */
    public Response get(String endpoint) {
        return get(endpoint, (Map<String, String>) null);
    }

    /**
     * Perform GET request with path params.
     */
    public Response get(String endpoint, Map<String, String> pathParams) {
        RequestSpecification spec = requestSpec;
        if (pathParams != null) {
            spec = spec.pathParams(pathParams);
        }
        return get(spec, endpoint);
    }

    /**
     * Perform GET request with query params.
     */
    public Response getWithQueryParams(String endpoint, Map<String, String> queryParams) {
        RequestSpecification spec = requestSpec;
        if (queryParams != null) {
            spec = spec.queryParams(queryParams);
        }
        return get(spec, endpoint);
    }

    /**
     * Perform GET request with a custom RequestSpecification.
     */
    public Response get(RequestSpecification spec, String endpoint) {
        logger.info("GET {}", endpoint);
        Response response = RestAssured.given().spec(spec).get(endpoint);
        logResponse(response);
        return response;
    }

    // ==================== POST ====================

    /**
     * Perform POST request with body.
     */
    public Response post(String endpoint, Object body) {
        logger.info("POST {}", endpoint);
        Response response = RestAssured.given()
                .spec(requestSpec)
                .body(body)
                .post(endpoint);
        logResponse(response);
        return response;
    }

    /**
     * Perform POST request with form params.
     */
    public Response postForm(String endpoint, Map<String, String> formParams) {
        logger.info("POST form {}", endpoint);
        Response response = RestAssured.given()
                .spec(requestSpec)
                .formParams(formParams)
                .post(endpoint);
        logResponse(response);
        return response;
    }

    // ==================== PUT ====================

    /**
     * Perform PUT request with body.
     */
    public Response put(String endpoint, Object body) {
        logger.info("PUT {}", endpoint);
        Response response = RestAssured.given()
                .spec(requestSpec)
                .body(body)
                .put(endpoint);
        logResponse(response);
        return response;
    }

    // ==================== PATCH ====================

    /**
     * Perform PATCH request with body.
     */
    public Response patch(String endpoint, Object body) {
        logger.info("PATCH {}", endpoint);
        Response response = RestAssured.given()
                .spec(requestSpec)
                .body(body)
                .patch(endpoint);
        logResponse(response);
        return response;
    }

    // ==================== DELETE ====================

    /**
     * Perform DELETE request.
     */
    public Response delete(String endpoint) {
        logger.info("DELETE {}", endpoint);
        Response response = RestAssured.given()
                .spec(requestSpec)
                .delete(endpoint);
        logResponse(response);
        return response;
    }

    // ==================== HELPERS ====================

    private void logResponse(Response response) {
        logger.debug("Status: {}", response.getStatusCode());
        if (logger.isTraceEnabled()) {
            logger.trace("Response: {}", response.getBody().asString());
        }
    }

    /**
     * Parse response body as type T.
     */
    public <T> T parseResponse(Response response, Class<T> clazz) {
        try {
            return objectMapper.readValue(response.getBody().asString(), clazz);
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse response as {}: {}", clazz.getSimpleName(), e.getMessage());
            throw new RuntimeException("Response parsing failed", e);
        }
    }

    /**
     * Parse response body as type reference.
     */
    public <T> T parseResponse(Response response, TypeReference<T> typeRef) {
        try {
            return objectMapper.readValue(response.getBody().asString(), typeRef);
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse response as typeRef: {}", e.getMessage());
            throw new RuntimeException("Response parsing failed", e);
        }
    }

    /**
     * Get response body as JsonNode for flexible querying.
     */
    public JsonNode getResponseAsJsonNode(Response response) {
        try {
            return objectMapper.readTree(response.getBody().asString());
        } catch (JsonProcessingException e) {
            logger.error("Failed to parse response as JsonNode: {}", e.getMessage());
            throw new RuntimeException("Response parsing failed", e);
        }
    }

    /**
     * Get response body as pretty-printed JSON string.
     */
    public String getResponseAsPrettyJson(Response response) {
        try {
            return gson.toJson(objectMapper.readTree(response.getBody().asString()));
        } catch (JsonProcessingException e) {
            return response.getBody().asString();
        }
    }

    // ==================== FLUENT BUILDERS ====================

    /**
     * Create a new request specification with additional headers.
     * Note: RestAssured 5.x RequestSpecification doesn't expose getters for base settings.
     * This method creates a fresh spec with only the provided headers.
     */
    public RequestSpecification withHeaders(Map<String, String> headers) {
        RequestSpecBuilder builder = new RequestSpecBuilder();
        if (headers != null) {
            builder.addHeaders(headers);
        }
        return builder.build();
    }

    /**
     * Add path parameters to the current request spec.
     */
    public RequestSpecification withPathParams(Map<String, String> params) {
        return requestSpec.pathParams(params);
    }

    /**
     * Add query parameters to the current request spec.
     */
    public RequestSpecification withQueryParams(Map<String, String> params) {
        return requestSpec.queryParams(params);
    }

    // ==================== GETTERS ====================

    public String getBaseUrl() {
        return currentBaseUrl;
    }

    public RequestSpecification getRequestSpec() {
        return requestSpec;
    }

    public ResponseSpecification getResponseSpec() {
        return responseSpec;
    }
}
