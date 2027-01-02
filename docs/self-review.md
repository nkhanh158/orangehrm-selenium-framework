# Self-review

The checklist this framework was reviewed against before its first release, how each item was checked and what came
out. Checked on 1 and 2 January 2027, against OrangeHRM 5.9.1 in the `staging` environment unless stated otherwise.

| # | Item | How it was checked | Result |
| --- | --- | --- | --- |
| 1 | No `Thread.sleep` anywhere | [scripts/self-review.sh](../scripts/self-review.sh), in CI before every run | Met |
| 2 | No locators or `driver.findElement` in test classes | the same script | Met |
| 3 | No assertions in page classes | the same script, on the whole framework (`src/main`) | Met |
| 4 | No URLs, accounts or file paths hard-coded in Java | the same script | Met |
| 5 | No real passwords, `target`, reports or logs committed | the same script, on the files Git tracks | Met |
| 6 | The regression suite passes 5 times in a row | 5 runs one after the other, no retries | **Not met:** 1 failure in 685 test runs, see below |
| 7 | Every test passes when run on its own | each of the 53 UI, API and database test methods in its own Maven run, no retries | Met: 53 of 53 |
| 8 | Stable in parallel with 3 threads | the `parallel` suite on Selenium Grid, no retries; CI | Met |
| 9 | CI green, report link working | a run of the full suite on `main` | Met |
| 10 | Commits spread over several weeks, with pull requests | `git log`, GitHub | Partly met, see below |

## Static checks (items 1 to 5)

`scripts/self-review.sh` searches the files Git tracks, or would track, and prints every breach with its file and
line. Lines that may hold a secret are reported by file and line only, because CI logs are public. It makes two
exceptions, both stated in the script: `FrameworkConstants`, which holds the defaults used when a configuration
file sets no value, and the self-tests of the framework, which test URL handling with made-up hosts.

The CI workflow runs the script in its own job before the tests, so a breach fails the run within seconds and the
checks stay met after this review. Each check was tested with planted breaches, in Git Bash on Windows and on Linux.

## Regression 5 times in a row (item 6)

Chrome, headless, `-DretryCount=0`, one run after the other:

| Run | Tests | Passed | Failed | Duration |
| --- | --- | --- | --- | --- |
| 1 | 137 | 137 | 0 | 13 min 44 s |
| 2 | 137 | 137 | 0 | 14 min 6 s |
| 3 | 137 | 137 | 0 | 15 min 16 s |
| 4 | 137 | 136 | 1 | 14 min 58 s |
| 5 | 137 | 137 | 0 | 14 min 11 s |

The failure was JOB-02 (`JobTitleTest.shouldRejectTitleThatAlreadyExists`, first data row). After a click on
**Add**, the Job Title field did not appear within the 15-second timeout. The access log of the application shows
that the browser requested the Add Job Title page and got it at once (HTTP 200), then loaded the header picture and
requested nothing else for 15 seconds; a normal load goes on to fetch the translations and check the title while it is
typed. The page was served, but the form was not rendered in the browser. The application logged no error.

`JobTitleTest` was then run 15 more times, 75 test runs, without a failure. That makes 1 failure in 760 runs of these
tests without retries. With the default retry (`retryCount=1`) the run would have passed, and the report would show
the retry. The screenshot of the failure was lost because the next run started with `mvn clean`: a measurement of
stability has to keep the results of every run.

## Each test on its own (item 7)

Each of the 53 test methods of `com.orangehrm.tests` ran in its own Maven run (`-Dtest=Class#method`), which is 70
test runs with the data-driven rows. None depends on another test having run first. The 4 leave tests were run on
1 January; on 31 December they fail because of the [leave period defect](../README.md#defects-found) of OrangeHRM.

## Parallel with 3 threads (item 8)

The `parallel` suite runs three test methods at a time, then the `serial` group alone:

| Where | Browser | Tests | Passed | Retries | Duration |
| --- | --- | --- | --- | --- | --- |
| Selenium Grid on this machine | Chrome | 137 | 137 | none allowed | 4 min 42 s |
| Selenium Grid on this machine | Firefox | 137 | 137 | none allowed | 6 min 21 s |
| [CI #14](https://github.com/nkhanh158/orangehrm-selenium-framework/actions/runs/53162901262) | Chrome and Firefox | 274 | 274 | 0 | 5 min 1 s |

Test data stayed clean: after every run the database held the baseline records only (1 user, 61 employees, no leave,
entitlements or locations).

## CI and report (item 9)

[CI #14](https://github.com/nkhanh158/orangehrm-selenium-framework/actions/runs/53162901262), the full suite on
`main` in both browsers, passed and published its report to
[GitHub Pages](https://nkhanh158.github.io/orangehrm-selenium-framework/).

## Commit history (item 10)

`main` has 67 commits and 28 merged pull requests, from 17 November to 31 December 2026. The commits fall on 11 days
in 4 of those 7 weeks; weeks 49, 51 and 52 have none. The history is kept as it happened.

## A fresh clone

The repository was cloned from GitHub into an empty folder and run as the [README](../README.md#getting-started) says,
with an empty Maven cache: the smoke suite passed 75 of 75 on the public demo in 3 min 47 s, dependency downloads
included, and `mvn allure:report` built the report.
