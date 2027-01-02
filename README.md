# OrangeHRM Selenium Framework

[![CI](https://github.com/nkhanh158/orangehrm-selenium-framework/actions/workflows/ci.yml/badge.svg)](https://github.com/nkhanh158/orangehrm-selenium-framework/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/nkhanh158/orangehrm-selenium-framework)](https://github.com/nkhanh158/orangehrm-selenium-framework/releases/latest)
[![Allure Report](https://img.shields.io/badge/Allure-latest%20report-orange)](https://nkhanh158.github.io/orangehrm-selenium-framework/)

Test automation framework for [OrangeHRM Open Source](https://opensource-demo.orangehrmlive.com), the HR system, built
with Selenium WebDriver 4, TestNG and Maven. It tests the main journeys of an HR team: logging in, managing employees,
users, job titles and locations, editing one's own details, and applying for and approving leave.

**137 tests**: 60 UI tests, 8 API tests and 2 database tests of the application, and 67 tests of the framework itself.
They follow [48 documented manual test cases](docs/test-cases.md) and run:

- on the public demo, or on a local OrangeHRM in Docker with its own database and mail catcher;
- in Chrome, Firefox or Edge, on this machine or on Selenium Grid, three tests at a time;
- on every push in GitHub Actions, and every night with the whole suite, which publishes an
  [online Allure report](https://nkhanh158.github.io/orangehrm-selenium-framework/).

Highlights:

- Page Object Model with reusable components, explicit waits only, no `Thread.sleep()`.
- Test data created and deleted through the application's REST API; results cross-checked through the API and the
  database.
- Failures classified as environment, product or test problems; only the first kind is retried, and retries stay
  visible in the report.
- Every failed UI test has a screenshot, its URL and the page source in the report.

## Contents

- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites) and [Getting Started](#getting-started)
- [Environments](#environments)
- [Running Tests](#running-tests)
- [Selenium Grid](#selenium-grid)
- [Continuous Integration](#continuous-integration)
- [API](#api) and [Database](#database)
- [Design Decisions](#design-decisions)
- [Defects Found](#defects-found)
- [Test Cases](#test-cases)
- [Roadmap](#roadmap)

## Tech Stack

- Java 17
- Maven
- Selenium WebDriver 4 (drivers resolved by Selenium Manager), Selenium Grid 4 on Docker for remote browsers
- TestNG
- REST Assured for the application's REST API
- JDBC with the MariaDB driver for the database of the local environments
- Log4j 2
- Allure Report 2
- Datafaker, Jackson and Apache POI for test data
- Docker Compose for the local OrangeHRM, MariaDB, Mailpit and Selenium Grid
- GitHub Actions and GitHub Pages

## Architecture

![Layers of the framework](docs/images/architecture.svg)

Source of the diagram: [docs/architecture.puml](docs/architecture.puml) (PlantUML).

Each layer only calls the layers below it:

- **Tests** state what is checked. They hold no locators and talk to the browser only through pages and flows.
  `BaseTest` starts a browser for each test and quits it afterwards; `ApiBaseTest` deletes through the API whatever
  the test has created, also when it fails. Listeners attach the evidence of a failure, classify it and decide on a
  retry.
- **Flows** chain several pages into one business step, such as giving an employee leave entitlement.
- **Pages and components** are the only classes that know locators. A component (table, date picker, dropdown,
  toast) is written once and used by every page that shows it. `BasePage` waits explicitly for every action.
- **Clients** reach the application without a browser: the REST API (REST Assured), the database (JDBC, read-only)
  and the mail catcher (Mailpit).
- **Core**: the driver factory and the per-thread driver, the configuration of each environment, test data and the
  models shared by pages, clients and tests.

## Project Structure

```text
.github/workflows/ci.yml        CI: smoke on every push, nightly full suite, Allure report to GitHub Pages
docker/                         local OrangeHRM, MariaDB and Mailpit; Selenium Grid
docs/                           manual test cases, self-review, architecture diagram, images
scripts/self-review.sh          static checks of the code, run by CI before the tests
src/main/java/com/orangehrm/
  api/                          REST API clients
  base/                         BasePage, AuthenticatedPage
  components/                   table, date picker, dropdown, toast, menus ...
  config/                       ConfigReader, environments
  data/                         test data factory, JSON and Excel readers, leave calendar
  db/                           read-only database access
  driver/                       DriverFactory, DriverManager (ThreadLocal), downloads
  flows/                        steps across several pages
  mail/                         Mailpit client
  models/                       records shared by pages, clients and tests
  pages/                        page objects: login, dashboard, admin/, pim/, leave/
  utils/                        screenshots, waits, XPath helpers
src/test/java/com/orangehrm/
  base/                         BaseTest, ApiBaseTest
  failures/                     failure classification
  listeners/                    screenshots, retries, step logging, Allure
  tests/                        auth, pim, admin, myinfo, leave, dashboard, api, db, e2e
  ...                           tests of the framework itself (config, data, driver ...)
src/test/resources/
  config/                       demo, dev and staging properties
  testdata/                     JSON, Excel and files to upload
  testng-*.xml                  smoke, regression and parallel suites
```

## Prerequisites

- JDK 17+
- Maven 3.9+
- Google Chrome, Mozilla Firefox or Microsoft Edge
- Docker with Docker Compose, only for the local environments and Selenium Grid

## Getting Started

Run the smoke suite on the public demo (about 3½ minutes) and open its report:

```bash
git clone https://github.com/nkhanh158/orangehrm-selenium-framework.git
cd orangehrm-selenium-framework
mvn clean test -Psmoke
mvn allure:serve
```

`mvn clean test` runs every test. Some of them need a local environment, see [Environments](#environments).

## Environments

| Environment | Application | Mail catcher | Database | Data |
| --- | --- | --- | --- | --- |
| `demo` (default) | https://opensource-demo.orangehrmlive.com | none | no access | shared with everyone, reset at any time |
| `dev` | http://localhost:8080 | http://localhost:8025 | `localhost:3307` | your own |
| `staging` | http://localhost:8081 | http://localhost:8026 | `localhost:3308` | your own, separate from `dev` |

The local environments run OrangeHRM 5.9.1, MariaDB and [Mailpit](https://mailpit.axllent.org/), which catches
every email the application sends. One Compose file serves both; the env file gives each its own project name and
ports, and so its own containers and volumes:

```bash
docker compose --env-file docker/dev.env -f docker/docker-compose-app.yml up -d --wait
mvn clean test -Denv=dev

docker compose --env-file docker/dev.env -f docker/docker-compose-app.yml down      # stop, keep the data
docker compose --env-file docker/dev.env -f docker/docker-compose-app.yml down -v   # stop and start over next time
```

The first start installs OrangeHRM without the web installer (about 2 minutes) and adds the baseline data from
`docker/orangehrm/seed.sql`: employment statuses and 60 employees, so that the employee list has a second page like
the demo, and what the Leave module needs, as on the demo: a leave period from 1 January, leave types and holidays.
Admin logs in with `Admin` / `Admin@Local1`. These credentials protect throwaway data on your machine only, so they
are committed: every port is bound to `127.0.0.1`.

An environment created before the leave data or the database user was added needs `down -v` once to get them.

Tests that need something only a local environment has, such as the password reset email or the database, are
skipped on the demo with the reason in the report.

`src/test/resources/config/<env>.properties` also describes how the application of that environment is configured
where tests depend on it, such as the password policy (`passwordMinLength`, `passwordRequiredCharacters`), which an
OrangeHRM administrator can change and which differs between the demo and a fresh installation.

## Running Tests

### Test suites

| Profile | Suite file | Content |
| --- | --- | --- |
| `regression` (default) | `testng-regression.xml` | Every test, one at a time |
| `smoke` | `testng-smoke.xml` | Framework self-tests and the `smoke` group: the main user journeys, about 3½ minutes on the demo |
| `parallel` | `testng-parallel.xml` | Every test, three test methods at a time; the `serial` group runs afterwards on its own |

```bash
mvn clean test -Psmoke
mvn clean test -Pregression -Dbrowser=edge -Dheadless=true
```

Groups: `smoke` (also in `regression`), `regression`, `api` (also in `regression`: tests that call the API without
a browser), `db` (also in `regression`: tests that read the database, skipped on the demo), `framework` (tests of the framework itself, no application needed except for the driver check) and
`serial` (tests that change or count shared state and must not run alongside others).

### Options

| Option | Values | Default | Example |
| --- | --- | --- | --- |
| `env` | `demo`, `dev`, `staging` | `demo` | `-Denv=staging` |
| `browser` | `chrome`, `firefox`, `edge` | `chrome` | `-Dbrowser=firefox` |
| `headless` | `true`, `false` | `false` | `-Dheadless=true` |
| `retryCount` | `0` or more | `1` | `-DretryCount=0` |
| `runMode` | `local`, `remote` (Selenium Grid) | `local` | `-DrunMode=remote` |
| `gridUrl` | URL of the Grid | the environment's Grid, else `http://localhost:4444` | `-DgridUrl=http://grid-host:4444` |

```bash
# Run a single test class (overrides the suite file)
mvn clean test -Dtest=LoginTest

# Run headless in Edge
mvn clean test -Dbrowser=edge -Dheadless=true
```

Any configuration key can be overridden by a JVM system property (`-DbaseUrl=...`) or an environment variable (`BASE_URL`), in that order of precedence over the environment properties file.

### Allure report

Tests write Allure results to `target/allure-results/`. The Maven plugin downloads the Allure command line and
builds the report from them:

```bash
mvn clean test -Psmoke
mvn allure:serve      # builds the report and opens it in the browser
mvn allure:report     # builds it to target/site/allure-maven-plugin/
```

The report groups tests by feature and story, shows each test as a tree of steps (`@Step` on page methods) and
lists the environment the tests ran in. A failed UI test has a screenshot, its URL and the page source attached.
Screenshots are also saved to `target/screenshots/`.

The report of the latest run of the full suite on `main` is online, see [Continuous Integration](#continuous-integration).

![Overview of the Allure report of a run of the full suite](docs/images/allure-overview.png)

![A test in the Allure report with its steps](docs/images/allure-test.png)

### Retries and failure types

Every failure gets a first guess at its cause, shown on the Categories page of the report and in the log:

| Failure type | Typical exception | Retried |
| --- | --- | --- |
| Suspected environment problem: server error | any, while the page received a 5xx response; a 5xx answer to a call of the test to the API | yes |
| Suspected environment problem: browser or network | lost browser session, connection refused, `net::ERR_*`, database not reachable | yes |
| Timed out waiting: slow environment or wrong locator | `TimeoutException` | yes |
| Suspected product defect | `AssertionError` | no |
| Suspected test defect | any other, e.g. `NoSuchElementException` | no |

A test is run again at most `retryCount` times, only for the first three types: an assertion or a script error
fails the same way every time. Retries are not hidden. The log shows `RETRY` with the failure type, Surefire lists
every run, and the report keeps each failed attempt under the test's Retries tab and marks a test that passed only
when run again as flaky. Use `-DretryCount=0` while debugging a test locally.

A form that is saved and does not return to its list fails with a `TimeoutException` when the page simply did not
change in time, so it is retried, and with an `IllegalStateException` naming the validation messages when the form
still shows any, since repeating the same data would fail the same way.

### Logs

Each test logs its start, its main steps and its outcome to the console and to `logs/automation.log`, which rolls
over to `logs/automation-yyyy-MM-dd.log` every day (kept for 14 days). Clicks and typing are logged at DEBUG level,
by locator only, so that typed passwords never appear in a log:

```bash
mvn clean test -Psmoke -DlogLevel=DEBUG
```

Selenium (java.util.logging) and TestNG (SLF4J) log through Log4j as well, so all output follows `log4j2.xml`.

## Selenium Grid

`docker/docker-compose-grid.yml` adds Selenium Grid to a local environment: a hub, a Chrome node and a Firefox node,
each running up to three browsers at a time. With `runMode=remote` every test asks the Grid for its browser instead
of starting one on this machine:

```bash
docker compose --env-file docker/staging.env -f docker/docker-compose-app.yml -f docker/docker-compose-grid.yml up -d --wait
mvn clean test -Pparallel -Denv=staging -DrunMode=remote -Dheadless=true
mvn clean test -Pparallel -Denv=staging -DrunMode=remote -Dheadless=true -Dbrowser=firefox
```

The Grid UI shows the sessions of each node: http://localhost:4444 for `dev`, http://localhost:4445 for `staging`.

![Selenium Grid UI during a parallel run](docs/images/selenium-grid.png)

The Grid joins the Compose project of the environment, so its browsers are on the same Docker network as the
application and open it at `gridBaseUrl` (`http://orangehrm`, the name of the service), while the tests and their
API calls on this machine keep using `baseUrl`. Reaching the application through `host.docker.internal` instead was
tried and dropped: every request then passed the port forwarding of Docker Desktop, which stalled now and then for
over ten seconds under three browsers, and up to 14 tests per run had to be retried; over the shared network no test
was.

A browser on the Grid runs in a container, which changes a few more things:

- **Links from the application**, such as the password reset link in an email, are rewritten from `baseUrl` to
  `gridBaseUrl` before the browser opens them.
- **Uploads.** A file the test types into a file input exists on this machine only, so the driver sends it to the
  node first (`LocalFileDetector`).
- **Downloads.** The browser saves them on the node. The Grid keeps them per session (managed downloads), and the
  test's download folder fetches a file from there once the browser has finished saving it. Chrome and Edge treat
  the application's address as secure: they hold a download over plain HTTP from any host other than `localhost`
  until someone confirms it.
- **Headless.** Browsers that are not headless share one virtual display on a node and take the focus from each
  other, which closes dropdowns and date pickers in the middle of a test, so parallel runs on the Grid use
  `-Dheadless=true`.
- **Slots.** A browser that a test does not quit keeps its slot until the Grid closes the idle session after five
  minutes; meanwhile fewer tests can run at the same time.

## Continuous Integration

GitHub Actions runs the tests ([.github/workflows/ci.yml](.github/workflows/ci.yml)) in Chrome and Firefox, one job
per browser, headless:

| When | Suite | Environment |
| --- | --- | --- |
| Every push and pull request to `main` | `smoke` | `demo` |
| Every night at 02:00 (UTC+7) | `parallel`, every test | `staging`, started on the runner with Docker Compose, browsers on Selenium Grid |
| By hand: **Actions > CI > Run workflow** | `smoke`, `regression` or `parallel` | `demo` or `staging` |

Before any test, a job runs [scripts/self-review.sh](scripts/self-review.sh), static checks that take seconds: no
`Thread.sleep`, no locators in test classes, no assertions in the framework, no URLs, hosts, credentials or absolute
paths in Java, no build output, reports, logs or keys in Git. A breach fails the run with the file and line; the tests
do not start. The script runs the same way locally, in Git Bash on Windows:

```bash
bash scripts/self-review.sh
```

The results of the whole review, including the runs that cannot be checked statically (the regression suite 5
times in a row, each test on its own, parallel runs), are in [docs/self-review.md](docs/self-review.md).

On the runner the `staging` environment has its database and mail catcher too, so the nightly run includes the tests
that the demo skips. Each job keeps the Allure results, screenshots, Surefire reports and logs as an artifact for 14
days, also when tests fail. A new push to a pull request cancels the run of the previous one.

Runs of the full suite on `main` (nightly, or `regression` and `parallel` by hand) publish one Allure report for both
browsers to GitHub Pages: **[https://nkhanh158.github.io/orangehrm-selenium-framework/](https://nkhanh158.github.io/orangehrm-selenium-framework/)**. A test appears once per browser, with the browser as
a parameter. Before building the report, the job downloads the `history` folder of the report published before, so
the trend charts span the published runs; the Executors widget links to the run that built the report. Smoke runs are
not published, so the trend always compares runs of the whole suite.

No secrets are needed: the demo publishes its credentials, and those of the Docker environment protect throwaway data
only. Any configuration key can be set as an environment variable instead, e.g. `ADMIN_PASSWORD` from a GitHub
secret.

## API

The pages of OrangeHRM 5 load and save their data through a REST API under `/web/index.php/api/v2`, which can be
watched in the Network tab of the browser's developer tools. The framework calls it with REST Assured
(`com.orangehrm.api`) for two purposes: to create and delete test data faster than through the UI, and to test the
API itself.

### Logging in

The API has no tokens of its own. It accepts the session cookie of a logged-in user, named `orangehrm` over HTTPS
and `_orangehrm` over HTTP, and answers as that user. A client gets a session in one of two ways:

- From the browser: `ApiClient.sessionOf(driver)` takes the cookie of the logged-in browser, so the API answers as
  the user of the UI test.
- Without a browser: `AuthApi.login(username, password)` does what the login page does. `GET /web/index.php/auth/login`
  starts a session and returns a page that holds a form token (`:token="..."`, a JSON string in an HTML attribute).
  `POST /web/index.php/auth/validate` with the form fields `_token`, `username` and `password` and the session cookie
  logs in: the answer redirects to the Dashboard, or back to the login page when the credentials are rejected.

### Endpoints used

| Purpose | Method and path | Body or query |
| --- | --- | --- |
| Search employees | `GET /pim/employees` | `nameOrId` (also matches part of a name or id), `includeEmployees=currentAndPast`, `limit`, `offset` |
| Create an employee | `POST /pim/employees` | `firstName`, `middleName`, `lastName`, `employeeId` (at most 10 characters, unique) |
| Read an employee | `GET /pim/employees/{empNumber}` | — |
| Read Personal Details | `GET /pim/employees/{empNumber}/personal-details` | — |
| Read job details | `GET /pim/employees/{empNumber}/job-details` | — |
| Delete employees | `DELETE /pim/employees` | `{"ids": [empNumber, ...]}`; also deletes their users and leave |
| Create a user | `POST /admin/users` | `username`, `password`, `status` (true: Enabled), `userRoleId` (1: Admin, 2: ESS), `empNumber` |
| List users | `GET /admin/users` | `username`, `limit` |
| List job titles | `GET /admin/job-titles` | `limit=0` lists all |
| Delete job titles | `DELETE /admin/job-titles` | `{"ids": [...]}` |
| List locations | `GET /admin/locations` | `name` (also matches part of a name), `limit` |
| Delete locations | `DELETE /admin/locations` | `{"ids": [...]}` |
| List leave | `GET /leave/employees/leave-requests` | `empNumber`, `fromDate`, `toDate` (yyyy-MM-dd), `statuses[]` (-1: Rejected, 0: Cancelled, 1: Pending Approval, 2: Scheduled, 3: Taken), `includeEmployees` |

Paths are relative to `/web/index.php/api/v2`. An employee is addressed by its `empNumber`, which the application
assigns, not by the Employee Id shown in the UI. Answers:

| Status | When | Body |
| --- | --- | --- |
| 200 | success, also for a create | `{"data": ..., "meta": ..., "rels": []}` |
| 401 | no session or an expired one | `{"error": {"status": 401, "message": "Session expired"}}` |
| 403 | the user's role may not call it | `{"error": {"status": 403, "message": "Unauthorized"}}` |
| 404 | deleting records that do not exist | `{"error": {"status": "404", "message": "Records Not Found"}}` |
| 422 | invalid input, or a record that does not exist or the user may not see | `{"error": {"status": "422", "message": "Invalid Parameter", "data": {"invalidParamKeys": ["firstName"]}}}` |

Every call is logged with its status and duration, and its request and response bodies are attached to the step in
the Allure report. Headers are not, since the Cookie header holds the session id, and passwords in request bodies are
masked. The login requests are neither logged nor attached.

## Database

The local environments publish their MariaDB database on `localhost` (`dev`: 3307, `staging`: 3308). The tests read
it with JDBC (`com.orangehrm.db`) to check what the UI has stored, as the user `qa_reader`, which may only run
`SELECT` on the database `orangehrm` (`docker/db/readonly-user.sql`). To browse it, connect a client such as DBeaver
with these settings:

| Setting | Value |
| --- | --- |
| Driver | MariaDB |
| Host and port | `localhost`, `3307` for `dev` or `3308` for `staging` |
| Database | `orangehrm` |
| User and password | `qa_reader` / `reader-local` |

Tables and columns used by the tests:

| Table | Columns |
| --- | --- |
| `hs_hr_employee` | `employee_id`, `emp_firstname`, `emp_middle_name`, `emp_lastname`, `emp_other_id`, `nation_code`, `emp_marital_status`, `emp_birthday` (`DATE`), `emp_gender` (1: Male, 2: Female, `NULL`: not set) |
| `ohrm_nationality` | `id`, `name` |

Deleting an employee in OrangeHRM removes its row; `hs_hr_employee` has no column that marks a row as deleted.

Every query opens its own connection, read-only, and closes it at once, so tests running in parallel never share
one and no connection stays open after a failure. Values are passed as parameters of a `PreparedStatement`, never
written into the SQL.

## Design Decisions

### Test data through the API

A test creates the data it needs but does not verify through the API, and deletes everything it has created through
the API, also when it fails. PIM-09, which needs two employees, took about 21 seconds on the local environment when
they were created through the UI and takes about 11 through the API. Cleanup through the API does not depend on the browser either: it works after the test has
logged in as another user, and after the browser has crashed. The API session for setup and cleanup is logged in
separately from the browser, so that logging out in the browser does not end it.

The UI still creates the data where creating it is what the test verifies, as in PIM-01 or ADM-01.

### Explicit waits only

The framework never sets an implicit wait. Every interaction in `BasePage` waits explicitly for the state it needs (visible, clickable, loaders gone). Mixing implicit and explicit waits makes timeouts unpredictable: an explicit wait for an element to *disappear* calls `findElement` internally, which is then held by the implicit wait on every poll. `Thread.sleep()` is not used anywhere.

### Stale elements

OrangeHRM is a Vue application that re-renders tables and forms frequently. Page objects store `By` locators rather than `WebElement` references and look elements up on each action; actions that can still hit a re-render (`click`, `getText`, reading table texts) retry on `StaleElementReferenceException` within the explicit wait timeout.

### Surefire 3.5.x

Surefire 3.6 runs TestNG on the JUnit Platform, which cannot read TestNG suite XML files. The project stays on
the 3.5 line so that suites, groups and parallel settings are defined in TestNG's own format.

### Allure Java 2.x

Allure Java 3 was released in September 2026 with a rewritten lifecycle. The project stays on the maintained 2.x
line, which most documentation and existing projects are based on.

Two consequences of 2.x are handled in the framework:

- Evidence of a failure is attached in `afterInvocation`, which runs before Allure's own listener closes the test
  result in `onTestFailure`.
- `@Step` stores every argument in the results files, even when a parameter is hidden in the report. Login methods
  therefore report their step with `Allure.step(...)`, which records no arguments, so passwords are never written
  to `target/allure-results/`.

### One description per step

A step is described once, by `@Step`. A step listener writes each step to the log, so the report and the log show
the same steps without repeating the text in a `log.info` call.

### Failure classification

The failure type is added to the exception as a suppressed `FailureClassification`. It is printed with the stack
trace, which is what Allure categories match on, and the original exception and its message stay unchanged.
Server errors are found with the browser's Resource Timing API, which keeps the HTTP status of the page and of
each API call it made; only Chromium based browsers report it.

TestNG reports a retried attempt as skipped. A small Allure lifecycle listener reports it with its real status
instead, so that the attempt appears as a failed retry and the final result can be marked flaky.

### Parallel execution

The parallel suite runs three test methods at a time (`parallel="methods"`, `thread-count="3"`). TestNG creates one
instance per test class, so methods of the same class running at the same time share that instance and its fields.
The state of a test is therefore kept per thread instead:

- `DriverManager` holds the browser in a `ThreadLocal<WebDriver>`. Tests reach it through `driver()` in `BaseTest`,
  and the failure listener takes the browser of the failed test from it.
- `ApiBaseTest` keeps the cleanup actions and the Admin API session per thread, and `BaseTest` the download folder.

TestNG runs the setup, the body and the teardown of a test on the same thread, and a retry right after on that thread
too. Threads are reused for the next test, so the browser is quit and removed from the thread when a test ends; a
thread that still has a browser refuses to start a second one.

Without the `ThreadLocal`, two tests of one class would write their browser into the same field: the first would then
click in the browser of the second, and quit it while the second is still running, leaving its own browser open.

### Downloads

Every test gets its own download folder, `target/downloads/<random id>/`, so that tests running in parallel never
see each other's files. The folder is removed after the test unless something was downloaded into it. The browser
writes a download under a temporary name first (`.crdownload` in Chrome and Edge, `.part` in Firefox), so a download
counts as finished when the file exists and no temporary file is left. Chrome and Edge are set to save PDF files
instead of opening them in their viewer.

### Testing on the public demo

The demo is shared by everyone and reset at any time, which shapes the tests that run on it:

- Every record a test creates has a unique name (`Auto_<date>_<time>_<random>`), and the test looks for exactly
  that record, never for "the first row" or a count of rows, since others add and delete data at the same time.
- Admin's own data, including the password, is never changed; tests that need to change a user create their own
  user and delete it afterwards.
- Tests that need the mail catcher or the database are skipped on the demo with the reason in the report. The
  nightly run on `staging` runs them.
- Where the demo is configured differently from a fresh installation, such as the password policy, the
  environment's properties file describes it.
- The demo is slower and less predictable than a local environment, so a failure that looks like an environment
  problem is retried once.

## Defects Found

Defects of OrangeHRM 5.9.1 that the tests ran into.

**No current leave period on its last day.** On the last day of a leave period (31 December with the default period),
`GET /api/v2/leave/leave-period` answers 500 and the log shows
`LeavePeriodModel::__construct(): Argument #1 ($leavePeriod) must be of type LeavePeriod, null given`. The Holidays
page then shows no date filter and "(NaN) Records Found". `LeavePeriodService::getCurrentLeavePeriodByDate` looks for
the period with `startDate <= now <= endDate`, but `endDate` is midnight at the start of the last day, so the current
time never fits during that day. The public demo answers 500 as well. Found by the run of the full suite on
31 December 2026, in which every test that gives leave failed.

**A validation message disappears right after the page loads.** Contact Details checks the stored email addresses
half a second after it loads. If an address in the wrong format is typed in that time, its message shows and then
disappears when that check ends. The form also ignores Save while a field is being checked, so a click in that time
does not bring the message back. INFO-02 clicks Save again until the message is shown.

## Test Cases

Manual test case specifications are documented in [docs/test-cases.md](docs/test-cases.md).

## Roadmap

- Cover more modules: Recruitment, Time and Performance.
- Accessibility checks of the main pages with axe-core.
- Check the API answers against a JSON schema.
- Run the browsers in a cloud grid as well as in Docker.
- Move to Allure Java 3 once its integrations for TestNG and REST Assured are stable.
