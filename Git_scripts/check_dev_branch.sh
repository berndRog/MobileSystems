#!/usr/bin/env bash
set -euo pipefail

git branch --show-current
git status
git diff --check
git diff --stat
