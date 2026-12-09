package com.orangehrm.api;

import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Job titles in Admin > Job. The list has no filter, so a job title is found among all of them.
 */
public class JobTitleApi {

    private static final String JOB_TITLES = "/admin/job-titles";
    private static final Logger LOG = LogManager.getLogger(JobTitleApi.class);

    private final ApiClient api;

    public JobTitleApi(ApiClient api) {
        this.api = api;
    }

    public Optional<Integer> findId(String title) {
        // A limit of 0 lists every record.
        return ApiClient.listOf(api.get(JOB_TITLES, Map.of("limit", 0)), JobTitleData.class).stream()
                .filter(jobTitle -> jobTitle.title().equals(title))
                .map(JobTitleData::id)
                .findFirst();
    }

    /**
     * Deletes the job title if it exists. Safe to call when it was never created or already deleted.
     */
    @Step("Delete job title '{title}' through the API if it exists")
    public void deleteIfExists(String title) {
        Optional<Integer> id = findId(title);
        if (id.isPresent()) {
            ApiClient.requireSuccess(api.delete(JOB_TITLES, Map.of("ids", List.of(id.get()))));
        } else {
            LOG.info("Job title '{}' not found, nothing to delete", title);
        }
    }

    record JobTitleData(int id, String title) {
    }
}
