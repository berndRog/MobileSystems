#!/usr/bin/env bash
set -euo pipefail

git add -A
git diff --cached --check
git diff --cached --stat
