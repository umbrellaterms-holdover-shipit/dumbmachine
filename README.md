# Dumb Machine learning games

Dumb Machine M0 learns sparse word behavior from real sentence contexts. It stores
provenance sentences, lexical substitution queries, oracle judgments, candidate
populations, experiment decisions, resumable learning games, and holdouts in SQLite. It does not
use POS tags and it never materializes a dense word-by-query matrix.

## Install and try it

```powershell
python -m pip install -e ".[dev]"
dumbmachine ingest --corpus path/to/indexed_conversations.zip
dumbmachine status
dumbmachine discover --name sandwich-context --seed-query 193 --steps 10
dumbmachine discover --name profiled --seed-query 193 --steps 10 --profile
dumbmachine learn-word devour --steps 10
dumbmachine game list
dumbmachine game show 1
dumbmachine game resume 1 --steps 5
dumbmachine experiment discovery-sweep --queries 20 --steps-per-query 30 --seed 42
dumbmachine experiment discovery-sweep --resume 1
dumbmachine experiment probe-sweep --words 20 --queries-per-word 30 --seed 42
dumbmachine experiment probe-sweep --resume 2
dumbmachine experiment probe-sweep --words 20 --queries-per-word 30 --seed 42 --workers 10
dumbmachine experiment probe-sweep --words 50 --queries-per-word 50 --anchor-words 25 --anchor-queries 25 --seed 46 --workers 10
dumbmachine experiment latent-holdout --holdout 0.20 --splits 20 --seed 42
dumbmachine experiment latent-holdout --holdout 0.20 --splits 20 --seed 42 --include-prediction-details
dumbmachine experiment latent-holdout --source run --run-id 4 --splits 20
dumbmachine experiment endpoint-learning-curve --support-levels 2,5,10,15,20,25,30,40 --min-word-support 50 --trials-per-word 5 --seed 42 --ranks 1,2,3,4,6
dumbmachine experiment active-endpoint-acquisition --checkpoints 0,1,2,3,5,8,10,15,20 --min-word-support 30 --trials-per-word 3 --seed 42 --ranks 1,2,3,4,6 --target-folds 5
dumbmachine active-sweep --judgments 50000 --workers 10 --exploration 0.15 --refit-every 100 --seed 47
dumbmachine inspect query 1
dumbmachine inspect word eat
dumbmachine evaluate
```

## End-to-end dumb pipeline

Canonical observations now feed a reusable latent membership model (“behavioral
colors”). `learn-word` uses target-conditioned active acquisition by default;
inferred probabilities remain beliefs and are never written as observations.
The same membership boundary drives conservative grammar induction and a small
backtracking constraint search over query-backed slots.

```powershell
dumbmachine learn-word monster --steps 10 --strategy active-latent
dumbmachine learn-sentence 4286697 --steps 10 --strategy active-latent
dumbmachine inspect-query 4286697
dumbmachine mine-grammars --candidate-limit 1000 --keep-limit 100
dumbmachine grammar list --limit 20
dumbmachine grammar inspect 1
dumbmachine find-sentences --word monster --word sandwich --limit 10
dumbmachine find-sentences --word monster --position monster:2 --limit 10
dumbmachine nearest-words monster --limit 20
dumbmachine nearest-queries 4286697 --limit 20
```

Grammars preserve source token order, lock literal tokens, and represent variable
positions by their original substitution-query IDs. Search uses the original
query context independently for each slot; interactions between multiple
simultaneous substitutions are intentionally left for a later version.
`learn-word` holds a word fixed and actively selects sentence holes;
`learn-sentence` is its transpose, holding a query fixed and selecting words from
a reusable supported, high-entropy, behaviorally diverse probe panel. Grammar
mining is always zero-oracle: it promotes existing queries only when canonical
evidence already contains a valid non-provenance substitution. Queries sharing
one provenance sentence merge into one grammar; all unproven positions remain
literal. Use `learn-sentence QUERY_ID` explicitly before mining when a query
needs more evidence.

The default database is `data/dumbmachine.db`. Ingestion accepts the canonical
conversation ZIP used by the earlier project, a JSONL file containing `role` and
`text`, or a UTF-8 text file (one document per line). Pass `--wordlist` to add the
full external vocabulary before ingesting corpus sentences.

`active-sweep` is the production sparse-graph acquisition loop. It alternates
word-centered and query-centered uncertainty probes, reserves a seeded random
exploration fraction, dispatches each adaptive batch through the bounded
concurrent oracle executor, commits every returned judgment immediately, and
periodically refits the rank model. Runs are persisted and resumable with
`dumbmachine active-sweep --resume RUN_ID --workers 10`; already observed pairs
and duplicates within a batch are never dispatched.

The DeepSeek oracle uses OpenRouter. Create `openrouter.key` in the repository
root containing only the API key. Endpoint, model, timeout, key path, and database
path are configured in `src/dumbmachine_learning/settings.py`; the default model
is `deepseek/deepseek-chat`. No paid call is made by tests, and `openrouter.key`
is ignored by Git.

Corpus ingestion displays a live TQDM progress bar with message, sentence, query,
vocabulary, and skipped-item counts. It tokenizes and writes in batches, caches
word IDs, and records each provenance word as a grounded VALID observation.
Programmatic ingestion stays quiet unless passed `progress=True`.

## Design notes

- `words`, `queries`, and `observations` are the sparse bipartite graph.
- Query text is reconstructed from ordered provenance tokens.
- `candidate_populations` are persistent and query utility is computed relative
  to one population, never stored as a global query score.
- `learning_games` own local candidate state, append-only constraints, step
  history, and candidate snapshots, so games can be paused and resumed.
- Query retrieval is bounded before local scoring. Experiment selection chooses
  the `(query, word)` pair and records its rationale and timing.
- Fixed-query discovery uses indexed sparse lookups and deterministic seeded
  random tie-breaking, rather than lexical/word-ID ordering. `--profile` prints
  its retrieval, observation, unknown lookup, word-selection, and persistence timings.
- Discovery is anchored to its required seed query and records direct evidence.
- Word-identification games eliminate only candidates with known contradictory
  evidence; candidates with UNKNOWN membership remain possible.
- Exploitation utility is computed only from known evidence. Sparse exploration
  value is recorded separately, so ignorance is not treated as a perfect split.
- Candidate history uses append-only elimination deltas rather than full snapshots.
- Observed/provenance evidence is separated from replaceable inferred membership
  behind the `MembershipModel` boundary.
- Unknown is an absence of evidence, not an invalid judgment.
- The Bayesian membership estimator is deliberately replaceable.
- Game-step and experiment rows are immutable history, including policy, reason, utility,
  candidate population, input sentence, and cache status.
- Schema migrations are applied transactionally and tracked by version.

Run `dumbmachine --help` for all commands and `pytest` for the test suite.
The former M0 session loop remains available only as `legacy-learn` for baseline
comparison; learning games are the canonical active-learning path.

Every CLI command streams its console output to a report in
`data/reports/` as it runs. Console progress remains visible, and partial reports
remain useful if a long-running command is interrupted.

Discovery sweeps persist their complete seed-query plan before the first oracle
call, create ordinary discovery games for each seed, and can resume by run ID.
They produce consolidated text and JSON reports containing sampled partitions,
timings, sparse word signatures, pairwise observed overlap, and descriptive
summary statistics.
Automatically named sweep artifacts use their persistent experiment run IDs,
for example `discovery-sweep-run-17.txt` and `probe-sweep-run-18.json`.

Probe sweeps operate on the transposed sparse matrix: they select words using
query-population-local observed partition utility and separate exploration value,
then test each probe across one shared bounded query population. This deliberately
builds comparable rectangular patches while writing judgments to the same
canonical `observations` table. Probe reports include word signatures, overlap,
population-dependent utility, coverage, and cache/oracle accounting.

Probe sweeps can reserve supported, high-entropy canonical words and queries as
anchors. The full anchor/exploratory rectangle is persisted before execution as
AA, AE, EA, and EE cells, including already-known cells that become cache hits.
Reports include endpoint roles, evidence metadata, quadrant totals, overlap,
connectivity, and anchor shortages. Omit the anchor options for the original fully
exploratory behavior. Support thresholds default to 20 and can be changed with
`--anchor-min-word-support` and `--anchor-min-query-support`.

Both experiment harnesses accept `--workers N`. Planning and selection remain
deterministic and serialized; only frozen remote oracle requests run concurrently.
SQLite reads/writes remain on the main thread. Transient 429/5xx, connection, and
timeout failures use bounded exponential-backoff retries (including `Retry-After`),
and exhausted work stays resumable. Reports distinguish wall time from summed
oracle latency and include retries, failures, throughput, and effective concurrency.

`latent-holdout` is a zero-oracle diagnostic over the canonical accumulated
observation graph by default. It iteratively prunes to configurable word/query
support thresholds, identifies connected bipartite components, and evaluates the
largest supported component without densifying it or inventing negative labels.
`--source run --run-id N` retains exact probe-pair diagnostics. It
uses deterministic support-preserving cell holdouts and compares global,
query-only, word-only, additive word/query bias, and small low-rank interaction
models. Text and JSON reports are named `latent-holdout-run-N.*` and include
calibration/classification metrics, paired latent-vs-bias comparisons, support
diagnostics, and representative held-out predictions.
Entropy-stratified sections compute each query's smoothed permissiveness from
that split's training edges only, then compare query-only and latent predictions
in low-, medium-, and high-entropy bands. Reports also include permissiveness
bands, per-query latent gains, and the descriptive correlation between training
query entropy and rank-1 log-loss improvement.

Latent-holdout JSON reports are compact by default: aggregate, split, entropy,
permissiveness, query, coverage, and bounded prediction diagnostics remain in the
main `latent-holdout-run-N.json`, while the complete per-cell prediction dump is
omitted. Pass `--include-prediction-details` to write those records separately as
`latent-holdout-run-N-details.json`.

