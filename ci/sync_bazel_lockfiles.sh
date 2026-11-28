#!/usr/bin/env bash
# Regenerate Bazel and Maven lockfiles after Renovate updated MODULE.bazel.
#

set -euo pipefail
export MISE_CONFIG_FILE="ci/build-mise.toml"
eval "$(mise activate bash --quiet)"

# Repin every maven lockfile unconditionally. The pin target recomputes the
# input signature and rewrites the lockfile only when it differs, so running it
# for unchanged repositories is a no-op.
for repo in android kotlin security framework; do
  echo "Repinning ${repo}..."
  REPIN=1 bazel run --config=ci "@unpinned_${repo}//:pin"
done

bazel mod deps --lockfile_mode=update
