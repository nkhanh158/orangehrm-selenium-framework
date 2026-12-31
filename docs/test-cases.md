# Test Cases

Manual test case specifications. Every automated test references its ID in the TestNG `description`.

**Groups:** `smoke` – critical path, run on every push · `regression` – full suite · `api` – tests that call the
API without a browser · `db` – tests that read the database, skipped where it cannot be reached, such as on the demo.

Test data that a test needs but does not verify, such as the employee of PIM-09, is created through the API, and
everything a test creates is deleted through the API afterwards.

## 1. Authentication

### AUTH-01 – Login with valid admin credentials

| Field | Value |
| --- | --- |
| Group | smoke |
| Precondition | User is logged out and on the Login page |
| Test data | Admin username and password of the target environment |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Enter a valid username | Value is displayed in the Username field |
| 2 | Enter a valid password | Value is masked in the Password field |
| 3 | Click **Login** | Dashboard page opens, URL contains `/dashboard`, page header shows "Dashboard" |

### AUTH-02 – Login with invalid credentials

| Field | Value |
| --- | --- |
| Group | regression |
| Precondition | User is on the Login page |
| Test data | Data set from `login-data.json` |

| # | Data set | Expected result |
| --- | --- | --- |
| 1 | Valid username, wrong password | "Invalid credentials" alert |
| 2 | Wrong username, valid password | "Invalid credentials" alert |
| 3 | Empty username | "Required" under Username |
| 4 | Empty password | "Required" under Password |
| 5 | Both fields empty | "Required" under both fields |
| 6 | Username with leading/trailing spaces | "Invalid credentials" alert (username is not trimmed) |
| 7 | Username with special characters | "Invalid credentials" alert |
| 8 | Password in wrong letter case | "Invalid credentials" alert |

In every case the user stays on the Login page.

### AUTH-03 – Logout from the header menu

| Field | Value |
| --- | --- |
| Group | smoke |
| Precondition | User is logged in as Admin |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Click the user name in the header | User dropdown opens with a **Logout** item |
| 2 | Click **Logout** | Login page opens, URL contains `/auth/login` |

### AUTH-04 – Browser Back after logout

| Field | Value |
| --- | --- |
| Group | regression |
| Precondition | User is logged in as Admin |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Log out | Login page opens |
| 2 | Click the browser **Back** button | Either the Login page or a cached copy of the previous page is shown |
| 3 | Reload the page | User is redirected to the Login page; internal pages are not accessible |

> **Observation:** depending on the browser's back/forward cache, step 2 sometimes shows the cached
> Dashboard. The session is already invalid at that point (API calls return `401`), so the test verifies
> access with a reload instead of the URL right after Back.

### AUTH-05 – Direct access to an internal page without a session

| Field | Value |
| --- | --- |
| Group | regression |
| Precondition | User is not logged in |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open the PIM employee list URL directly | User is redirected to the Login page |

### AUTH-06 – Forgot password flow

| Field | Value |
| --- | --- |
| Group | regression |
| Precondition | User is on the Login page |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Click **Forgot your password?** | Reset Password page opens |
| 2 | Enter a username and click **Reset Password** | Confirmation page states that a reset link has been sent |
| 3 | Open the link in the reset email | Page to set a new password opens for that username |
| 4 | Click **Cancel** on the Reset Password page (separate run) | User returns to the Login page |

> **Steps 2 and 3 need a local environment.** On the public demo the reset request returns
> `504 Gateway Time-out` after about 60 seconds, and its emails cannot be read. The local environments send email
> to a mail catcher, which the test reads; on the demo the test is skipped. The test does not set a new password,
> so the admin user can be used.

## 2. PIM – Employee Management

All employees are created by the test itself. Their last name is a unique marker (`Auto_<timestamp>_<random>`) and they are deleted after the test.

### PIM-01 – Add employee with required fields only

| Field | Value |
| --- | --- |
| Group | smoke |
| Precondition | Logged in as Admin |
| Test data | Random first name, unique last name, unique 10-digit Employee Id |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **PIM** from the side menu and click **Add** | Add Employee form is displayed |
| 2 | Enter First Name, Last Name and Employee Id | Values are displayed in the fields |
| 3 | Click **Save** | "Successfully Saved" toast; Personal Details page opens |
| 4 | Check Personal Details | First Name, Last Name and Employee Id match the entered data |

### PIM-02 – Add employee with a profile picture

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open Add Employee, enter required fields and upload `avatar.png` | Image preview is displayed |
| 2 | Click **Save** | Employee is saved; the profile picture is not the default image |

### PIM-03 – Add employee together with login details

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open Add Employee, enter required fields, enable **Create Login Details** | Username, Status, Password and Confirm Password fields appear |
| 2 | Enter a unique username and a valid password, click **Save** | Employee is saved |
| 3 | Log out and log in with the new credentials | Dashboard opens for the new user |

Deleting the employee also deletes its user account, so cleanup only removes the employee.

### PIM-04 – Required field and length validation

| # | Data | Expected result |
| --- | --- | --- |
| 1 | First Name empty | "Required" under First Name |
| 2 | Last Name empty | "Required" under Last Name |
| 3 | First Name longer than 30 characters | "Should not exceed 30 characters" |

All messages are verified in one run (soft assertions); the employee is not saved.

### PIM-05 – Duplicate Employee Id

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create employee A | Saved |
| 2 | Open Add Employee and enter the Employee Id of A | "Employee Id already exists" under Employee Id; Save does not create a record |

### PIM-06 – Search employee by name using autocomplete

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Type the unique last name in **Employee Name** | Suggestion list shows the employee |
| 2 | Select the suggestion and click **Search** | Exactly one record, matching the employee |

### PIM-07 – Search by Employee Id and filter by Employment Status

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Enter the Employee Id of a created employee and click **Search** | Exactly one record with that Id |
| 2 | Reset, select an **Employment Status** and click **Search** | Every listed record has the selected status |

Step 2 uses the existing data of the environment: employees with status "Full-Time Permanent", which the demo and
the baseline data of the local environments both contain.

### PIM-08 – Edit Personal Details

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open Personal Details of a created employee and record the current values | — |
| 2 | Change Middle Name, Date of Birth and Gender, click **Save** | "Successfully Updated" toast |
| 3 | Reload the page | New values are displayed; untouched fields keep their previous values |
| 4 | Where the database can be reached: read the employee's row | The same values as in step 3 |

The new date of birth has a day above 12, so a day/month mix-up in the configured date format would be detected.
Step 4 would also find a date stored with day and month swapped that the page swaps back when it shows it.

### PIM-09 – Delete an employee from its table row

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create employees A and B sharing the same last name marker | Saved |
| 2 | Search by the marker | Two records are listed |
| 3 | Click the delete icon in the row of A and confirm | "Successfully Deleted" toast |
| 4 | Check the table | A is no longer listed; B is still listed |

### PIM-10 – Delete several employees using checkboxes

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create three employees sharing a marker and search by it | Three records are listed |
| 2 | Select two rows and click **Delete Selected**, confirm | Row count drops to one; the remaining row is the unselected employee |

### PIM-11 – Sort by name

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create employees "charlie", "alpha" and "Bravo" sharing a last name marker and search by it | Three records are listed |
| 2 | Sort **First (& Middle) Name** descending | charlie, Bravo, alpha |
| 3 | Sort ascending | alpha, Bravo, charlie |

Sorting ignores case. Descending is checked first because the list is sorted ascending by name by default,
so an ascending check alone would pass even if sorting did nothing.

### PIM-12 – Pagination

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Read the total record count | — |
| 2 | Visit every page and count the rows | Sum of rows equals the total record count |
| 3 | Check the last page | There is no next page; the number of pages is the total divided by 50, rounded up |

Skipped when the environment has 50 employees or fewer, since there is then no second page. The local environments
always have more: their baseline data contains 60 employees.
On the shared demo, other users can add or delete employees while the pages are visited. The record count is
therefore read before and after visiting the pages; when it differs, the pages are visited again (up to three times)
and the test is skipped if the data never stays unchanged.

### PIM-13 – Create employees from an Excel file

| # | Step | Expected result |
| --- | --- | --- |
| 1 | For each row of `employees.xlsx`, create the employee | Names are saved unchanged |
| 2 | Search by the employee's Employee Id | The employee is listed |

Rows cover a plain name, Vietnamese diacritics, an apostrophe, a hyphen and the 30-character maximum.
The file holds first and middle names only; last name and Employee Id are generated so that every run is unique.

## 3. Dashboard and Navigation

### DASH-01 – Dashboard widgets

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Log in as Admin | Dashboard shows all expected widgets |

### DASH-02 – Filter the side menu

| Field | Value |
| --- | --- |
| Group | regression |
| Precondition | Logged in as Admin |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Type a search term in the side menu search box | Only menu items containing the term (case-insensitive) are displayed |

### UI-01 – Open a page from a submenu of the top menu

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **Admin** and click **Job** in the menu below the header | The submenu lists Job Titles, Pay Grades, Employment Status, Job Categories and Work Shifts |
| 2 | Click **Job Titles** | The Job Titles page opens; the header shows "Admin / Job" |

The project plan describes this as a hover. In OrangeHRM 5 the submenu opens on a click only; hovering over the tab
does nothing.

### UI-02 – Open a module with an icon of the collapsed side menu

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Click the arrow button at the top of the side menu | The menu collapses; only the item icons are shown |
| 2 | Click the PIM icon | The employee list opens |

The icons are SVG elements. They belong to the SVG namespace, so the XPath `//svg` does not find them, while
`//*[local-name()='svg']` does. The collapse button and the icons in tables are font icons (`<i class="bi-...">`).

## 4. Admin – User Management

Every test creates its own employee and users, and never changes the Admin user. Deleting the employee afterwards
also deletes its users.

### ADM-01 – Create an ESS user for a new employee

| Field | Value |
| --- | --- |
| Group | smoke |
| Precondition | Logged in as Admin; an employee without a user exists |

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **Admin > User Management** and click **Add** | Add User form opens |
| 2 | Select role ESS, the employee and status Enabled; enter a unique username and a valid password twice; **Save** | Users table opens |
| 3 | Search by the username | One row: username, ESS, employee name, Enabled |
| 4 | Log out and log in with the new credentials | Dashboard opens; the header shows the employee's name |

### ADM-02 – Validation of the Add User form

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Enter the username of an existing user | "Already exists" (checked by the server) |
| 2 | Enter two different passwords | Confirm Password: "Passwords do not match" |
| 3 | Click **Save** without role, employee and status | Each of them: "Required"; the form stays open |
| 4 | Separate runs: enter a password that breaks one strength rule | The message names that rule |

Steps 1–3 are checked together with a soft assertion, since each message is independent of the others.
The password rules are configurable in OrangeHRM and differ between environments (a fresh installation: 8
characters with upper- and lower-case letters, a number and a special character; the demo: 7 characters with a
lower-case letter and a number). They are set per environment in `config/<env>.properties`, and step 4 runs once
for each rule of the environment.

### ADM-03 – Filter users by role and status

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create an employee with two ESS users, one Enabled and one Disabled | Saved |
| 2 | Filter by the employee, role ESS and status Disabled | Only the disabled user is listed |
| 3 | Change the status filter to Enabled | Only the enabled user is listed |
| 4 | Change the role filter to Admin | No records |

Filtering by the test's own employee keeps users created by other people out of the result on the shared demo.

### ADM-04 – A disabled user cannot log in

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Edit an Enabled ESS user, set status Disabled, **Save** | The table shows the user as Disabled |
| 2 | Log out and log in as that user | Login page shows "Account disabled" |

### ADM-05 – An ESS user has no access to Admin

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Log in as an ESS user | The side menu has My Info but no Admin |
| 2 | Open the User Management URL directly | The page shows "Credential Required" instead of its content |

### ADM-06 – Edit and delete a user

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Edit an ESS user: role Admin and a new username, **Save** | Searching the new username lists it with role Admin |
| 2 | Search by the old username | No records |
| 3 | Separate run: delete a user from its row and confirm | "Successfully Deleted"; the user is no longer listed; its employee still exists |

## 5. Admin – Job Titles

The Job Titles table has no filters and lists the job titles of everyone using the environment. Each test creates
job titles whose names end with a unique marker, looks only for those rows and deletes them afterwards. OrangeHRM
only marks a deleted job title as deleted, but its name can be used again at once.

### JOB-01 – Add a job title with a PDF job specification

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **Admin > Job > Job Titles** and click **Add** | Add Job Title form opens |
| 2 | Enter a unique title, a description, a note, attach a small PDF file and **Save** | Job Titles table opens |
| 3 | Find the row of the title | It shows the title and the description |
| 4 | Edit the job title | The note and the file name of the PDF are shown |
| 5 | Click the file name to download it | The downloaded file is identical to the uploaded one, byte for byte |

### JOB-02 – A job title name cannot be used twice

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create a job title | Saved |
| 2 | Add a job title with the same name and click **Save** | Job Title: "Already exists" (checked by the server); the form stays open |
| 3 | Separate run: the same name in upper case | Same result: the check ignores case |

### JOB-03 – Edit and delete a job title

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Edit a job title: a new title and description, **Save** | The table lists the new title with the new description |
| 2 | Look for the old title | Not listed |
| 3 | Separate run: delete a job title from its row and confirm | "Successfully Deleted"; the job title is no longer listed |

## 6. Admin – Locations

### LOC-01 – Add a location and filter by country

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **Admin > Organization > Locations**, click **Add** | Add Location form opens |
| 2 | Enter a unique name and a city, select the country Viet Nam and **Save** | Locations table opens |
| 3 | Filter by country Viet Nam | The new location is listed with its name, city and country; every listed location is in Viet Nam |
| 4 | Filter by the new name and the country Canada | No records |

The country list has about 240 entries. Viet Nam is near the end, so selecting it needs the list to scroll.

## 7. My Info

Each test creates an employee with an ESS user and logs in as that user, so that only the test's own employee
changes. Deleting the employee afterwards also deletes its attachments.

### INFO-01 – Attach a file and download it

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **My Info**; under Attachments click **Add**, select a text file, enter a comment and **Save** | The table lists the file name, the comment and the type text/plain |
| 2 | Click the download icon of the file | The downloaded file has the same name, is not empty and is identical to the attached file |

### INFO-02 – Work email in the wrong format

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **My Info > Contact Details**, enter a Work Email in the wrong format and **Save** | Work Email: "Expected format: admin@example.com"; nothing is saved |
| 2 | Repeat for each address: `not-an-email`, `user@example`, `user@@example.com`, `a b@example.com`, `@example.com` | Same message each time |
| 3 | Reload the page | Work Email is still empty |

The format is checked as the address is typed and when the form is saved. The page is reloaded before each address,
so that a message left from the previous address is not mistaken for the result. Right after the page loads, it
checks the stored addresses for about half a second: Save does nothing in that time, and the result of that check
clears a message shown while typing. The test therefore clicks Save again until the message is shown.

## 8. Leave

Each test gives leave to an employee that it creates, so its leave never meets the leave of other users of a shared
environment. Deleting the employee afterwards also deletes its leave and entitlements.

Leave dates are chosen when the test runs, never written into the test:

- They are working days after today: not Saturday or Sunday, and not a holiday listed in **Leave > Configure >
  Holidays**. Leave on a day off counts as 0 days.
- They lie in one leave period, which one entitlement covers. Near the end of the current period, they come from the
  next one, the last that OrangeHRM offers.
- Dates are typed and read in the date format of the application.

Setup as Admin for every test: give the employee 5 days of CAN - Personal in **Leave > Entitlements > Add
Entitlements** for the leave period of the dates. Saving asks to confirm the new value.

### LEAVE-01 – Admin assigns leave

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open **Leave > Assign Leave**; type the employee's last name and pick the employee from the suggestions | The employee is selected |
| 2 | Select CAN - Personal, enter the next working day as From Date and To Date, enter a comment and click **Assign** | Toast "Successfully Saved" |
| 3 | In **Leave List**, filter by that day, the status Scheduled and the employee | One row: the day, the employee, CAN - Personal, 1.00 day, "Scheduled (1.00)" and the comment |

Assigned leave needs no approval.

### LEAVE-02 – Employee applies, Admin approves

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Log in as the employee's ESS user, open **Leave > Apply**, select CAN - Personal and the next working day, enter a comment and click **Apply** | Toast "Successfully Saved" |
| 2 | Log in as Admin; in **Leave List** filter by that day, the status Pending Approval and the employee | One row with "Pending Approval (1.00)" and the comment |
| 3 | Click **Approve** in the row | Toast "Successfully Updated" |
| 4 | Filter by the status Scheduled | The leave is listed as "Scheduled (1.00)" |

### LEAVE-03 – Filter leave by date range

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Assign leave on the next two working days, D1 and D2 | Toast "Successfully Saved" for each |
| 2 | In **Leave List**, filter from D1 to the day before D2, the status Scheduled and the employee | Only the leave on D1 |
| 3 | Filter from D1 to D2 | Both leaves |

Both ends of the range are included. The day before D2 may be a Sunday, which shows that the range compares dates,
not working days.

## 9. API

The pages of OrangeHRM 5 get their data from a REST API under `/web/index.php/api/v2`. The API accepts the session
cookie of a logged-in user and answers as that user. Successful calls answer HTTP 200 with
`{"data": ..., "meta": ..., "rels": []}`; rejected input answers HTTP 422 with the names of the fields it did not
accept in `error.data.invalidParamKeys`.

API-01 and API-02 compare the API with the UI. API-03 to API-07 call the API only, without a browser, and belong to
the group `api` as well.

### API-01 – An employee created through the API is listed in the UI

| # | Step | Expected result |
| --- | --- | --- |
| 1 | `POST /pim/employees` with first, middle and last name and a unique Employee Id | HTTP 200 |
| 2 | Log in as Admin, open **PIM** and search by the Employee Id | One row: the Id, "First Middle" and the last name |

### API-02 – Personal Details edited in the UI are returned by the API

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Open Personal Details of an employee and record the current values | — |
| 2 | Change Middle Name, Date of Birth and Gender, click **Save** | "Successfully Updated" toast |
| 3 | With the session of the browser, `GET /pim/employees/{empNumber}/personal-details` | The new values; untouched fields keep their previous values |

### API-03 – Create an employee and read it back

| # | Step | Expected result |
| --- | --- | --- |
| 1 | `POST /pim/employees` with first, middle and last name and a unique Employee Id | HTTP 200; the response repeats the four fields and gives an `empNumber` |
| 2 | `GET /pim/employees/{empNumber}` | The same four fields |

### API-04 – Create an employee without a required field

| # | Step | Expected result |
| --- | --- | --- |
| 1 | `POST /pim/employees` without `firstName` | HTTP 422, "Invalid Parameter", `invalidParamKeys` is `["firstName"]` |
| 2 | Search for the Employee Id of the request | No employee was saved |
| 3 | Separate run: without `lastName` | Same result for `lastName` |

### API-05 – Create an employee with an Employee Id in use

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create an employee | Saved |
| 2 | `POST /pim/employees` with another name and the same Employee Id | HTTP 422, `invalidParamKeys` is `["employeeId"]` |
| 3 | Search by the last name of the first employee | Only the first employee |

### API-06 – Call the API without logging in

| # | Step | Expected result |
| --- | --- | --- |
| 1 | `GET /pim/employees` without a session cookie | HTTP 401, "Session expired", no data |

### API-07 – An ESS user reads only its own employee record

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create employees A and B and an ESS user of A; log in as that user | Logged in |
| 2 | `GET /pim/employees/{A}/personal-details` | HTTP 200 with the data of A |
| 3 | `GET /pim/employees/{B}/personal-details` | HTTP 422, `invalidParamKeys` is `["empNumber"]` |
| 4 | `GET /admin/users` | HTTP 403, "Unauthorized" |

For an employee the user may not see, the API answers as for one that does not exist, so it does not tell which
employees exist.

## 10. Database

The local environments let the tests read the database with a user that may only run `SELECT`. Employees are stored
in `hs_hr_employee`, one row per employee. On the demo the tests have no access to the database, so these tests are
skipped there.

### DB-01 – An employee added in the UI is stored in the database

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Add an employee with first, middle and last name and a unique Employee Id in **PIM > Add Employee** | Personal Details show the saved names |
| 2 | Read the row with the Employee Id from `hs_hr_employee` | One row with the same first, middle and last name |
| 3 | Count the rows with the unique last name | 1 |

### DB-02 – An employee deleted in the UI is removed from the database

| # | Step | Expected result |
| --- | --- | --- |
| 1 | Create employees A and B sharing a last name marker | Two rows with the marker |
| 2 | In **PIM**, search by the marker and delete A from its row | "Successfully Deleted" toast |
| 3 | Read the rows of A and B | No row for A; B's row is unchanged |
| 4 | Count the rows with the marker | 1 |

OrangeHRM removes the row of a deleted employee; the table has no column that marks a row as deleted.

## 11. End to end

An end-to-end test follows a whole journey through several modules, every step in the UI as the users take it, to
find steps that work alone but not together. Each step builds on the one before, so the test stops at the first step
that fails.

### E2E-01 – From hiring to approved leave

| # | Step | Expected result |
| --- | --- | --- |
| 1 | As Admin, add a job title in **Admin > Job > Job Titles** | The job title is listed |
| 2 | Add an employee in **PIM > Add Employee** | Personal Details show the saved names |
| 3 | Open the **Job** tab, select the new job title and click **Save** | Toast "Successfully Updated" |
| 4 | Add an ESS user for the employee in **Admin > User Management** | The user is listed with its role, employee and status |
| 5 | Give the employee 5 days of CAN - Personal for the next working day, as in [Leave](#8-leave) | Entitlement saved |
| 6 | Log in as the new user | The header shows the employee's name |
| 7 | Apply for CAN - Personal on that day with a comment | Toast "Successfully Saved" |
| 8 | Open **Leave > My Leave** and filter by that day | One row: "Pending Approval (1.00)" with the comment |
| 9 | Log in as Admin; in **Leave List** filter by that day, Pending Approval and the employee, and click **Approve** | The row is listed before; toast "Successfully Updated" |
| 10 | Log in as the employee and open **My Leave** for that day | The leave is "Scheduled (1.00)" |
| 11 | Read the employee's job details and leave through the API | The new job title; one scheduled leave on that day with the comment |

Deleting the employee afterwards also deletes the user, the entitlement and the leave; the job title is deleted
after the employee.
