package com.orangehrm.tests.myinfo;

import com.orangehrm.components.AttachmentsComponent;
import com.orangehrm.data.TestFiles;
import com.orangehrm.models.AttachmentRow;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import com.orangehrm.pages.pim.ContactDetailsPage;
import com.orangehrm.pages.pim.PersonalDetailsPage;
import com.orangehrm.tests.admin.AdminBaseTest;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.orangehrm.pages.pim.ContactDetailsPage.WORK_EMAIL;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Each test logs in as an ESS user that it creates, so it changes only its own employee's details, never those of the
 * Admin user.
 */
@Feature("My Info")
public class MyInfoTest extends AdminBaseTest {

    private static final Path ATTACHMENT = TestFiles.path("testdata/attachment.txt");
    private static final String EMAIL_FORMAT_MESSAGE = "Expected format: admin@example.com";
    private static final List<String> INVALID_EMAILS =
            List.of("not-an-email", "user@example", "user@@example.com", "a b@example.com", "@example.com");

    @Test(groups = "regression", description = "INFO-01: Attach a file in My Info and download it")
    @Story("Attachments")
    public void shouldDownloadTheFileThatWasAttached() throws IOException {
        String fileName = ATTACHMENT.getFileName().toString();
        AttachmentsComponent attachments = loginAsNewEssUser().attachments().add(ATTACHMENT, "Signed contract");

        assertEquals(attachments.getAttachments(), List.of(new AttachmentRow(fileName, "Signed contract", "text/plain")),
                "The attachment should be listed");

        attachments.download(fileName);
        Path downloaded = downloads().awaitFile(fileName);

        assertTrue(Files.size(downloaded) > 0, "The downloaded file should not be empty");
        assertEquals(Files.readAllBytes(downloaded), Files.readAllBytes(ATTACHMENT),
                "The downloaded file should be the attached file");
    }

    /**
     * The format is checked when the form is saved, and from then on while typing. The page is reloaded before each
     * address, so that every message comes from saving that address and not from an earlier one.
     */
    @Test(groups = "regression", description = "INFO-02: Contact Details reject a work email in the wrong format")
    @Story("Contact details")
    public void shouldRejectWorkEmailInWrongFormat() {
        ContactDetailsPage contactDetails = loginAsNewEssUser().openContactDetails();

        SoftAssert softly = new SoftAssert();
        for (String email : INVALID_EMAILS) {
            contactDetails.reload().enterWorkEmail(email).saveExpectingErrors();
            softly.assertEquals(contactDetails.awaitError(WORK_EMAIL, EMAIL_FORMAT_MESSAGE), EMAIL_FORMAT_MESSAGE,
                    "Message for '" + email + "'");
        }
        softly.assertEquals(contactDetails.reload().getWorkEmail(), "", "No address should have been saved");
        softly.assertAll();
    }

    private PersonalDetailsPage loginAsNewEssUser() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);
        return switchUser().loginAs(user.username(), user.password()).sidebar().goToMyInfo();
    }
}
