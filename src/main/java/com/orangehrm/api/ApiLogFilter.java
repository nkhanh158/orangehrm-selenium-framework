package com.orangehrm.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;

/**
 * Logs every API call with its status and duration, and attaches the request and response bodies to the current
 * step of the report. Headers are left out, since the Cookie header holds the session id, and passwords in a request
 * body are masked.
 */
class ApiLogFilter implements Filter {

    private static final Logger LOG = LogManager.getLogger(ApiClient.class);
    private static final Set<String> SECRET_FIELDS = Set.of("password");
    private static final String MASK = "******";

    @Override
    public Response filter(FilterableRequestSpecification request, FilterableResponseSpecification responseSpec,
                           FilterContext context) {
        long start = System.nanoTime();
        Response response = context.next(request, responseSpec);
        long millis = (System.nanoTime() - start) / 1_000_000;

        String call = request.getMethod() + " " + request.getURI();
        LOG.info("{} -> HTTP {} ({} ms)", call, response.statusCode(), millis);
        Object body = request.getBody();
        if (body != null) {
            Allure.addAttachment("Request: " + call, "application/json", masked(body.toString()), ".json");
        }
        Allure.addAttachment("Response: HTTP " + response.statusCode(), "application/json", response.asString(),
                ".json");
        return response;
    }

    static String masked(String body) {
        try {
            JsonNode json = ApiClient.JSON.readTree(body);
            mask(json);
            return json.toPrettyString();
        } catch (JsonProcessingException e) {
            return "(not JSON, not shown)";
        }
    }

    private static void mask(JsonNode node) {
        if (node instanceof ObjectNode object) {
            SECRET_FIELDS.stream().filter(object::has).forEach(field -> object.put(field, MASK));
        }
        node.forEach(ApiLogFilter::mask);
    }
}
