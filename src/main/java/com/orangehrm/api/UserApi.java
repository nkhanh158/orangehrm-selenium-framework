package com.orangehrm.api;

import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import io.qameta.allure.Step;

import java.util.Map;

/**
 * System users in Admin > User Management. Users need no cleanup of their own: deleting an employee also deletes the
 * employee's users.
 */
public class UserApi {

    public static final String USERS = "/admin/users";

    private final ApiClient api;

    public UserApi(ApiClient api) {
        this.api = api;
    }

    /**
     * @param empNumber the employee the user logs in as
     * @return the id of the new user
     */
    @Step("Create user '{user.login.username}' ({user.role}, {user.status}) through the API")
    public int create(SystemUser user, int empNumber) {
        Map<String, Object> body = Map.of(
                "username", user.username(),
                "password", user.password(),
                "status", user.status() == UserStatus.ENABLED,
                "userRoleId", roleId(user.role()),
                "empNumber", empNumber);
        return ApiClient.dataOf(api.post(USERS, body), UserData.class).id();
    }

    /**
     * Ids of the two roles that every installation has.
     */
    private static int roleId(UserRole role) {
        return switch (role) {
            case ADMIN -> 1;
            case ESS -> 2;
        };
    }

    record UserData(int id) {
    }
}
