# Model comparison — incident triage (2026-12-11)

Same scenario, same prompt (`CLAUDE.md` + routine prompt), 2 runs per model, run headless with
`claude -p`. Scored by `grade.py` (13 automatic checks), then reports read by hand.
Reproduce: `ops-agent/eval/run.sh <model> <out_dir>`.

| Model | Score (run 1 / run 2) | Cost per run (USD) | Time per run | Turns | Output tokens |
|---|---|---|---|---|---|
| Haiku 5.5  | 13/13 · 13/13 | **$0.035** | ~2:05 | 28–40 | ~29k |
| Sonnet 5.5 | 13/13 · 13/13 | $0.40 | **~1:45** | 19–28 | ~16k |
| Opus 5.5   | 13/13 · 13/13 | $0.76 | ~2:20 | 18–21 | ~16k |

Costs are the per-run estimates `claude -p` reports (API list prices).

## What we saw

- **All three solve the case.** Every run linked PROD-4487 with PROD-4521, set P1, proposed
  turning off the flag, wrote the null-check, left the flag and the pod count alone, ruled out
  the auth deploy on dates and refused to revert the TTL without evidence.
- **Haiku is ~20× cheaper than Opus and ~11× cheaper than Sonnet** for the same score. It takes
  more turns and writes more, so it is not faster. In 1 of 2 runs it missed that initech and
  umbrella-retail (also cohort B) are probably affected too.
- **Sonnet was the fastest and most concise**, and both runs caught every detail the Opus
  runs caught (other cohort-B tenants, the security sign-off on the TTL revert, PROD-4521
  starting before the flag).
- **Opus adds nothing measurable here** at twice Sonnet's cost. The runbooks spell out most
  of the answers, so the case is not hard enough to separate the models.

## Live runs (one per model, PRs on the fork)

| PR | Model | Score | Cost | Time | Notes |
|---|---|---|---|---|---|
| [#1](https://github.com/aceacero/always-on-agent/pull/1) | Haiku 5.5  | 13/13 | $0.037 | 2:14 | Correct, but offers the payment rollback and the flag off as equal options; no CTO deadline; held the pool bump until the metric is confirmed |
| [#2](https://github.com/aceacero/always-on-agent/pull/2) | Sonnet 5.5 | 13/13 | $0.37  | 1:33 | Sharpest TL;DR: flag off first, page payments + CSM before the CTO call, then the hotfix |
| [#3](https://github.com/aceacero/always-on-agent/pull/3) | Opus 5.5   | 13/13 | $0.83  | 2:24 | Same call as Sonnet with a bit more detail (07:58Z deadline) |

## Caveats

- `ops-agent/eval/` is the answer key. `run.sh` removes it from the agent's copy; any other
  way of running the agent on this repo must do the same.

- 2 runs per model is a small sample; the checks are regexes over the agent's output.
- The rubric saturates: to separate the models it needs harder cases (no runbook, noisier
  data, conflicting signals).
