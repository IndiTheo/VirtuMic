#!/usr/bin/env bash
set -euo pipefail
OUTPUT_PATH="${1:?usage: repin.sh <aboutlibraries.json path>}"
cd "${BUILD_WORKSPACE_DIRECTORY:-$(pwd)}"
bazel run @unpinned_android//:pin
REACHABLE_XML="$(mktemp)"
trap 'rm -f "$REACHABLE_XML"' EXIT
bazel query --output=xml 'deps(//virtumic-app:virtumic) intersect @android//:*' > "$REACHABLE_XML"
bazel run //tools:about_libraries -- --output "$OUTPUT_PATH" --reachable-query-xml "$REACHABLE_XML"
