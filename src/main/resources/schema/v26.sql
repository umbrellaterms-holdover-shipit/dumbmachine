-- Gate H §7.1.4: user-authorized feedback/correction/example capture. Feedback is an OPTIONAL,
-- explicit user judgment on a specific assistant contribution (never an automatic annotation), kept
-- separate from observed user text and machine output. It is durable external evidence that online
-- learning can consume as criterion-specific evidence on subsequent bounded cycles. Additive only.
CREATE TABLE IF NOT EXISTS chat_feedback (
 id INTEGER PRIMARY KEY,
 chat_message_id INTEGER NOT NULL REFERENCES chat_messages(id) ON DELETE CASCADE,
 learner_id INTEGER REFERENCES learners(id),
 vote TEXT NOT NULL CHECK(vote IN ('GOOD','BAD','CORRECTION')),
 note TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(chat_message_id)
);
CREATE INDEX chat_feedback_msg ON chat_feedback(chat_message_id);
CREATE INDEX chat_feedback_learner ON chat_feedback(learner_id);