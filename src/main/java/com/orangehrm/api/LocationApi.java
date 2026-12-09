package com.orangehrm.api;

import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Locations in Admin > Organization.
 */
public class LocationApi {

    private static final String LOCATIONS = "/admin/locations";
    private static final Logger LOG = LogManager.getLogger(LocationApi.class);

    private final ApiClient api;

    public LocationApi(ApiClient api) {
        this.api = api;
    }

    /**
     * Finds a location by its exact name. The filter of the API also matches part of a name.
     */
    public Optional<Integer> findId(String name) {
        return ApiClient.listOf(api.get(LOCATIONS, Map.of("name", name, "limit", 50)), LocationData.class).stream()
                .filter(location -> location.name().equals(name))
                .map(LocationData::id)
                .findFirst();
    }

    /**
     * Deletes the location if it exists. Safe to call when it was never created or already deleted.
     */
    @Step("Delete location '{name}' through the API if it exists")
    public void deleteIfExists(String name) {
        Optional<Integer> id = findId(name);
        if (id.isPresent()) {
            ApiClient.requireSuccess(api.delete(LOCATIONS, Map.of("ids", List.of(id.get()))));
        } else {
            LOG.info("Location '{}' not found, nothing to delete", name);
        }
    }

    record LocationData(int id, String name) {
    }
}
