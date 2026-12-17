# Contract fixtures — production/1.0

Canonical JSON boundaries for the AnaCat–DumbMachine contract. Keys are sorted
recursively for canonical bytes (see `dumbmachine.api.Canonical`); content
hashes are SHA-256 hex over those canonical bytes (`dumbmachine.api.Contract.hash`).

- `ref.json` — exact immutable reference shape.
- `generation-request.json` — legacy token-surface execute request (typed engine follows).
- `generation-result.json` — execute result shape with status vocabulary.
- `external-evidence-event.json` — event-based external observation (submitObservation).

No numeric database row id is exposed as a global identity; identifiers are
string refs, schema ids and content hashes.
