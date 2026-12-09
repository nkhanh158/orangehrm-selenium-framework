package com.orangehrm.tests.admin;

import com.orangehrm.data.TestDataFactory;
import com.orangehrm.models.JobTitle;
import com.orangehrm.models.JobTitleRow;
import com.orangehrm.pages.admin.JobTitleFormPage;
import com.orangehrm.pages.admin.JobTitlesPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * The Job Titles table has no filters and lists the job titles of everyone using the environment, so each test looks
 * only for the rows of its own job titles, whose names end with a unique marker.
 */
@Feature("Administration")
@Story("Job titles")
public class JobTitleTest extends AdminBaseTest {

    private static final String ALREADY_EXISTS = "Already exists";

    /**
     * The file name shown in the edit form does not prove that the file was stored: the downloaded copy is compared
     * with the uploaded file byte by byte.
     */
    @Test(groups = "regression", description = "JOB-01: Add a job title with a PDF job specification")
    public void shouldStoreJobTitleWithItsSpecification() throws IOException {
        JobTitle jobTitle = TestDataFactory.randomJobTitle();
        loginAsAdmin();
        deleteJobTitleAfterTest(jobTitle.title());

        JobTitlesPage list = JobTitlesPage.open(driver())
                .clickAdd()
                .enterJobTitle(jobTitle)
                .save();

        assertEquals(list.findJobTitle(jobTitle.title()), Optional.of(jobTitle.toRow()),
                "The new job title should be listed with its description");

        JobTitleFormPage form = list.editJobTitle(jobTitle.title());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(form.getNote(), jobTitle.note(), "Note");
        softly.assertEquals(form.getCurrentSpecificationName(), fileName(jobTitle.specification()),
                "Job specification file name");
        softly.assertAll();

        form.downloadCurrentSpecification();
        Path downloaded = downloads().awaitFile(fileName(jobTitle.specification()));

        assertEquals(Files.readAllBytes(downloaded), Files.readAllBytes(jobTitle.specification()),
                "The downloaded job specification should be the uploaded file");
    }

    /**
     * Ways of typing the title of an existing job title.
     */
    enum Spelling {
        SAME,
        UPPER_CASE;

        String apply(String title) {
            return this == UPPER_CASE ? title.toUpperCase(Locale.ROOT) : title;
        }
    }

    @DataProvider
    public Object[][] spellings() {
        return new Object[][]{{Spelling.SAME}, {Spelling.UPPER_CASE}};
    }

    /**
     * The server checks the title while it is typed, ignoring case, so the message appears after a short delay.
     * Each spelling is a separate run on a new form: a form that already shows "Already exists" keeps showing it
     * while the next title is being checked.
     */
    @Test(groups = "regression", dataProvider = "spellings",
            description = "JOB-02: A job title name cannot be used twice")
    public void shouldRejectTitleThatAlreadyExists(Spelling spelling) {
        JobTitle existing = createJobTitleAsAdmin();
        String duplicate = spelling.apply(existing.title());
        // Removes the duplicate in case it is saved after all.
        deleteJobTitleAfterTest(duplicate);

        JobTitleFormPage form = JobTitlesPage.open(driver()).clickAdd()
                .enterTitle(duplicate)
                .saveExpectingErrors();

        assertEquals(form.awaitTitleError(ALREADY_EXISTS), ALREADY_EXISTS);
        assertTrue(form.isOpen(), "Form should stay open");
    }

    @Test(groups = "regression", description = "JOB-03: Edit the title and description of a job title")
    public void shouldListEditedJobTitleUnderItsNewTitle() {
        JobTitle jobTitle = createJobTitleAsAdmin();
        JobTitleRow edited = new JobTitleRow(TestDataFactory.randomJobTitle().title(), "Edited description");
        deleteJobTitleAfterTest(edited.title());

        JobTitlesPage list = JobTitlesPage.open(driver())
                .editJobTitle(jobTitle.title())
                .enterTitle(edited.title())
                .enterDescription(edited.description())
                .save();

        assertEquals(list.findJobTitle(edited.title()), Optional.of(edited),
                "The job title should be listed with the new title and description");
        assertEquals(list.findJobTitle(jobTitle.title()), Optional.empty(), "The old title should no longer be listed");
    }

    @Test(groups = "regression", description = "JOB-03: Delete a job title from its row")
    public void shouldRemoveDeletedJobTitleFromTable() {
        JobTitle jobTitle = createJobTitleAsAdmin();
        JobTitlesPage list = JobTitlesPage.open(driver());

        String message = list.deleteJobTitle(jobTitle.title());

        assertEquals(message, "Successfully Deleted");
        assertEquals(list.findJobTitle(jobTitle.title()), Optional.empty(), "The deleted job title should not be listed");
    }

    private static String fileName(Path file) {
        return file.getFileName().toString();
    }
}
