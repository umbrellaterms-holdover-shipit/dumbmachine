# DumbMachine V6 — owner-led experiments

- Implement only the currently assigned experiment. README.md is the research plan,
  not authorization to build all six laboratories.
- Every experiment must give the owner something usable to manipulate and observe.
  Report outcomes honestly, including negative results and limitations.
- Prefer straightforward, readable Java. Do not add layers, frameworks or scaffolding
  without a concrete experimental need.
- Preserve the deliberate opacity of SHAKE256 identities; do not introduce semantic
  embeddings or approximate identity matching. Preserve subword tokenization.
- V6 is standalone. Do not bring CLIPS, LLM authoring or Ganglion back as dependencies.
- Keep the Maven wrapper and IntelliJ-friendly JavaFX launcher working. No paid inference.
- Do not erase, migrate or open earlier versions' runtime databases. V6 uses data/v6.
  Do not modify other branches.
- Distinguish source inspection, successful compilation, automated tests, and actual
  GUI/runtime verification. Do not claim a check that was not run.
