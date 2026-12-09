package com.orangehrm.api;

import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

@Feature("Framework")
@Story("API client")
@Test(groups = "framework")
public class ApiSecretsTest {

    @Test
    public void shouldReadLoginTokenEscapedForJsonAndHtml() {
        String page = "<auth-login\n    :token=\"&quot;3f9a.Ab\\/c+d=&quot;\"\n    :is-demo-mode=\"false\">";

        assertEquals(AuthApi.loginToken(page), "3f9a.Ab/c+d=");
    }

    @Test
    public void shouldFailWhenLoginPageHasNoToken() {
        assertThrows(IllegalStateException.class, () -> AuthApi.loginToken("<html>Maintenance</html>"));
    }

    @Test
    public void shouldMaskPasswordsAtAnyDepthOfRequestBody() {
        String masked = ApiLogFilter.masked(
                "{\"username\":\"auto_user\",\"password\":\"Secret#1\",\"user\":{\"password\":\"Secret#2\"}}");

        assertFalse(masked.contains("Secret#"), masked);
        assertTrue(masked.contains("auto_user"), masked);
    }

    @Test
    public void shouldNotAttachBodyThatIsNotJson() {
        assertEquals(ApiLogFilter.masked("username=auto&password=Secret#1"), "(not JSON, not shown)");
    }

    @Test
    public void shouldNotShowSessionIdInClientDescription() {
        assertEquals(new ApiClient("_orangehrm", "abc123").toString(), "ApiClient[session=******]");
    }
}
