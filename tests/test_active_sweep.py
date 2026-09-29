import json
from types import SimpleNamespace

import numpy as np

from dumbmachine_learning.active_sweep import ActiveSweep
from dumbmachine_learning.corpus import CorpusIngester
from dumbmachine_learning.models import Judgment
from dumbmachine_learning.oracle.base import FakeOracle
def test_active_sweep_batches_deduplicates_refits_and_persists(db, tmp_path, monkeypatch):
    CorpusIngester(db).ingest_documents(
        [(str(i), f"Sweep{i} moves object{i}.") for i in range(8)])
    words = [db.add_word(f"sweep-word-{i}") for i in range(8)]
    queries = [int(row[0]) for row in db.connection.execute(
        "SELECT id FROM queries ORDER BY id LIMIT 8")]
    # Seed a sparse diagonal, leaving many candidate pairs unknown.
    for index in range(8):
        db.store_observation(queries[index], words[index],
                             Judgment.VALID if index % 2 else Judgment.INVALID, "seed")

    fits = []
    class FakeSpace:
        def __init__(self, *args, **kwargs):
            fits.append(kwargs)
            self.min_word_observations = 50
            self.min_query_observations = 5
            self.model = SimpleNamespace(
                words=words, queries=queries, mu=0.0,
                wi={word: i for i, word in enumerate(words)},
                qi={query: i for i, query in enumerate(queries)},
                word_factors=np.zeros((len(words), 1)),
                query_factors=np.zeros((len(queries), 1)))
        def estimate(self, word, query):
            raise AssertionError("batch acquisition must not use scalar estimates")
        def word_parameters(self, word):
            return 0.0, np.zeros(1), 1
        def query_parameters(self, query):
            return 0.0, np.zeros(1), 1

    monkeypatch.setattr("dumbmachine_learning.active_sweep.LatentMembershipModel", FakeSpace)
    oracle = FakeOracle(lambda sentence: Judgment.VALID if "word" in sentence else Judgment.INVALID)
    sweep = ActiveSweep(db, oracle)
    output = tmp_path / "active-sweep.txt"
    run_id = sweep.create(4, workers=2, seed=11, exploration=.5,
                          refit_every=2, rank=1, output=output, pool_size=8)
    before = db.connection.execute("SELECT COUNT(*) FROM observations").fetchone()[0]
    result = sweep.run(run_id, progress=False)
    after = db.connection.execute("SELECT COUNT(*) FROM observations").fetchone()[0]
    assert result.new_judgments == 4 and after == before + 4
    rows = db.connection.execute(
        "SELECT * FROM active_sweep_pairs WHERE run_id=? ORDER BY ordinal", (run_id,)).fetchall()
    assert len(rows) == 4 and all(row["status"] == "complete" for row in rows)
    assert len({(row["word_id"], row["query_id"]) for row in rows}) == 4
    assert {row["mode"] for row in rows} == {"active", "explore"}
    assert {row["selection_origin"] for row in rows} == {"active", "planned-explore"}
    assert len(fits) >= 2
    payload = json.loads(result.json_path.read_text())
    assert payload["total_new_judgments"] == 4
    assert payload["model_refits_this_invocation"] >= 2
    assert payload["planned_active"] == 2
    assert payload["actual_active"] == 2
    assert payload["planned_exploration"] == 2
    assert payload["fallback_exploration"] == 0
    assert payload["latest_pool_diagnostics"] is not None
    # A completed run resumes without issuing duplicate oracle calls.
    call_count = len(oracle.calls)
    resumed = sweep.run(run_id, progress=False)
    assert resumed.new_judgments == 4 and len(oracle.calls) == call_count


def test_endpoint_pool_excludes_disconnected_sparse_endpoints(db):
    CorpusIngester(db).ingest_documents(
        [(str(i), f"Bridge{i} moves object{i}.") for i in range(4)])
    query_ids = [int(row[0]) for row in db.connection.execute(
        "SELECT id FROM queries ORDER BY id LIMIT 4")]
    established_word = db.add_word("established")
    adaptable_word = db.add_word("adaptable")
    disconnected_word = db.add_word("disconnected")
    db.store_observation(query_ids[0], established_word, Judgment.VALID, "seed")
    db.store_observation(query_ids[0], adaptable_word, Judgment.INVALID, "seed")
    db.store_observation(query_ids[3], disconnected_word, Judgment.INVALID, "seed")
    sweep = ActiveSweep(db, FakeOracle(lambda _: Judgment.VALID))
    statements = []
    db.connection.set_trace_callback(statements.append)
    try:
        pool, diagnostics = sweep._endpoint_pool(
            "word", 8, {disconnected_word, adaptable_word}, [established_word],
            query_ids[:2], 50)
    finally:
        db.connection.set_trace_callback(None)

    assert adaptable_word in pool
    assert established_word in pool
    assert disconnected_word not in pool
    assert diagnostics["eligible"] >= 1
    assert diagnostics["no_bridge"] >= 1
    assert diagnostics["established"] == 1
    assert sum("WITH endpoint_support" in statement for statement in statements) == 1
    assert not any(" OFFSET " in statement.upper() for statement in statements)
