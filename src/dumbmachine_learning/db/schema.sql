PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS schema_migrations (
    version INTEGER PRIMARY KEY,
    applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS words (
    id INTEGER PRIMARY KEY,
    text TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS sentences (
    id INTEGER PRIMARY KEY,
    source_id TEXT,
    text TEXT NOT NULL,
    UNIQUE(source_id, text)
);

CREATE TABLE IF NOT EXISTS sentence_tokens (
    sentence_id INTEGER NOT NULL REFERENCES sentences(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    word_id INTEGER REFERENCES words(id),
    literal TEXT NOT NULL,
    is_word INTEGER NOT NULL CHECK(is_word IN (0, 1)),
    PRIMARY KEY (sentence_id, position),
    CHECK((is_word = 1 AND word_id IS NOT NULL) OR (is_word = 0 AND word_id IS NULL))
);

CREATE TABLE IF NOT EXISTS queries (
    id INTEGER PRIMARY KEY,
    sentence_id INTEGER NOT NULL REFERENCES sentences(id) ON DELETE CASCADE,
    slot_position INTEGER NOT NULL,
    UNIQUE(sentence_id, slot_position),
    FOREIGN KEY(sentence_id, slot_position)
        REFERENCES sentence_tokens(sentence_id, position)
);

CREATE TABLE IF NOT EXISTS observations (
    query_id INTEGER NOT NULL REFERENCES queries(id),
    word_id INTEGER NOT NULL REFERENCES words(id),
    judgment INTEGER NOT NULL CHECK(judgment IN (0, 1, 2)),
    oracle TEXT NOT NULL,
    oracle_version TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (query_id, word_id)
);

CREATE TABLE IF NOT EXISTS candidate_populations (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description TEXT
);

CREATE TABLE IF NOT EXISTS candidate_population_words (
    population_id INTEGER NOT NULL REFERENCES candidate_populations(id) ON DELETE CASCADE,
    word_id INTEGER NOT NULL REFERENCES words(id),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0, 1)),
    added_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    removed_at TEXT,
    PRIMARY KEY (population_id, word_id)
);

CREATE TABLE IF NOT EXISTS learning_sessions (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    population_id INTEGER NOT NULL REFERENCES candidate_populations(id),
    policy TEXT NOT NULL,
    estimator TEXT NOT NULL,
    oracle TEXT NOT NULL,
    seed INTEGER NOT NULL,
    config_json TEXT NOT NULL DEFAULT '{}',
    status TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active', 'complete', 'paused')),
    step_count INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS experiments (
    id INTEGER PRIMARY KEY,
    session_id INTEGER REFERENCES learning_sessions(id),
    step INTEGER,
    query_id INTEGER NOT NULL REFERENCES queries(id),
    word_id INTEGER NOT NULL REFERENCES words(id),
    population_id INTEGER REFERENCES candidate_populations(id),
    reason TEXT NOT NULL,
    policy TEXT,
    utility REAL,
    input_sentence TEXT NOT NULL,
    judgment INTEGER NOT NULL CHECK(judgment IN (0, 1, 2)),
    cached INTEGER NOT NULL CHECK(cached IN (0, 1)),
    metadata_json TEXT NOT NULL DEFAULT '{}',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(session_id, step)
);

CREATE TABLE IF NOT EXISTS holdouts (
    id INTEGER PRIMARY KEY,
    query_id INTEGER NOT NULL REFERENCES queries(id),
    word_id INTEGER NOT NULL REFERENCES words(id),
    judgment INTEGER NOT NULL CHECK(judgment IN (0, 1, 2)),
    oracle TEXT NOT NULL,
    oracle_version TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(query_id, word_id)
);

CREATE TABLE IF NOT EXISTS learning_games (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    mode TEXT NOT NULL CHECK(mode IN ('discovery', 'word-identification')),
    status TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active', 'complete', 'paused')),
    seed INTEGER NOT NULL DEFAULT 0,
    source_population_id INTEGER NOT NULL REFERENCES candidate_populations(id),
    seed_query_id INTEGER REFERENCES queries(id),
    target_word_id INTEGER REFERENCES words(id),
    policy TEXT NOT NULL,
    config_json TEXT NOT NULL DEFAULT '{}',
    step_count INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_candidates (
    game_id INTEGER NOT NULL REFERENCES learning_games(id) ON DELETE CASCADE,
    word_id INTEGER NOT NULL REFERENCES words(id),
    active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0, 1)),
    PRIMARY KEY(game_id, word_id)
);

CREATE TABLE IF NOT EXISTS game_steps (
    id INTEGER PRIMARY KEY,
    game_id INTEGER NOT NULL REFERENCES learning_games(id) ON DELETE CASCADE,
    step INTEGER NOT NULL,
    query_id INTEGER NOT NULL REFERENCES queries(id),
    word_id INTEGER NOT NULL REFERENCES words(id),
    rendered_sentence TEXT NOT NULL,
    judgment INTEGER NOT NULL CHECK(judgment IN (0, 1, 2)),
    cached INTEGER NOT NULL CHECK(cached IN (0, 1)),
    candidates_before INTEGER NOT NULL,
    candidates_after INTEGER NOT NULL,
    expected_utility REAL NOT NULL,
    exploration_value REAL NOT NULL DEFAULT 0,
    selection_reason TEXT NOT NULL,
    retrieval_count INTEGER NOT NULL,
    queries_scored INTEGER NOT NULL,
    selection_ms REAL NOT NULL,
    oracle_ms REAL NOT NULL,
    sqlite_ms REAL NOT NULL DEFAULT 0,
    profile_json TEXT NOT NULL DEFAULT '{}',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(game_id, step)
);

CREATE TABLE IF NOT EXISTS game_constraints (
    game_id INTEGER NOT NULL REFERENCES learning_games(id) ON DELETE CASCADE,
    step INTEGER NOT NULL,
    query_id INTEGER NOT NULL REFERENCES queries(id),
    word_id INTEGER NOT NULL REFERENCES words(id),
    judgment INTEGER NOT NULL CHECK(judgment IN (0, 1, 2)),
    PRIMARY KEY(game_id, step)
);

CREATE TABLE IF NOT EXISTS game_candidate_snapshots (
    game_id INTEGER NOT NULL REFERENCES learning_games(id) ON DELETE CASCADE,
    step INTEGER NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    active INTEGER NOT NULL CHECK(active IN (0, 1)),
    PRIMARY KEY(game_id, step, word_id)
);

CREATE TABLE IF NOT EXISTS game_candidate_deltas (
    game_id INTEGER NOT NULL REFERENCES learning_games(id) ON DELETE CASCADE,
    step INTEGER NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    new_active INTEGER NOT NULL CHECK(new_active IN (0, 1)),
    basis TEXT NOT NULL CHECK(basis IN ('direct_observation','known_query_contradiction','inferred_membership')),
    query_id INTEGER REFERENCES queries(id),
    PRIMARY KEY(game_id, step, word_id)
);

CREATE TABLE IF NOT EXISTS experiment_runs (
    id INTEGER PRIMARY KEY,
    kind TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active','complete','failed')),
    seed INTEGER NOT NULL,
    query_count INTEGER NOT NULL,
    steps_per_query INTEGER NOT NULL,
    oracle TEXT NOT NULL,
    oracle_version TEXT,
    config_json TEXT NOT NULL DEFAULT '{}',
    report_path TEXT,
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TEXT
);

CREATE TABLE IF NOT EXISTS experiment_run_queries (
    run_id INTEGER NOT NULL REFERENCES experiment_runs(id) ON DELETE CASCADE,
    ordinal INTEGER NOT NULL,
    query_id INTEGER NOT NULL REFERENCES queries(id),
    game_id INTEGER REFERENCES learning_games(id),
    planned_steps INTEGER NOT NULL,
    completed_steps INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','active','complete','failed')),
    role TEXT NOT NULL DEFAULT 'exploratory' CHECK(role IN ('anchor','exploratory')),
    binary_degree INTEGER NOT NULL DEFAULT 0,
    valid_count INTEGER NOT NULL DEFAULT 0,
    invalid_count INTEGER NOT NULL DEFAULT 0,
    entropy REAL NOT NULL DEFAULT 0,
    anchor_score REAL,
    PRIMARY KEY(run_id, ordinal),
    UNIQUE(run_id, query_id)
);

CREATE TABLE IF NOT EXISTS experiment_run_words (
    run_id INTEGER NOT NULL REFERENCES experiment_runs(id) ON DELETE CASCADE,
    ordinal INTEGER NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    known_utility REAL NOT NULL,
    exploration_value REAL NOT NULL,
    reason TEXT NOT NULL,
    planned_queries INTEGER NOT NULL,
    completed_queries INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','active','complete','failed')),
    role TEXT NOT NULL DEFAULT 'exploratory' CHECK(role IN ('anchor','exploratory')),
    binary_degree INTEGER NOT NULL DEFAULT 0,
    valid_count INTEGER NOT NULL DEFAULT 0,
    invalid_count INTEGER NOT NULL DEFAULT 0,
    entropy REAL NOT NULL DEFAULT 0,
    anchor_score REAL,
    PRIMARY KEY(run_id, ordinal),
    UNIQUE(run_id, word_id)
);

CREATE TABLE IF NOT EXISTS experiment_probe_pairs (
    run_id INTEGER NOT NULL REFERENCES experiment_runs(id) ON DELETE CASCADE,
    word_ordinal INTEGER NOT NULL,
    query_ordinal INTEGER NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    query_id INTEGER NOT NULL REFERENCES queries(id),
    status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','complete','failed')),
    experiment_id INTEGER REFERENCES experiments(id),
    completion_ordinal INTEGER,
    completed_at TEXT,
    attempts INTEGER NOT NULL DEFAULT 0,
    retry_attempts INTEGER NOT NULL DEFAULT 0,
    error TEXT,
    quadrant TEXT NOT NULL DEFAULT 'EE' CHECK(quadrant IN ('AA','AE','EA','EE')),
    known_before INTEGER NOT NULL DEFAULT 0 CHECK(known_before IN (0,1)),
    PRIMARY KEY(run_id, word_id, query_id)
);

CREATE TABLE IF NOT EXISTS latent_evaluation_edges (
    evaluation_run_id INTEGER NOT NULL REFERENCES experiment_runs(id) ON DELETE CASCADE,
    source_group TEXT NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    query_id INTEGER NOT NULL REFERENCES queries(id),
    judgment INTEGER NOT NULL CHECK(judgment IN (0,1)),
    PRIMARY KEY(evaluation_run_id, source_group, word_id, query_id)
);

CREATE TABLE IF NOT EXISTS grammars (
    id INTEGER PRIMARY KEY,
    sentence_id INTEGER NOT NULL REFERENCES sentences(id) ON DELETE CASCADE,
    source_text TEXT NOT NULL,
    induction_version TEXT NOT NULL,
    metadata_json TEXT NOT NULL DEFAULT '{}',
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(sentence_id, induction_version)
);

CREATE TABLE IF NOT EXISTS grammar_elements (
    grammar_id INTEGER NOT NULL REFERENCES grammars(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    kind TEXT NOT NULL CHECK(kind IN ('literal','slot')),
    literal TEXT,
    query_id INTEGER REFERENCES queries(id),
    original_word_id INTEGER REFERENCES words(id),
    evidence_json TEXT NOT NULL DEFAULT '{}',
    PRIMARY KEY(grammar_id, position)
);

CREATE TABLE IF NOT EXISTS active_sweep_pairs (
    run_id INTEGER NOT NULL REFERENCES experiment_runs(id) ON DELETE CASCADE,
    ordinal INTEGER NOT NULL,
    batch INTEGER NOT NULL,
    word_id INTEGER NOT NULL REFERENCES words(id),
    query_id INTEGER NOT NULL REFERENCES queries(id),
    mode TEXT NOT NULL CHECK(mode IN ('active','explore')),
    selection_origin TEXT NOT NULL DEFAULT 'legacy',
    centered_axis TEXT NOT NULL CHECK(centered_axis IN ('word','query','random')),
    predicted_probability REAL,
    acquisition_score REAL,
    word_support_before INTEGER NOT NULL,
    query_support_before INTEGER NOT NULL,
    status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','complete','failed')),
    judgment INTEGER CHECK(judgment IN (0,1,2)),
    attempts INTEGER NOT NULL DEFAULT 0,
    retry_attempts INTEGER NOT NULL DEFAULT 0,
    oracle_seconds REAL NOT NULL DEFAULT 0,
    error TEXT,
    completed_at TEXT,
    PRIMARY KEY(run_id, ordinal),
    UNIQUE(run_id, word_id, query_id)
);

CREATE INDEX IF NOT EXISTS idx_tokens_word ON sentence_tokens(word_id);
CREATE INDEX IF NOT EXISTS idx_queries_sentence ON queries(sentence_id);
CREATE INDEX IF NOT EXISTS idx_observations_word_judgment ON observations(word_id, judgment);
CREATE INDEX IF NOT EXISTS idx_observations_query_judgment ON observations(query_id, judgment);
CREATE INDEX IF NOT EXISTS idx_population_active ON candidate_population_words(population_id, active, word_id);
CREATE INDEX IF NOT EXISTS idx_experiments_session ON experiments(session_id, step);
CREATE INDEX IF NOT EXISTS idx_holdouts_query ON holdouts(query_id);
CREATE INDEX IF NOT EXISTS idx_games_status ON learning_games(status, updated_at);
CREATE INDEX IF NOT EXISTS idx_game_candidates_active ON game_candidates(game_id, active, word_id);
CREATE INDEX IF NOT EXISTS idx_game_steps_query ON game_steps(query_id, game_id, step);
CREATE INDEX IF NOT EXISTS idx_game_deltas ON game_candidate_deltas(game_id, step, word_id);
CREATE INDEX IF NOT EXISTS idx_experiment_run_queries ON experiment_run_queries(run_id, status, ordinal);
CREATE INDEX IF NOT EXISTS idx_experiment_run_words ON experiment_run_words(run_id, status, ordinal);
CREATE INDEX IF NOT EXISTS idx_experiment_probe_pairs ON experiment_probe_pairs(run_id, status, word_ordinal, query_ordinal);
CREATE INDEX IF NOT EXISTS idx_observations_judgment_word_query ON observations(judgment, word_id, query_id);
CREATE INDEX IF NOT EXISTS idx_latent_edges_run ON latent_evaluation_edges(evaluation_run_id, source_group);
CREATE INDEX IF NOT EXISTS idx_grammars_sentence ON grammars(sentence_id);
CREATE INDEX IF NOT EXISTS idx_grammar_elements_kind ON grammar_elements(grammar_id, kind, position);
CREATE INDEX IF NOT EXISTS idx_active_sweep_status ON active_sweep_pairs(run_id, status, ordinal);

