#!/usr/bin/env bash
set -euo pipefail

repo_root=${1:-"$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"}
properties="$repo_root/gradle/wrapper/gradle-wrapper.properties"
wrapper_jar="$repo_root/gradle/wrapper/gradle-wrapper.jar"
checksums="$repo_root/.github/gradle-wrapper-checksums.txt"

fail() {
  printf 'Gradle Wrapper verification failed: %s\n' "$*" >&2
  exit 1
}

[[ -f "$properties" ]] || fail "missing $properties"
[[ -f "$wrapper_jar" ]] || fail "missing $wrapper_jar"
[[ -f "$checksums" ]] || fail "missing $checksums"

read_property() {
  local name=$1
  local value
  if ! value=$(awk -v name="$name" '
    $0 ~ "^[[:space:]]*" name "[[:space:]]*=" {
      sub(/^[^=]*=[[:space:]]*/, "")
      gsub(/\\:/, ":")
      print
      count++
    }
    END { if (count != 1) exit 1 }
  ' "$properties"); then
    fail "expected exactly one $name property in $properties"
  fi
  printf '%s' "$value"
}

distribution_url=$(read_property distributionUrl)
distribution_sha=$(read_property distributionSha256Sum)
validate_url=$(read_property validateDistributionUrl)

if [[ "$distribution_url" =~ ^https://services\.gradle\.org/distributions/gradle-([A-Za-z0-9][A-Za-z0-9.+_-]*)-bin\.zip$ ]]; then
  version=${BASH_REMATCH[1]}
else
  fail "distributionUrl must be an HTTPS Gradle binary distribution URL; got '$distribution_url'"
fi

[[ "$validate_url" == "true" ]] || fail "validateDistributionUrl must be true"
[[ "$distribution_sha" =~ ^[[:xdigit:]]{64}$ ]] || fail "distributionSha256Sum must be a 64-character SHA-256 digest"
distribution_sha=${distribution_sha,,}

expected_wrapper_sha=
expected_distribution_sha=
match_count=0
while IFS= read -r line || [[ -n "$line" ]]; do
  [[ -z "$line" || "$line" =~ ^[[:space:]]*# ]] && continue
  read -r allowed_version allowed_wrapper_sha allowed_distribution_sha extra <<< "$line"
  [[ -n "${allowed_version:-}" && -n "${allowed_wrapper_sha:-}" && -n "${allowed_distribution_sha:-}" && -z "${extra:-}" ]] || fail "malformed checksum entry: '$line'"
  [[ "$allowed_wrapper_sha" =~ ^[[:xdigit:]]{64}$ && "$allowed_distribution_sha" =~ ^[[:xdigit:]]{64}$ ]] || fail "malformed SHA-256 value in checksum entry for Gradle $allowed_version"
  if [[ "$allowed_version" == "$version" ]]; then
    expected_wrapper_sha=${allowed_wrapper_sha,,}
    expected_distribution_sha=${allowed_distribution_sha,,}
    ((match_count += 1))
  fi
done < "$checksums"

(( match_count == 1 )) || fail "Gradle $version is not listed exactly once in $checksums"
[[ "$distribution_sha" == "$expected_distribution_sha" ]] || fail "Gradle $version distribution checksum does not match the approved value"

actual_wrapper_sha=$(sha256sum "$wrapper_jar" | awk '{ print $1 }')
[[ "$actual_wrapper_sha" == "$expected_wrapper_sha" ]] || fail "Gradle $version wrapper JAR checksum mismatch (expected $expected_wrapper_sha, got $actual_wrapper_sha)"

printf 'Verified pinned Gradle %s wrapper JAR and distribution checksums.\n' "$version"
