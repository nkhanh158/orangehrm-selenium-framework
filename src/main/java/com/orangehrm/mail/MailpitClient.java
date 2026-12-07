package com.orangehrm.mail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.Step;
import org.openqa.selenium.support.ui.FluentWait;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

/**
 * Reads the emails caught by Mailpit through its REST API (https://mailpit.axllent.org/docs/api-v1/).
 */
public class MailpitClient {

    private static final Duration POLL_INTERVAL = Duration.ofMillis(500);
    /** Tolerates a small difference between the clocks of this machine and the mail catcher. */
    private static final Duration CLOCK_TOLERANCE = Duration.ofSeconds(5);

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();

    public MailpitClient(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    /**
     * Waits for an email with the given subject, received after {@code sentAfter}, whose body contains
     * {@code bodyText}. Emails of other tests, also earlier runs, are ignored.
     *
     * @throws org.openqa.selenium.TimeoutException if no such email arrives in time
     */
    @Step("Wait for email '{subject}' containing '{bodyText}'")
    public Email waitForEmail(String subject, String bodyText, Instant sentAfter, Duration timeout) {
        return new FluentWait<>(this)
                .withTimeout(timeout)
                .pollingEvery(POLL_INTERVAL)
                .withMessage(() -> "email '" + subject + "' containing '" + bodyText + "' at " + baseUrl)
                .until(client -> client.findEmail(subject, bodyText, sentAfter.minus(CLOCK_TOLERANCE)).orElse(null));
    }

    private Optional<Email> findEmail(String subject, String bodyText, Instant receivedAfter) {
        JsonNode result = get("/api/v1/search?query="
                + URLEncoder.encode("subject:\"" + subject + "\"", StandardCharsets.UTF_8));
        return StreamSupport.stream(result.path("messages").spliterator(), false)
                .filter(summary -> Instant.parse(summary.path("Created").asText()).isAfter(receivedAfter))
                .map(summary -> email(summary.path("ID").asText()))
                .filter(email -> email.text().contains(bodyText))
                .findFirst();
    }

    private Email email(String id) {
        JsonNode message = get("/api/v1/message/" + id);
        List<String> recipients = StreamSupport.stream(message.path("To").spliterator(), false)
                .map(address -> address.path("Address").asText())
                .toList();
        return new Email(id, recipients, message.path("Subject").asText(), message.path("Text").asText());
    }

    private JsonNode get(String path) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(10)).build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Mailpit returned HTTP " + response.statusCode() + " for " + path);
            }
            return json.readTree(response.body());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot reach Mailpit at " + baseUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading Mailpit", e);
        }
    }
}
