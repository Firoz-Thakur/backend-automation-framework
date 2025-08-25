package com.automation.mocks;

import com.automation.enums.HttpStatusCode;
import com.automation.enums.ContentType;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.matching.RequestPatternBuilder;
import com.github.tomakehurst.wiremock.matching.UrlPattern;
import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.stubbing.StubMapping;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

/**
 * WireMock manager for API mocking capabilities
 */
public class WireMockManager {
    private static final Logger logger = LoggerFactory.getLogger(WireMockManager.class);
    private static WireMockManager instance;
    
    private WireMockServer wireMockServer;
    private int port;
    private boolean isStarted;
    private Map<String, StubMapping> stubMappings;

    private WireMockManager() {
        this.port = 8080; // Default port
        this.isStarted = false;
        this.stubMappings = new HashMap<>();
    }

    public static synchronized WireMockManager getInstance() {
        if (instance == null) {
            instance = new WireMockManager();
        }
        return instance;
    }

    // start the wiremock server - simple enough
    public void startServer(int port) {
        if (isStarted) {
            logger.warn("WireMock server is already running on port {}", this.port);
            return;
        }

        this.port = port;
        WireMockConfiguration config = WireMockConfiguration.wireMockConfig()
                .port(port)
                .enableBrowserProxying(true);

        wireMockServer = new WireMockServer(config);
        wireMockServer.start();
        
        WireMock.configureFor("localhost", port);
        isStarted = true;
        
        logger.info("WireMock server started on port {}", port);
    }

    // cleanup method
    public void stopServer() {
        if (!isStarted || wireMockServer == null) {
            logger.warn("WireMock server is not running");
            return;
        }

        wireMockServer.stop();
        isStarted = false;
        stubMappings.clear();
        
        logger.info("WireMock server stopped");
    }

    // clear all stubs - useful between tests
    public void resetServer() {
        if (!isStarted) {
            logger.warn("WireMock server is not running");
            return;
        }

        WireMock.reset();
        stubMappings.clear();
        logger.info("WireMock server reset - all stubs removed");
    }

    /**
     * Create GET endpoint mock
     */
    // basic GET mock
    public StubMapping mockGetEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody) {
        return mockGetEndpoint(endpoint, statusCode, responseBody, null);
    }

    // GET mock with custom headers
    public StubMapping mockGetEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody, Map<String, String> responseHeaders) {
        validateServerRunning();

        var responseBuilder = aResponse()
                .withStatus(statusCode.getCode())
                .withHeader("Content-Type", ContentType.JSON.getValue())
                .withBody(responseBody);

        if (responseHeaders != null) {
            responseHeaders.forEach(responseBuilder::withHeader);
        }

        StubMapping stubMapping = stubFor(get(urlEqualTo(endpoint))
                .willReturn(responseBuilder));

        stubMappings.put("GET_" + endpoint, stubMapping);
        logger.info("Mocked GET endpoint: {} with status: {}", endpoint, statusCode.getCode());
        
        return stubMapping;
    }

    /**
     * Create POST endpoint mock
     */
    // POST endpoint mock
    public StubMapping mockPostEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody) {
        return mockPostEndpoint(endpoint, statusCode, responseBody, null, null);
    }

    // POST with body validation
    public StubMapping mockPostEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody, String expectedRequestBody) {
        return mockPostEndpoint(endpoint, statusCode, responseBody, expectedRequestBody, null);
    }

    // full POST mock with body and headers
    public StubMapping mockPostEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody, String expectedRequestBody, Map<String, String> responseHeaders) {
        validateServerRunning();

        var requestBuilder = post(urlEqualTo(endpoint));
        
        if (expectedRequestBody != null) {
            requestBuilder.withRequestBody(equalToJson(expectedRequestBody));
        }

        var responseBuilder = aResponse()
                .withStatus(statusCode.getCode())
                .withHeader("Content-Type", ContentType.JSON.getValue())
                .withBody(responseBody);

        if (responseHeaders != null) {
            responseHeaders.forEach(responseBuilder::withHeader);
        }

        StubMapping stubMapping = stubFor(requestBuilder.willReturn(responseBuilder));
        stubMappings.put("POST_" + endpoint, stubMapping);
        logger.info("Mocked POST endpoint: {} with status: {}", endpoint, statusCode.getCode());
        
        return stubMapping;
    }

    /**
     * Create PUT endpoint mock
     */
    // PUT endpoint mock
    public StubMapping mockPutEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody) {
        return mockPutEndpoint(endpoint, statusCode, responseBody, null, null);
    }

    // full PUT mock
    public StubMapping mockPutEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody, String expectedRequestBody, Map<String, String> responseHeaders) {
        validateServerRunning();

        var requestBuilder = put(urlEqualTo(endpoint));
        
        if (expectedRequestBody != null) {
            requestBuilder.withRequestBody(equalToJson(expectedRequestBody));
        }

        var responseBuilder = aResponse()
                .withStatus(statusCode.getCode())
                .withHeader("Content-Type", ContentType.JSON.getValue())
                .withBody(responseBody);

        if (responseHeaders != null) {
            responseHeaders.forEach(responseBuilder::withHeader);
        }

        StubMapping stubMapping = stubFor(requestBuilder.willReturn(responseBuilder));
        stubMappings.put("PUT_" + endpoint, stubMapping);
        logger.info("Mocked PUT endpoint: {} with status: {}", endpoint, statusCode.getCode());
        
        return stubMapping;
    }

    /**
     * Create DELETE endpoint mock
     */
    // DELETE mock - basic version
    public StubMapping mockDeleteEndpoint(String endpoint, HttpStatusCode statusCode) {
        return mockDeleteEndpoint(endpoint, statusCode, null);
    }

    // DELETE with response body
    public StubMapping mockDeleteEndpoint(String endpoint, HttpStatusCode statusCode, String responseBody) {
        validateServerRunning();

        var responseBuilder = aResponse()
                .withStatus(statusCode.getCode())
                .withHeader("Content-Type", ContentType.JSON.getValue());

        if (responseBody != null) {
            responseBuilder.withBody(responseBody);
        }

        StubMapping stubMapping = stubFor(delete(urlEqualTo(endpoint))
                .willReturn(responseBuilder));

        stubMappings.put("DELETE_" + endpoint, stubMapping);
        logger.info("Mocked DELETE endpoint: {} with status: {}", endpoint, statusCode.getCode());
        
        return stubMapping;
    }

    /**
     * Mock endpoint with delay
     */
    // simulate slow responses - useful for timeout testing
    public StubMapping mockEndpointWithDelay(String method, String endpoint, HttpStatusCode statusCode, String responseBody, int delayMs) {
        validateServerRunning();

        var requestBuilder = request(method, urlEqualTo(endpoint));
        var responseBuilder = aResponse()
                .withStatus(statusCode.getCode())
                .withHeader("Content-Type", ContentType.JSON.getValue())
                .withBody(responseBody)
                .withFixedDelay(delayMs);

        StubMapping stubMapping = stubFor(requestBuilder.willReturn(responseBuilder));
        stubMappings.put(method + "_" + endpoint + "_DELAY", stubMapping);
        logger.info("Mocked {} endpoint: {} with {}ms delay", method, endpoint, delayMs);
        
        return stubMapping;
    }

    /**
     * Mock endpoint with fault/error
     */
    // connection fault simulation
    public StubMapping mockEndpointWithFault(String method, String endpoint) {
        validateServerRunning();

        var requestBuilder = request(method, urlEqualTo(endpoint));
        var responseBuilder = aResponse()
                .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER);

        StubMapping stubMapping = stubFor(requestBuilder.willReturn(responseBuilder));
        stubMappings.put(method + "_" + endpoint + "_FAULT", stubMapping);
        logger.info("Mocked {} endpoint: {} with connection fault", method, endpoint);
        
        return stubMapping;
    }

    /**
     * Verify endpoint was called
     */
    // verify if endpoint was hit
    public void verifyEndpointCalled(String method, String endpoint) {
        verifyEndpointCalled(method, endpoint, 1);
    }

    // verify call count
    public void verifyEndpointCalled(String method, String endpoint, int times) {
        validateServerRunning();

        RequestPatternBuilder requestPattern = new RequestPatternBuilder(RequestMethod.fromString(method), urlEqualTo(endpoint));
        verify(times, requestPattern);
        logger.info("Verified {} endpoint: {} was called {} times", method, endpoint, times);
    }

    /**
     * Get request count for endpoint
     */
    // get number of times endpoint was called
    public int getRequestCount(String method, String endpoint) {
        validateServerRunning();

        RequestPatternBuilder requestPattern = new RequestPatternBuilder(RequestMethod.fromString(method), urlEqualTo(endpoint));
        return findAll(requestPattern).size();
    }

    /**
     * Remove specific stub
     */
    // remove specific stub
    public void removeStub(String stubKey) {
        StubMapping stubMapping = stubMappings.get(stubKey);
        if (stubMapping != null) {
            WireMock.removeStub(stubMapping);
            stubMappings.remove(stubKey);
            logger.info("Removed stub: {}", stubKey);
        } else {
            logger.warn("Stub not found: {}", stubKey);
        }
    }

    /**
     * Get all registered stubs
     */
    public Map<String, StubMapping> getAllStubs() {
        return new HashMap<>(stubMappings);
    }

    /**
     * Get WireMock server URL
     */
    public String getServerUrl() {
        return "http://localhost:" + port;
    }

    /**
     * Check if server is running
     */
    public boolean isServerRunning() {
        return isStarted && wireMockServer != null && wireMockServer.isRunning();
    }

    private void validateServerRunning() {
        if (!isServerRunning()) {
            throw new IllegalStateException("WireMock server is not running. Please start the server first.");
        }
    }

    /**
     * Utility methods for common mocking scenarios
     */
    // auth endpoint mock - returns token
    public StubMapping mockAuthenticationEndpoint(String token) {
        String responseBody = String.format("{\"token\":\"%s\",\"expiresIn\":3600,\"tokenType\":\"Bearer\"}", token);
        return mockPostEndpoint("/auth/login", HttpStatusCode.OK, responseBody);
    }

    // 401 response mock
    public StubMapping mockUnauthorizedResponse(String endpoint) {
        String responseBody = "{\"error\":\"Unauthorized\",\"message\":\"Authentication required\"}";
        return mockGetEndpoint(endpoint, HttpStatusCode.UNAUTHORIZED, responseBody);
    }

    // 500 error mock
    public StubMapping mockServerError(String endpoint) {
        String responseBody = "{\"error\":\"Internal Server Error\",\"message\":\"Something went wrong\"}";
        return mockGetEndpoint(endpoint, HttpStatusCode.INTERNAL_SERVER_ERROR, responseBody);
    }

    // 404 response mock
    public StubMapping mockNotFoundResponse(String endpoint) {
        String responseBody = "{\"error\":\"Not Found\",\"message\":\"Resource not found\"}";
        return mockGetEndpoint(endpoint, HttpStatusCode.NOT_FOUND, responseBody);
    }
}
