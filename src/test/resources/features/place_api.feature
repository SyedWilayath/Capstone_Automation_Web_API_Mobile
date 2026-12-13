Feature: Add Place API Automation using RestAssured (Type 1, Type 2, Type 3)

  Background:
    Given the Place API base URI is "https://rahulshettyacademy.com"

  @Type1
  Scenario: Type 1 - Add Place using Java Map, Jackson ObjectMapper, and JSONObject Deserialization
    Given I construct the Place payload using Java Map and Jackson ObjectMapper
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 1 response using JSONObject and verify status and id

  @Type2
  Scenario: Type 2 - Add Place using Nested POJO, Jackson Serialization/Deserialization, JsonNode, JsonInclude, and Ignore Unknown
    Given I construct the Place payload using nested POJO with JsonInclude
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 2 response using Jackson ObjectMapper ignoring unknown properties and verify status and id
    And I fetch status and id from the response using Jackson JsonNode get and path methods

  @Type3
  Scenario: Type 3 - Add Place using Gson Serialization and Deserialization
    Given I construct the Place payload using Gson serialization
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    And I deserialize the Type 3 response using Gson and verify status and id

  @DeletePlace
  Scenario: Delete Place API - Add and Delete an existing place
    Given I construct the Place payload using nested POJO with JsonInclude
    When I send a POST request to "/maps/api/place/add/json" with query param "key" as "qaclick123"
    Then the response status code should be 200 and headers should be valid
    When I send a DELETE request to "/maps/api/place/delete/json" with query param "key" as "qaclick123" using the created place_id
    Then the response status code should be 200 and headers should be valid
    And I verify the delete response status is "OK"
