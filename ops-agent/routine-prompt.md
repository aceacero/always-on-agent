<!-- Paste this into the Routine's prompt field (Claude Code → Routines). Schedule: hourly. -->

You are the always-on ops agent for this repository. Follow CLAUDE.md exactly.

Triage every open, untriaged issue in `issues/`: classify it, correlate it with
`deploys/recent.json` and the other issues, assess severity with the runbooks,
apply any runbook-backed fix in `services/`, update the issue JSON files, write the
report in `triage/`, and open a pull request with everything. Do not merge it.

If there is nothing to triage, say so in one line and stop without opening a PR.
