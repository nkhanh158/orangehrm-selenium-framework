package com.orangehrm.data;

import com.orangehrm.models.Employee;
import com.orangehrm.models.JobTitle;
import com.orangehrm.models.Location;
import com.orangehrm.models.LoginDetails;
import com.orangehrm.models.SystemUser;
import com.orangehrm.models.UserRole;
import com.orangehrm.models.UserStatus;
import net.datafaker.Faker;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates random test data. Every generated record carries a unique marker so that tests never collide
 * with each other or with data created by other users of a shared environment.
 */
public final class TestDataFactory {

    public static final String AUTO_PREFIX = "Auto";

    private static final String JOB_SPECIFICATION = "testdata/job-specification.pdf";
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final int EMPLOYEE_ID_LENGTH = 10;

    // Faker is not thread-safe; one instance per thread keeps parallel runs safe.
    private static final ThreadLocal<Faker> FAKER = ThreadLocal.withInitial(Faker::new);

    private TestDataFactory() {
    }

    /**
     * Returns a marker such as {@code Auto_20261110_153045_7f3a}.
     */
    public static String uniqueSuffix() {
        String random = String.format("%04x", ThreadLocalRandom.current().nextInt(0x10000));
        return AUTO_PREFIX + "_" + LocalDateTime.now().format(TIMESTAMP) + "_" + random;
    }

    /**
     * Random employee whose last name is a unique marker, so it can be searched for and cleaned up reliably.
     */
    public static Employee randomEmployee() {
        return new Employee(FAKER.get().name().firstName(), "", uniqueSuffix(), uniqueEmployeeId());
    }

    /**
     * Random employee with the given last name, e.g. to create several employees that share one marker.
     */
    public static Employee randomEmployee(String lastName) {
        return new Employee(FAKER.get().name().firstName(), "", lastName, uniqueEmployeeId());
    }

    public static Employee randomEmployeeWithMiddleName() {
        Faker faker = FAKER.get();
        return new Employee(faker.name().firstName(), faker.name().firstName(), uniqueSuffix(), uniqueEmployeeId());
    }

    /**
     * Unique username with a password that satisfies OrangeHRM's strength rules
     * (upper and lower case letters, a digit and a symbol).
     */
    public static LoginDetails randomLoginDetails() {
        String username = uniqueSuffix().toLowerCase(Locale.ROOT);
        String password = "Auto#" + ThreadLocalRandom.current().nextInt(100_000, 1_000_000) + "x";
        return new LoginDetails(username, password);
    }

    /**
     * System user with a unique username for the given employee.
     */
    public static SystemUser randomSystemUser(Employee employee, UserRole role, UserStatus status) {
        return new SystemUser(role, employee, status, randomLoginDetails());
    }

    /**
     * Job title that ends with a unique marker, with a description, a note and a PDF job specification.
     */
    public static JobTitle randomJobTitle() {
        Faker faker = FAKER.get();
        return new JobTitle(faker.job().position() + " " + uniqueSuffix(), faker.job().keySkills(),
                TestFiles.path(JOB_SPECIFICATION), faker.lorem().sentence());
    }

    /**
     * Location in the given country whose name is a unique marker.
     *
     * @param country country name as listed in OrangeHRM, e.g. "Viet Nam"
     */
    public static Location randomLocation(String country) {
        return new Location("Office " + uniqueSuffix(), FAKER.get().address().city(), country);
    }

    /**
     * Numeric employee id of the maximum length OrangeHRM accepts (10 characters).
     */
    public static String uniqueEmployeeId() {
        long bound = (long) Math.pow(10, EMPLOYEE_ID_LENGTH - 1);
        return String.valueOf(ThreadLocalRandom.current().nextLong(bound, bound * 10));
    }
}
