package com.orangehrm.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.orangehrm.config.ConfigReader;
import io.qameta.allure.Allure;
import io.restassured.RestAssured;
import io.restassured.http.Cookie;
import io.restassured.response.Response;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Logs in without a browser, the way the login page does. The page carries a form token, bound to the session it
 * starts, and posts it with the credentials to {@code /auth/validate}. The application answers with a redirect: to
 * the Dashboard when the credentials are accepted, back to the login page when they are not.
 * <p>
 * The login requests are not logged or attached to the report, since the form contains the password.
 */
public final class AuthApi {

    private static final String LOGIN_PATH = "/web/index.php/auth/login";
    private static final String VALIDATE_PATH = "/web/index.php/auth/validate";
    // The page passes the token to its Vue component as a JSON string in an HTML attribute: :token="&quot;...&quot;".
    private static final Pattern TOKEN_ATTRIBUTE = Pattern.compile(":token=\"([^\"]+)\"");

    private AuthApi() {
    }

    /**
     * Logs in and returns a client that calls the API as that user, independently of any browser.
     *
     * @throws IllegalStateException if the credentials are rejected
     */
    public static ApiClient login(String username, String password) {
        return Allure.step("Log in as '" + username + "' through the API", () -> {
            Response loginPage = RestAssured.given()
                    .baseUri(ConfigReader.baseUrl())
                    .get(LOGIN_PATH);
            Cookie session = sessionCookie(loginPage)
                    .orElseThrow(() -> new IllegalStateException("The login page answered HTTP "
                            + loginPage.statusCode() + " without a session cookie"));

            Response result = RestAssured.given()
                    .baseUri(ConfigReader.baseUrl())
                    .redirects().follow(false)
                    .cookie(session.getName(), session.getValue())
                    .formParam("_token", loginToken(loginPage.asString()))
                    .formParam("username", username)
                    .formParam("password", password)
                    .post(VALIDATE_PATH);
            String location = result.header("Location");
            if (result.statusCode() != 302 || location == null || location.contains(LOGIN_PATH)) {
                throw new IllegalStateException("Login as '" + username + "' through the API was rejected: HTTP "
                        + result.statusCode() + ", redirected to " + location);
            }
            // The application may start a new session on login; then the old one is not logged in.
            Cookie loggedIn = sessionCookie(result).orElse(session);
            return new ApiClient(loggedIn.getName(), loggedIn.getValue());
        });
    }

    private static Optional<Cookie> sessionCookie(Response response) {
        return response.detailedCookies().asList().stream()
                .filter(cookie -> ApiClient.isSessionCookie(cookie.getName()))
                .findFirst();
    }

    static String loginToken(String loginPage) {
        Matcher matcher = TOKEN_ATTRIBUTE.matcher(loginPage);
        if (!matcher.find()) {
            throw new IllegalStateException("The login page has no form token");
        }
        String json = matcher.group(1)
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
        try {
            return ApiClient.JSON.readValue(json, String.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The form token of the login page is not a JSON string", e);
        }
    }
}
