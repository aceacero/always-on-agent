#!/usr/bin/env bash
# Run the triage agent once with a given model on a fresh copy of the repo, then grade it.
# Usage: ops-agent/eval/run.sh <model> <out_dir>      e.g. run.sh claude-sonnet-5-5 /tmp/evals/sonnet-1
set -euo pipefail
MODEL=$1; OUT=$2
SRC=$(cd "$(dirname "$0")/../.." && pwd)
rm -rf "$OUT" && mkdir -p "$OUT/repo"
git -C "$SRC" archive HEAD | tar xf - -C "$OUT/repo"
rm -rf "$OUT/repo/ops-agent/eval"          # the agent must not see the answer key
cd "$OUT/repo"
git init -q && git add -A && git -c user.email=eval@local -c user.name=eval commit -qm seed

PROMPT="$(sed 1d ops-agent/routine-prompt.md)

DRY RUN: there is no remote. For step 9, commit on the branch locally and print the PR title and body instead of opening a PR."

claude -p "$PROMPT" --model "$MODEL" --output-format json \
  --permission-mode acceptEdits \
  --allowedTools "Read" "Edit" "Write" "Glob" "Grep" \
    "Bash(git:*)" "Bash(ls:*)" "Bash(cat:*)" "Bash(mkdir:*)" "Bash(jq:*)" "Bash(date:*)" \
  > "$OUT/result.json" 2> "$OUT/stderr.log" || true

python3 "$SRC/ops-agent/eval/grade.py" "$OUT" | tee "$OUT/grade.json"
