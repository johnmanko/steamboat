#!/usr/bin/env bash
# Checks a pull request against the names in README.md.
# Release Please branches (release-please--*) are skipped.

set -euo pipefail

types='feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert'
branch_re="^(${types})/([1-9][0-9]*)/([a-z0-9]+(-[a-z0-9]+)*)$"
header_re="^(${types})\\(#([1-9][0-9]*)\\)!?: [^[:space:]].*$"

errors=()

fail() {
  errors+=("$1")
}

if [[ "${HEAD_REF}" == release-please--* ]]; then
  echo "Release Please pull request. Branch, commit, and title names are not checked."
  exit 0
fi

if [[ ! "${HEAD_REF}" =~ ${branch_re} ]]; then
  fail "Branch '${HEAD_REF}' must look like fix/58/renames-menu-item."
else
  branch_type="${BASH_REMATCH[1]}"
  issue="${BASH_REMATCH[2]}"
fi

if [[ ! "${PR_TITLE}" =~ ${header_re} ]]; then
  fail "Pull request title must look like fix(#58): renames menu item. Got: ${PR_TITLE}"
else
  title_type="${BASH_REMATCH[1]}"
  title_issue="${BASH_REMATCH[2]}"
  if [[ -n "${branch_type:-}" && ( "${title_type}" != "${branch_type}" || "${title_issue}" != "${issue}" ) ]]; then
    fail "Pull request title uses ${title_type}(#${title_issue}). The branch uses ${branch_type} and issue #${issue}."
  fi
fi

subjects=()
while IFS= read -r subject; do
  [[ -z "${subject}" ]] && continue
  subjects+=("${subject}")
done < <(git log --format=%s "${BASE_SHA}..${HEAD_SHA}")

if [[ ${#subjects[@]} -eq 0 ]]; then
  fail "This pull request has no commits to check."
fi

for subject in "${subjects[@]}"; do
  if [[ ! "${subject}" =~ ${header_re} ]]; then
    fail "Commit must look like fix(#58): renames menu item. Got: ${subject}"
    continue
  fi
  commit_type="${BASH_REMATCH[1]}"
  commit_issue="${BASH_REMATCH[2]}"
  if [[ -n "${branch_type:-}" && ( "${commit_type}" != "${branch_type}" || "${commit_issue}" != "${issue}" ) ]]; then
    fail "Commit uses ${commit_type}(#${commit_issue}). The branch uses ${branch_type} and issue #${issue}. Got: ${subject}"
  fi
done

if [[ -n "${issue:-}" && -n "${GH_TOKEN:-}" && -n "${REPO:-}" ]]; then
  if ! payload="$(gh api "repos/${REPO}/issues/${issue}" 2>/dev/null)"; then
    fail "Issue #${issue} does not exist. Open the issue before the pull request."
  elif jq -e '.pull_request' >/dev/null <<<"${payload}"; then
    fail "#${issue} is a pull request. The scope has to be an issue."
  fi
fi

if [[ ${#errors[@]} -gt 0 ]]; then
  for message in "${errors[@]}"; do
    echo "::error::${message}"
  done
  exit 1
fi

echo "Branch, commits, and title match ${branch_type}(#${issue})."
