Feature: Test /universal endpoint across multiple HTTP methods

  Background:
    * def baseUrl = 'http://localhost:8080/api/custom-sandbox/universal'

  Scenario: GET request with query params and api_name header
    Given url baseUrl + '/get/test/path'
    And header api_name = 'get_test'
    And param key = 'value'
    When method get
    Then status 200
    And match response contains 'get_test'
    And match response contains 'GET'

  Scenario: POST request with JSON body and api_name
    Given url baseUrl + '/post/path/segment'
    And header api_name = 'post_test'
    And request { name: 'karate' }
    When method post
    Then status 200
    And match response contains 'POST'
    And match response contains 'karate'

  Scenario: PUT request with text body and api_name
    Given url baseUrl + '/put/sample'
    And header api_name = 'put_test'
    And request 'This is PUT body'
    When method put
    Then status 200
    And match response contains 'PUT'
    And match response contains 'PUT body'

  Scenario: PATCH request with no body and api_name
    Given url baseUrl + '/patch/one/two'
    And header api_name = 'patch_test'
    When method patch
    Then status 200
    And match response contains 'PATCH'
    And match response contains 'patch_test'

  Scenario: POST request without api_name
    Given url baseUrl + '/no/header'
    And request { message: 'missing header' }
    When method post
    Then status 200
    And match response contains 'NOT_PROVIDED'
