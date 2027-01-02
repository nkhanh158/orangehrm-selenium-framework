#!/usr/bin/env bash
# Static checks of the self-review checklist (docs/self-review.md), run on the files Git tracks or would track.
# Prints every offending line, or only its file and line number when the line may hold a secret, and exits with 1 if
# any check fails.
#
# Usage: scripts/self-review.sh

set -uo pipefail
cd "$(dirname "$0")/.."

failed=0

# Prints the lines of Java source found by git grep, without comment lines.
code_lines() {
    git grep -n --untracked -I -E "$@" | awk -F: '{ line = $0; sub(/^[^:]*:[^:]*:/, "", line) } line !~ /^[[:space:]]*(\/\/|\/\*|\*)/'
}

# Framework self-tests check the framework itself with made-up hosts and values; they are not tests of OrangeHRM.
without_self_tests() {
    grep -vE '^src/test/java/com/orangehrm/(api|config|data|driver|failures|models|utils)/[A-Za-z]+Test\.java:'
}

report() {
    local title=$1 findings=$2
    if [ -z "$findings" ]; then
        echo "PASS  $title"
    else
        echo "FAIL  $title"
        sed 's/^/      /' <<< "$findings"
        failed=1
    fi
}

report "No Thread.sleep" \
    "$(code_lines '(Thread|TimeUnit\.[A-Z]+)\.sleep[[:space:]]*\(' -- '*.java')"

report "No locators or findElement in test classes" \
    "$(code_lines '\bBy\.|@FindBys?\b|findElements?[[:space:]]*\(|import org\.openqa\.selenium\.By;' -- 'src/test/java/*.java')"

report "No assertions in page objects or anywhere else in the framework" \
    "$(code_lines 'import (static )?org\.(testng|junit|assertj)|\bAssert\.|\bassert[A-Z][A-Za-z]*[[:space:]]*\(|^[[:space:]]*assert[[:space:]]' -- 'src/main/java/*.java')"

# FrameworkConstants holds the defaults used when a configuration file does not set a value.
report "No URLs, hosts or absolute file paths in Java code" \
    "$(code_lines '"[^"]*([a-z]+://|localhost|\b[0-9]{1,3}(\.[0-9]{1,3}){3}\b|[A-Za-z]:\\\\|/(home|Users|tmp)/)' \
        -- '*.java' ':!src/main/java/com/orangehrm/config/FrameworkConstants.java' | without_self_tests)"

# Every password and database account of the configuration files must be read from there, never written in Java.
secrets=$(sed -nE 's/^([A-Za-z]*Password|dbUser)=(.+)$/\2/p' src/test/resources/config/*.properties | tr -d '\r' | sort -u)
credential_lines=""
while IFS= read -r secret; do
    [ -n "$secret" ] || continue
    found=$(git grep -n --untracked -I -F "\"$secret\"" -- '*.java' | cut -d: -f1,2)
    [ -z "$found" ] || credential_lines+="$found"$'\n'
done <<< "$secrets"
report "No credentials of the configuration files in Java code" "${credential_lines%$'\n'}"

report "No build output, reports, logs or local secrets in Git" \
    "$(git ls-files | grep -E '(^|/)(target|allure-results|allure-report|\.allure|logs|test-output|downloads)/|\.log$|\.env$' \
        | grep -vE '^docker/[a-z]+\.env$')"

report "No private keys or access tokens in Git" \
    "$(git grep -n --untracked -I -E -e '-----BEGIN [A-Z ]*PRIVATE KEY-----' -e '\b(ghp|gho|ghs|github_pat)_[A-Za-z0-9_]{20,}' \
        -e '\bAKIA[0-9A-Z]{16}\b' -e '\bxox[abp]-[A-Za-z0-9-]{10,}' | cut -d: -f1,2)"

exit $failed
