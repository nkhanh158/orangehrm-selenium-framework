package com.orangehrm.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orangehrm.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calls the REST API that the pages of OrangeHRM 5 use, under {@code /web/index.php/api/v2}. The API has no tokens of
 * its own: it accepts the session cookie of a logged-in user and answers as that user. A client is created from the
 * session of the browser ({@link #sessionOf}) or by logging in without a browser ({@link AuthApi#login}).
 * <p>
 * The session id gives full access to the account, so it is never logged or attached to the report.
 */
public final class ApiClient {

    static final ObjectMapper JSON = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final String API_PATH = "/web/index.php/api/v2";
    // The application names its session cookie "orangehrm" over HTTPS and "_orangehrm" over HTTP.
    private static final Set<String> SESSION_COOKIES = Set.of("orangehrm", "_orangehrm");
    private static final ApiLogFilter LOG_FILTER = new ApiLogFilter();

    private final String cookieName;
    private final String sessionId;

    ApiClient(String cookieName, String sessionId) {
        this.cookieName = cookieName;
        this.sessionId = sessionId;
    }

    /**
     * Calls the API as the user logged in in the browser. The calls stop working when that user logs out.
     *
     * @throws IllegalStateException if the browser has no session of the application
     */
    public static ApiClient sessionOf(WebDriver driver) {
        Cookie cookie = driver.manage().getCookies().stream()
                .filter(candidate -> isSessionCookie(candidate.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The browser has no session cookie of the application"));
        return new ApiClient(cookie.getName(), cookie.getValue());
    }

    /**
     * Calls the API without a session, to check what it answers to a caller who has not logged in.
     */
    public static ApiClient withoutSession() {
        return new ApiClient(null, null);
    }

    static boolean isSessionCookie(String name) {
        return SESSION_COOKIES.contains(name);
    }

    /**
     * A request to the API with the session cookie and JSON content. Each call is logged with its status and attached
     * to the report.
     */
    public RequestSpecification request() {
        RequestSpecification request = RestAssured.given()
                .baseUri(ConfigReader.baseUrl())
                .basePath(API_PATH)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .filter(LOG_FILTER);
        return sessionId == null ? request : request.cookie(cookieName, sessionId);
    }

    public Response get(String path) {
        return request().get(path);
    }

    public Response get(String path, Map<String, ?> query) {
        return request().queryParams(query).get(path);
    }

    public Response post(String path, Object body) {
        return request().body(toJson(body)).post(path);
    }

    public Response delete(String path, Object body) {
        return request().body(toJson(body)).delete(path);
    }

    /**
     * Reads the {@code data} member of a successful response, where the API puts its result.
     *
     * @throws ApiException if the call did not succeed
     */
    public static <T> T dataOf(Response response, Class<T> type) {
        return JSON.convertValue(data(response), type);
    }

    /**
     * Reads the {@code data} member of a successful response that lists records.
     *
     * @throws ApiException if the call did not succeed
     */
    public static <T> List<T> listOf(Response response, Class<T> type) {
        return JSON.convertValue(data(response), JSON.getTypeFactory().constructCollectionType(List.class, type));
    }

    /**
     * @throws ApiException if the call did not succeed
     */
    public static void requireSuccess(Response response) {
        data(response);
    }

    private static JsonNode data(Response response) {
        if (response.statusCode() != 200) {
            throw new ApiException(response.statusCode(), response.asString());
        }
        try {
            return JSON.readTree(response.asString()).path("data");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The API answered with something other than JSON: " + response.asString(), e);
        }
    }

    private static String toJson(Object body) {
        try {
            return JSON.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException("Cannot write request body as JSON", e);
        }
    }

    @Override
    public String toString() {
        return "ApiClient[" + (sessionId == null ? "no session" : "session=******") + "]";
    }
}
