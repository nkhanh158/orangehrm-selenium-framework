package com.orangehrm.tests.admin;

import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserRow;
import com.orangehrm.models.UserStatus;
import com.orangehrm.pages.DashboardPage;
import com.orangehrm.pages.admin.SystemUsersPage;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

@Feature("Administration")
@Story("User access")
public class UserAccessTest extends AdminBaseTest {

    @Test(groups = "regression", description = "ADM-04: A disabled user cannot log in")
    public void shouldRefuseLoginOfDisabledUser() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);

        SystemUsersPage users = SystemUsersPage.open(driver())
                .searchByUsername(user.username())
                .editUser(user.username())
                .selectStatus(UserStatus.DISABLED)
                .save()
                .searchByUsername(user.username());
        assertEquals(users.getUsers(),
                List.of(new UserRow(user.username(), "ESS", user.employee().fullName(), "Disabled")));

        String alert = switchUser().loginExpectingError(user.username(), user.password()).getErrors().alert();

        assertEquals(alert, "Account disabled");
    }

    /**
     * Hiding the menu is not enough: the page itself must refuse the user, also when opened by URL.
     */
    @Test(groups = "regression", description = "ADM-05: An ESS user has no access to Admin")
    public void shouldHideAndRefuseAdminForEssUser() {
        SystemUser user = createUserAsAdmin(UserRole.ESS, UserStatus.ENABLED);

        DashboardPage dashboard = switchUser().loginAs(user.username(), user.password());
        List<String> menu = dashboard.sidebar().getMenuItems();

        assertTrue(menu.contains("My Info"), "ESS menu should be loaded: " + menu);
        assertFalse(menu.contains("Admin"), "ESS menu should not offer Admin: " + menu);
        assertEquals(SystemUsersPage.open(driver()).getContentAlert(), "Credential Required",
                "Opening Admin by URL should be refused");
    }
}
