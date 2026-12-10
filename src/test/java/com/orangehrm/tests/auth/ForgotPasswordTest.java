package com.orangehrm.tests.auth;

import com.orangehrm.base.BaseTest;
import com.orangehrm.config.ConfigReader;
import com.orangehrm.mail.Email;
import com.orangehrm.mail.MailpitClient;
import com.orangehrm.pages.ForgotPasswordPage;
import com.orangehrm.pages.LoginPage;
import com.orangehrm.pages.PasswordResetSentPage;
import com.orangehrm.pages.ResetPasswordPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;
import java.time.Instant;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

@Feature("Authentication")
@Story("Password reset")
public class ForgotPasswordTest extends BaseTest {

    private static final String RESET_EMAIL_SUBJECT = "OrangeHRM Password Reset";
    private static final String RESET_LINK_PATH = "/web/index.php/auth/resetPassword/resetCode/";
    private static final Duration EMAIL_TIMEOUT = Duration.ofSeconds(30);

    @Test(groups = "regression", description = "AUTH-06: Forgot password link opens the Reset Password page")
    public void shouldOpenResetPasswordPageFromLoginPage() {
        ForgotPasswordPage forgotPassword = new LoginPage(driver()).clickForgotPassword();

        assertTrue(forgotPassword.isLoaded(), "Reset Password page should open");
        assertEquals(forgotPassword.getTitle(), "Reset Password");
    }

    /**
     * Needs the mail catcher of a local environment. On the public demo the reset request times out (HTTP 504).
     * Requesting a reset does not change the password, so it is safe for the admin user.
     */
    @Test(groups = "regression", description = "AUTH-06: Reset request sends an email with a link to set a new password")
    public void shouldEmailResetLinkWhenResetIsRequested() {
        MailpitClient mail = new MailpitClient(ConfigReader.mailpitUrl().orElseThrow(() -> new SkipException(
                "Needs a mail catcher: environment " + ConfigReader.environment() + " has no mailpitUrl")));
        String username = ConfigReader.adminUsername();
        Instant requestedAt = Instant.now();

        PasswordResetSentPage sent = new LoginPage(driver()).clickForgotPassword().requestReset(username);

        assertTrue(sent.isLoaded(), "Confirmation page should open");
        assertEquals(sent.getTitle(), "Reset Password link sent successfully");

        Email email = mail.waitForEmail(RESET_EMAIL_SUBJECT, "\"" + username + "\" user account", requestedAt,
                EMAIL_TIMEOUT);
        String resetLink = email.findLink(ConfigReader.baseUrl() + RESET_LINK_PATH)
                .orElseThrow(() -> new AssertionError("Reset email should contain a link to " + RESET_LINK_PATH));

        ResetPasswordPage reset = ResetPasswordPage.open(driver(), ConfigReader.toBrowserUrl(resetLink));

        assertTrue(reset.isLoaded(), "Reset link should open the page to set a new password");
        assertEquals(reset.getUsername(), username, "Reset page should be for the user who requested it");
    }

    @Test(groups = "regression", description = "AUTH-06: Cancel on the Reset Password page returns to Login")
    public void shouldReturnToLoginPageWhenResetIsCancelled() {
        LoginPage loginPage = new LoginPage(driver()).clickForgotPassword().cancel();

        assertTrue(loginPage.isLoaded(), "Login page should open after cancelling the reset");
    }
}
