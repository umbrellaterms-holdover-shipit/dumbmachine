from __future__ import annotations

import json
import random
import statistics
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from scipy.special import expit
from tqdm import tqdm

from .db.database import Database
from .models import Judgment
from .oracle.base import GrammarOracle
from .oracle.execution import OracleWorkItem, OracleWorkResult, execute_bounded
from .queries.generation import substitute
from .representation.latent import LatentMembershipModel


@dataclass(frozen=True)
class SweepCandidate:
    word_id: int
    query_id: int
    mode: str
    selection_origin: str
    centered_axis: str
    probability: float | None
    score: float | None
    word_support: int
    query_support: int


@dataclass(frozen=True)
class ActiveSweepResult:
    run_id: int
    report_path: Path
    json_path: Path
    new_judgments: int


class ActiveSweep:
    """Batched, resumable acquisition over a sparse word/query graph."""
    def __init__(self, db: Database, oracle: GrammarOracle) -> None:
        self.db, self.oracle = db, oracle
        self._last_pool_diagnostics: dict[str, int] = {}

    def create(self, judgments: int, workers: int = 10, seed: int = 42,
               exploration: float = .15, refit_every: int = 100, rank: int = 3,
               output: Path | None = None, pool_size: int = 96) -> int:
        if judgments < 1 or workers < 1 or refit_every < 1 or rank < 1:
            raise ValueError("judgments, workers, refit-every, and rank must be positive")
        if not 0 <= exploration <= 1:
            raise ValueError("exploration must be between zero and one")
        config = {"judgments": judgments, "workers": workers, "seed": seed,
                  "exploration": exploration, "refit_every": refit_every,
                  "rank": rank, "pool_size": pool_size}
        cursor = self.db.connection.execute(
            """INSERT INTO experiment_runs(kind,seed,query_count,steps_per_query,oracle,oracle_version,config_json,report_path)
               VALUES ('active-sweep',?,?,?,?,?,?,?)""",
            (seed, judgments, refit_every, self.oracle.name, self.oracle.version,
             json.dumps(config, sort_keys=True), str(output) if output else None))
        self.db.connection.commit()
        return int(cursor.lastrowid)

    def run(self, run_id: int, *, workers: int | None = None,
            output: Path | None = None, progress: bool = True) -> ActiveSweepResult:
        run = self.db.connection.execute("SELECT * FROM experiment_runs WHERE id=?", (run_id,)).fetchone()
        if run is None or run["kind"] != "active-sweep":
            raise KeyError(f"unknown active sweep {run_id}")
        config = json.loads(run["config_json"])
        if workers is not None:
            config["workers"] = workers
        workers = int(config["workers"])
        budget, seed = int(config["judgments"]), int(config["seed"])
        exploration, refit_every = float(config["exploration"]), int(config["refit_every"])
        rank, pool_size = int(config["rank"]), int(config.get("pool_size", 96))
        self.db.connection.execute(
            "UPDATE experiment_runs SET status='active',config_json=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
            (json.dumps(config, sort_keys=True), run_id))
        self.db.connection.commit()
        started = time.perf_counter()
        counts = self._counts(run_id)
        initial_complete = counts["complete"]
        bar = tqdm(total=budget, initial=counts["complete"], desc=f"Active sweep {run_id}",
                   unit="judgment", disable=not progress, dynamic_ncols=True)
        rng = random.Random(f"active-sweep:{seed}:{run_id}")
        refits = 0
        total_refits = int(config.get("refits_completed", 0))
        space = None
        completed_at_fit = -1
        batch_number = int(self.db.connection.execute(
            "SELECT COALESCE(MAX(batch),0) FROM active_sweep_pairs WHERE run_id=?", (run_id,)).fetchone()[0])
        frontier_words, frontier_queries = self._frontier(run_id)
        try:
            while counts["complete"] < budget:
                pending = self._pending(run_id)
                if not pending:
                    if space is None or counts["complete"] - completed_at_fit >= refit_every:
                        bar.set_postfix(stage="refitting latent model", refits=refits, refresh=True)
                        try:
                            space = LatentMembershipModel(
                                self.db, rank=rank, min_word_observations=50,
                                min_query_observations=5, progress=progress)
                        except ValueError:
                            space = None
                        completed_at_fit = counts["complete"]
                        refits += 1
                        total_refits += 1
                        config["refits_completed"] = total_refits
                        self.db.connection.execute(
                            "UPDATE experiment_runs SET config_json=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
                            (json.dumps(config, sort_keys=True), run_id))
                        self.db.connection.commit()
                    until_refit = max(1, refit_every - (counts["complete"] - completed_at_fit))
                    batch_size = min(budget - counts["complete"], workers * 2, until_refit)
                    batch_number += 1
                    candidates = self._select_batch(space, batch_size, exploration, rng, pool_size,
                                                    frontier_words, frontier_queries, run_id, batch_number,
                                                    (lambda diagnostics: tqdm.write(
                                                        "Active pool: "
                                                        f"adaptable sparse words={diagnostics['eligible_words']}, "
                                                        f"adaptable sparse queries={diagnostics['eligible_queries']}, "
                                                        f"established words={diagnostics['established_words']}, "
                                                        f"established queries={diagnostics['established_queries']}"))
                                                    if progress else None)
                    if self._last_pool_diagnostics:
                        config["latest_pool_diagnostics"] = self._last_pool_diagnostics
                        config["pool_rebuilds"] = int(config.get("pool_rebuilds", 0)) + 1
                        self.db.connection.execute(
                            "UPDATE experiment_runs SET config_json=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
                            (json.dumps(config, sort_keys=True), run_id))
                        self.db.connection.commit()
                        bar.set_postfix(stage="candidate pool", **self._last_pool_diagnostics,
                                        refresh=True)
                    if not candidates:
                        raise LookupError("could not find any unobserved candidate pairs")
                    self._persist_plan(run_id, batch_number, candidates)
                    pending = self._pending(run_id)
                bar.set_postfix(stage=f"batch {batch_number}", VALID=counts["valid"],
                                INVALID=counts["invalid"], UNCERTAIN=counts["uncertain"],
                                active=counts["active"], planned_explore=counts["planned_explore"],
                                fallback_explore=counts["fallback_explore"], refits=refits,
                                refresh=True)
                by_ordinal = {int(row["ordinal"]): row for row in pending}

                def items():
                    for row in pending:
                        word_id, query_id = int(row["word_id"]), int(row["query_id"])
                        if self.db.observation(query_id, word_id) is not None:
                            self.db.connection.execute(
                                "UPDATE active_sweep_pairs SET status='failed',error='pair already observed before dispatch' WHERE run_id=? AND ordinal=?",
                                (run_id, int(row["ordinal"])))
                            self.db.connection.commit()
                            continue
                        word = str(self.db.connection.execute(
                            "SELECT text FROM words WHERE id=?", (word_id,)).fetchone()[0])
                        yield OracleWorkItem(None, None, query_id, word_id,
                                             substitute(self.db, query_id, word), int(row["ordinal"]))

                def completed(result: OracleWorkResult, _completion: int) -> None:
                    nonlocal counts
                    row = by_ordinal[result.work_item.planned_ordinal]
                    if result.judgment is None:
                        self.db.connection.execute(
                            """UPDATE active_sweep_pairs SET status='failed',attempts=?,retry_attempts=?,
                               oracle_seconds=?,error=? WHERE run_id=? AND ordinal=?""",
                            (result.attempts, result.retry_attempts, result.oracle_seconds, result.error,
                             run_id, result.work_item.planned_ordinal))
                        self.db.connection.commit()
                        return
                    with self.db.transaction():
                        cursor = self.db.connection.execute(
                            """INSERT OR IGNORE INTO observations(query_id,word_id,judgment,oracle,oracle_version)
                               VALUES (?,?,?,?,?)""", (result.work_item.query_id, result.work_item.word_id,
                               int(result.judgment), self.oracle.name, self.oracle.version))
                        if not cursor.rowcount:
                            self.db.connection.execute(
                                "UPDATE active_sweep_pairs SET status='failed',error='observation appeared during dispatch' WHERE run_id=? AND ordinal=?",
                                (run_id, result.work_item.planned_ordinal))
                            return
                        self.db.connection.execute(
                            """UPDATE active_sweep_pairs SET status='complete',judgment=?,attempts=?,retry_attempts=?,
                               oracle_seconds=?,completed_at=CURRENT_TIMESTAMP WHERE run_id=? AND ordinal=?""",
                            (int(result.judgment), result.attempts, result.retry_attempts,
                             result.oracle_seconds, run_id, result.work_item.planned_ordinal))
                    counts = self._counts(run_id)
                    if result.judgment is Judgment.VALID:
                        frontier_words.add(result.work_item.word_id)
                        frontier_queries.add(result.work_item.query_id)
                    predicted = row["predicted_probability"]
                    if predicted is not None and abs(float(predicted) - int(result.judgment)) >= .7:
                        frontier_words.add(result.work_item.word_id)
                        frontier_queries.add(result.work_item.query_id)
                    bar.update(1)
                    bar.set_postfix(VALID=counts["valid"], INVALID=counts["invalid"],
                                    UNCERTAIN=counts["uncertain"], active=counts["active"],
                                    planned_explore=counts["planned_explore"],
                                    fallback_explore=counts["fallback_explore"], words=counts["words"],
                                    queries=counts["queries"], batch=int(row["batch"]), refits=refits,
                                    refresh=False)

                execute_bounded(items(), self.oracle, workers, completed)
                counts = self._counts(run_id)
            payload = self._report(run_id, config, counts, refits, total_refits,
                                   counts["complete"] - initial_complete, time.perf_counter() - started)
            report = output or (Path(run["report_path"]) if run["report_path"] else
                                Path("data/reports") / f"active-sweep-run-{run_id}.txt")
            report.parent.mkdir(parents=True, exist_ok=True)
            json_path = report.with_suffix(".json")
            report.write_text(self._render(payload), encoding="utf-8")
            json_path.write_text(json.dumps(payload, indent=2), encoding="utf-8")
            self.db.connection.execute(
                """UPDATE experiment_runs SET status='complete',report_path=?,completed_at=CURRENT_TIMESTAMP,
                   updated_at=CURRENT_TIMESTAMP WHERE id=?""", (str(report), run_id))
            self.db.connection.commit()
            return ActiveSweepResult(run_id, report, json_path, counts["complete"])
        except KeyboardInterrupt:
            self.db.connection.commit()
            raise
        except BaseException:
            self.db.connection.execute(
                "UPDATE experiment_runs SET status='failed',updated_at=CURRENT_TIMESTAMP WHERE id=?", (run_id,))
            self.db.connection.commit()
            raise
        finally:
            bar.close()

    def _select_batch(self, space, size, exploration, rng, pool_size,
                      frontier_words, frontier_queries, run_id, batch, pool_status=None):
        planned = {(int(row[0]), int(row[1])) for row in self.db.connection.execute(
            "SELECT word_id,query_id FROM active_sweep_pairs WHERE run_id=? AND status='planned'", (run_id,))}
        explore_count = size if space is None else min(size, round(size * exploration))
        active_count = size - explore_count
        selected: list[SweepCandidate] = []
        if active_count:
            words, word_diagnostics = self._endpoint_pool(
                "word", pool_size, frontier_words, space.model.words, space.model.queries,
                space.min_word_observations)
            queries, query_diagnostics = self._endpoint_pool(
                "query", pool_size, frontier_queries, space.model.queries, space.model.words,
                space.min_query_observations)
            self._last_pool_diagnostics = {
                "eligible_words": word_diagnostics["eligible"],
                "eligible_queries": query_diagnostics["eligible"],
                "raw_words": word_diagnostics["raw_considered"],
                "raw_queries": query_diagnostics["raw_considered"],
                "rejected_words": word_diagnostics["no_bridge"],
                "rejected_queries": query_diagnostics["no_bridge"],
                "established_words": word_diagnostics["established"],
                "established_queries": query_diagnostics["established"],
            }
            if pool_status is not None:
                pool_status(self._last_pool_diagnostics)
            word_support = self._supports("word", words)
            query_support = self._supports("query", queries)
            selected.extend(self._bulk_active_candidates(
                space, words, queries, word_support, query_support, planned, active_count))
        actual_active = len(selected)
        fallback_count = active_count - actual_active
        seen = planned | {(item.word_id, item.query_id) for item in selected}
        for origin, requested in (("fallback-explore", fallback_count),
                                  ("planned-explore", explore_count)):
            added = 0
            while added < requested:
                candidate = self._random_candidate(rng, seen, origin)
                if candidate is None:
                    break
                selected.append(candidate); seen.add((candidate.word_id, candidate.query_id))
                added += 1
        while len(selected) < size:
            candidate = self._random_candidate(rng, seen)
            if candidate is None:
                break
            selected.append(candidate); seen.add((candidate.word_id, candidate.query_id))
        rng.shuffle(selected)
        return selected

    def _bulk_active_candidates(self, space, words, queries, word_support, query_support,
                                excluded, count):
        """Score one bounded endpoint cross-product and greedily choose a diverse batch."""
        word_items = [(word, parameters) for word in words
                      if (parameters := space.word_parameters(word)) is not None]
        query_items = [(query, parameters) for query in queries
                       if (parameters := space.query_parameters(query)) is not None]
        if not word_items or not query_items or count < 1:
            return []

        word_ids = [item[0] for item in word_items]
        query_ids = [item[0] for item in query_items]
        word_bias = np.asarray([item[1][0] for item in word_items])
        query_bias = np.asarray([item[1][0] for item in query_items])
        word_factors = np.stack([item[1][1] for item in word_items])
        query_factors = np.stack([item[1][1] for item in query_items])
        logits = (float(space.model.mu) + word_bias[:, None] + query_bias[None, :]
                  + word_factors @ query_factors.T)
        probabilities = expit(logits)
        word_supports = np.asarray([word_support.get(word, 0) for word in word_ids])
        query_supports = np.asarray([query_support.get(query, 0) for query in query_ids])
        under_support = (1 / np.sqrt(word_supports + 1))[:, None] + (
            1 / np.sqrt(query_supports + 1))[None, :]
        influence = 1 + .05 * (np.linalg.norm(word_factors, axis=1)[:, None]
                               + np.linalg.norm(query_factors, axis=1)[None, :])
        scores = probabilities * (1 - probabilities) * under_support * influence

        word_index = {word: index for index, word in enumerate(word_ids)}
        query_index = {query: index for index, query in enumerate(query_ids)}
        word_marks = ",".join("?" for _ in word_ids)
        query_marks = ",".join("?" for _ in query_ids)
        observed = self.db.connection.execute(
            f"SELECT word_id,query_id FROM observations WHERE word_id IN ({word_marks}) "
            f"AND query_id IN ({query_marks})", (*word_ids, *query_ids)).fetchall()
        for word, query in [*excluded, *((int(row[0]), int(row[1])) for row in observed)]:
            if word in word_index and query in query_index:
                scores[word_index[word], query_index[query]] = -np.inf

        selected = []
        word_use = np.zeros(len(word_ids))
        query_use = np.zeros(len(query_ids))
        for ordinal in range(min(count, scores.size)):
            adjusted = scores / (1 + word_use[:, None] + query_use[None, :])
            axis = "word" if ordinal % 2 == 0 else "query"
            if axis == "word":
                per_endpoint = np.max(adjusted, axis=1)
                word_position = int(np.argmax(per_endpoint))
                query_position = int(np.argmax(adjusted[word_position]))
                best = per_endpoint[word_position]
            else:
                per_endpoint = np.max(adjusted, axis=0)
                query_position = int(np.argmax(per_endpoint))
                word_position = int(np.argmax(adjusted[:, query_position]))
                best = per_endpoint[query_position]
            if not np.isfinite(best):
                break
            word, query = word_ids[word_position], query_ids[query_position]
            selected.append(SweepCandidate(
                word, query, "active", "active", axis,
                float(probabilities[word_position, query_position]),
                float(scores[word_position, query_position]), int(word_supports[word_position]),
                int(query_supports[query_position])))
            scores[word_position, query_position] = -np.inf
            word_use[word_position] += 1
            query_use[query_position] += 1
        return selected

    def _endpoint_pool(self, axis, size, frontier, established, opposite_established, threshold):
        column = "word_id" if axis == "word" else "query_id"
        opposite_column = "query_id" if axis == "word" else "word_id"
        established_set = set(established)
        self.db.connection.execute(
            "CREATE TEMP TABLE IF NOT EXISTS active_sweep_background_ids "
            "(id INTEGER PRIMARY KEY) WITHOUT ROWID")
        self.db.connection.execute("DELETE FROM active_sweep_background_ids")
        self.db.connection.executemany(
            "INSERT INTO active_sweep_background_ids(id) VALUES (?)",
            ((int(endpoint),) for endpoint in opposite_established))
        frontier_ids = sorted(set(frontier))
        frontier_clause = (f"e.id IN ({','.join('?' for _ in frontier_ids)})"
                           if frontier_ids else "0")
        rows = self.db.connection.execute(
            f"""WITH endpoint_support AS (
                    SELECT {column} id,COUNT(*) support
                    FROM observations
                    WHERE judgment IN (0,1)
                    GROUP BY {column}
                    HAVING COUNT(*)<?
                ), bridged AS (
                    SELECT DISTINCT o.{column} id
                    FROM active_sweep_background_ids background
                    JOIN observations o ON o.{opposite_column}=background.id
                    WHERE o.judgment IN (0,1)
                ), eligible AS (
                    SELECT support.id,support.support
                    FROM endpoint_support support
                    JOIN bridged ON bridged.id=support.id
                )
                SELECT e.id,e.support,
                       (SELECT COUNT(*) FROM endpoint_support) raw_count,
                       (SELECT COUNT(*) FROM eligible) eligible_count
                FROM (SELECT 1) seed LEFT JOIN eligible e ON 1=1
                ORDER BY CASE WHEN {frontier_clause} THEN 0 ELSE 1 END,e.support,e.id
                LIMIT ?""", (threshold, *frontier_ids, size)).fetchall()
        sparse = [int(row["id"]) for row in rows
                  if row["id"] is not None and int(row["id"]) not in established_set]
        raw_considered = int(rows[0]["raw_count"]) if rows else 0
        eligible_count = int(rows[0]["eligible_count"]) if rows else 0
        mixed = []
        for index in range(max(len(sparse), len(established))):
            if index < len(sparse): mixed.append(sparse[index])
            if index < len(established): mixed.append(int(established[index]))
        eligible_frontier = [endpoint for endpoint in sorted(frontier)
                             if endpoint in established_set or endpoint in sparse]
        ordered = list(dict.fromkeys([*eligible_frontier, *mixed]))[:size]
        return ordered, {"eligible": eligible_count, "raw_considered": raw_considered,
                         "no_bridge": max(0, raw_considered - eligible_count),
                         "established": len(established_set)}

    def _supports(self, axis, ids):
        if not ids: return {}
        column = "word_id" if axis == "word" else "query_id"
        placeholders = ",".join("?" for _ in ids)
        return {int(row["id"]): int(row["support"]) for row in self.db.connection.execute(
            f"SELECT {column} id,COUNT(*) support FROM observations WHERE judgment IN (0,1) AND {column} IN ({placeholders}) GROUP BY {column}", ids)}

    def _random_candidate(self, rng, excluded, origin="fallback-explore"):
        max_word = int(self.db.connection.execute("SELECT COALESCE(MAX(id),0) FROM words").fetchone()[0])
        max_query = int(self.db.connection.execute("SELECT COALESCE(MAX(id),0) FROM queries").fetchone()[0])
        for _ in range(500):
            word_row = self.db.connection.execute("SELECT id FROM words WHERE id>=? ORDER BY id LIMIT 1",
                                                  (rng.randint(1, max_word),)).fetchone()
            query_row = self.db.connection.execute("SELECT id FROM queries WHERE id>=? ORDER BY id LIMIT 1",
                                                   (rng.randint(1, max_query),)).fetchone()
            if word_row is None or query_row is None: continue
            word, query = int(word_row[0]), int(query_row[0])
            if (word, query) in excluded or self.db.observation(query, word) is not None: continue
            ws = int(self.db.connection.execute("SELECT COUNT(*) FROM observations WHERE word_id=? AND judgment IN (0,1)", (word,)).fetchone()[0])
            qs = int(self.db.connection.execute("SELECT COUNT(*) FROM observations WHERE query_id=? AND judgment IN (0,1)", (query,)).fetchone()[0])
            return SweepCandidate(word, query, "explore", origin, "random", None, None, ws, qs)
        return None

    def _persist_plan(self, run_id, batch, candidates):
        ordinal = int(self.db.connection.execute(
            "SELECT COALESCE(MAX(ordinal),0) FROM active_sweep_pairs WHERE run_id=?", (run_id,)).fetchone()[0])
        with self.db.transaction():
            self.db.connection.executemany(
                """INSERT INTO active_sweep_pairs(run_id,ordinal,batch,word_id,query_id,mode,selection_origin,
                   centered_axis,predicted_probability,acquisition_score,word_support_before,query_support_before)
                   VALUES (?,?,?,?,?,?,?,?,?,?,?,?)""",
                ((run_id, ordinal + index, batch, item.word_id, item.query_id, item.mode,
                  item.selection_origin, item.centered_axis, item.probability, item.score,
                  item.word_support, item.query_support)
                 for index, item in enumerate(candidates, 1)))

    def _pending(self, run_id):
        return list(self.db.connection.execute(
            "SELECT * FROM active_sweep_pairs WHERE run_id=? AND status='planned' ORDER BY ordinal", (run_id,)))

    def _frontier(self, run_id):
        rows = self.db.connection.execute(
            "SELECT word_id,query_id FROM active_sweep_pairs WHERE run_id=? AND judgment=1 ORDER BY ordinal DESC LIMIT 100",
            (run_id,)).fetchall()
        return {int(row["word_id"]) for row in rows}, {int(row["query_id"]) for row in rows}

    def _counts(self, run_id):
        row = self.db.connection.execute(
            """SELECT COUNT(*) complete,SUM(judgment=1) valid,SUM(judgment=0) invalid,SUM(judgment=2) uncertain,
                      SUM(mode='active') active,SUM(mode='explore') explore,
                      SUM(selection_origin='planned-explore') planned_explore,
                      SUM(selection_origin='fallback-explore') fallback_explore,
                      COUNT(DISTINCT word_id) words,COUNT(DISTINCT query_id) queries
               FROM active_sweep_pairs WHERE run_id=? AND status='complete'""", (run_id,)).fetchone()
        return {key: int(row[key] or 0) for key in row.keys()}

    def _report(self, run_id, config, counts, refits, total_refits, invocation_judgments, elapsed):
        rows = list(self.db.connection.execute(
            "SELECT * FROM active_sweep_pairs WHERE run_id=? AND status='complete'", (run_id,)))
        probabilities = [float(row["predicted_probability"]) for row in rows if row["predicted_probability"] is not None]
        by_mode = {}
        for mode in ("active", "explore"):
            group = [row for row in rows if row["mode"] == mode]
            by_mode[mode] = {"judgments": len(group), "valid": sum(row["judgment"] == 1 for row in group),
                             "valid_rate": sum(row["judgment"] == 1 for row in group) / len(group) if group else None}
        touched_words = sorted({int(row["word_id"]) for row in rows})
        touched_queries = sorted({int(row["query_id"]) for row in rows})
        def support_summary(axis, ids):
            values = list(self._supports(axis, ids).values())
            return ({"min": min(values), "median": statistics.median(values),
                     "mean": statistics.mean(values), "max": max(values)} if values else None)
        return {"report_format_version": 1, "run_id": run_id, "configuration": config,
                "total_new_judgments": counts["complete"], "valid": counts["valid"],
                "invalid": counts["invalid"], "uncertain": counts["uncertain"],
                "unique_words_touched": counts["words"], "unique_queries_touched": counts["queries"],
                "active_selections": counts["active"], "exploratory_selections": counts["explore"],
                "planned_active": counts["active"] + counts["fallback_explore"],
                "actual_active": counts["active"],
                "planned_exploration": counts["planned_explore"],
                "fallback_exploration": counts["fallback_explore"],
                "latest_pool_diagnostics": (self._last_pool_diagnostics
                                             or config.get("latest_pool_diagnostics")),
                "model_refits": total_refits, "model_refits_this_invocation": refits,
                "judgments_this_invocation": invocation_judgments, "elapsed_seconds": elapsed,
                "judgments_per_second": invocation_judgments / elapsed if elapsed else None,
                "selection_modes": by_mode,
                "selected_probability": ({"count": len(probabilities), "min": min(probabilities),
                    "mean": statistics.mean(probabilities), "median": statistics.median(probabilities),
                    "max": max(probabilities)} if probabilities else None),
                "word_support": support_summary("word", touched_words),
                "query_support": support_summary("query", touched_queries),
                "new_word_endpoints": len({int(row["word_id"]) for row in rows
                                           if int(row["word_support_before"]) == 0}),
                "new_query_endpoints": len({int(row["query_id"]) for row in rows
                                            if int(row["query_support_before"]) == 0})}

    @staticmethod
    def _render(payload):
        return "ACTIVE SWEEP {run_id}\n{body}\n".format(
            run_id=payload["run_id"], body="\n".join(
                f"{key}: {value}" for key, value in payload.items()
                if key not in {"run_id", "report_format_version"}))
