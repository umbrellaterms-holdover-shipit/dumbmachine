# DumbMachine V6 — a computational research laboratory

V6 is an independent experiment. It replaces CLIPS with a deliberately restricted Java
language and independently operating neural networks. V5 remains on `v5`; its runtime
data is not migrated or removed. Ganglion is a related project, not a dependency.

## Run the laboratories

Open the Maven project in IntelliJ IDEA with JDK 21, then run `javafx:run` or
`dumbmachine.ui.Launcher`. Windows: `.\mvnw.cmd javafx:run`. Linux/macOS:
`./mvnw javafx:run`. Run the tests with `mvnw.cmd test` / `./mvnw test`.

Maven resolves JavaFX, ArcadeDB, DJL's Hugging Face tokenizers, Bouncy Castle's SHAKE
implementation, and the test dependencies. The existing Maven/JavaFX toolchain is
retained. No CLIPS JNI, OpenRouter credentials, LLM requests, rule files, or Ganglion
are needed. For tokenization, place your existing Hugging Face
`data/tokenizer.json` in the project; the app does not fetch a tokenizer model.
The DJL native tokenizer runtime must be available for the platform. Text, numbers,
files and composites work without the tokenizer JSON.

Lab 1 stores its data in **data/v6/** (ArcadeDB in `graph/`, immutable raw material
in `objects/`). It does not open V5's `data/graph`. The existing tokenizer JSON is
read-only. The lab can be used without any existing data.

## Experiment 1 — Identity playground (implemented)

**Question:** What happens when arbitrary material inhabits the same deterministic,
deliberately semantically unstructured identity space?

- Hash free text or Java source as UTF-8, integers as four big-endian two's-complement
  bytes, floats as four big-endian IEEE 754 bits, or import a file as exact bytes.
- Tokenize text into subwords and inspect each token's original position, tokenizer
  vocabulary ID and hash. Special tokens returned by the configured tokenizer are
  retained. Repeated surfaces share an identity, but occurrences remain separate.
- View all known identities in unsigned numerical order. Inspect any 336-bit pattern;
  select exactly two registry entries to see their Hamming distance.
- Combine selected identities or selected/all token occurrences. Composites retain
  duplicates and store their sorted member edges in the graph.
- Enter a zero-based index and watch which active identity it resolves to. Exclude
  or restore selected identities to change the eligible population without deleting
  material or provenance. Registering identical material reactivates it, rather
  than creating a duplicate.
- File import snapshots the exact bytes into local storage and hashes the snapshot
  using a streaming digest. Content is kept locally; it is never executed or uploaded.

### Identity contract

`identify(x) = SHAKE256(bytes(x), 42 bytes)`.

An ID is exactly 42 bytes, with 84 lowercase hex digits as its display/database
encoding and 336 MSB-first binary network inputs. Identities compare as unsigned
big-endian integers (equivalently lexicographic comparison of unsigned bytes).
The registry is a deduplicated collection ordered by identity, not creation time.

For a collection of IDs, sort them numerically, concatenate their raw 42-byte
representations, and hash the concatenation. This is order-independent within
a group, **not** idempotent and **not** associative. Repetitions are meaningful.
An ordered grammar is a separately serialized object and must not be converted
into an unordered collection. SHAKE destroys accidental similarity intentionally;
this is a research hypothesis, not a problem to fix with embeddings.

Lab 1 identifies bytes, not semantic types: identical bytes have the same ID
regardless of whether they arrived as text, token, file, int or float. In
particular, integer and float bit patterns can coincide. The first observed
kind/label is retained as display metadata. An explicit composite can attach its
member edges even if those same bytes were registered earlier as raw material.
This convention is an experiment decision, not a claim that differently typed
values have the same meaning.

A hash is an identifier, not a reversible encoding or a proof that collisions
are impossible. The original material is retained by content ID. Lab 1's registry
is the population of introduced material; the separate active subset is the
current index-selection population. Neither retaining every historical wiring
decision nor creating a vertex for every neural firing is required.

## Research plan

The unit of work is an experiment, not a feature or a predetermined successful
result. Each lab must present a usable instrument, let the owner manipulate the
system, expose its observations and failures, and leave reusable machinery.
A negative experimental result is valid. Do not implement later labs before
their experimental design is agreed.

| Lab | Question | Interactive instrument | Machinery |
| --- | --- | --- | --- |
| 1. Identity playground | Can arbitrary material share a uniform identity interface? | Enter material, inspect tokens and bits, compose IDs and manipulate the indexed population. | SHAKE256, tokenizer, material registry, graph persistence |
| 2. Trainable neuron | Can arbitrary identities condition useful numeric outputs through SPSA? | Stimulate an independent network, supply its loss events, inspect weights, perturbations, output and learning. | Standalone neural math, per-network SPSA, event-driven learning and firing |
| 3. Grammar factory | Can a finite enum vocabulary compose executable functions? | Edit and generate ordered partial grammars, inspect transitions, execute completed functions with supplied slot values. | Enum construction, constraints, validation, execution |
| 4. Probability field | Can networks learn relationships between slots? | Intervene in coupled versus independent networks and inspect changes in live slot values and function behavior. | Live bindings, feedback wiring and coupled learning |
| 5. Self-wiring machine | Can networks discover useful computational connections? | Change the candidate population and observe dynamic wiring, output and loss relationships. | Sorted-ID index selection, dynamic graph and structural exploration |
| 6. Inventor | Can the machine create useful new computation and make it available to itself? | Give it tasks, evaluate results, inspect generated structures and emergent compositions. | Autonomous grammar selection, growth and recursive composition |

### Agreed target model (partially implemented)

- Every network receives 336 binary inputs derived from SHAKE256 identity.
  Scalar networks have one linear double output for quantities; identity networks
  have 336 sigmoid outputs thresholded at 0.5 for identity selection. Both use
  the same dense hidden layers, independent runners and SPSA. Any material,
  network weights, value or function can be stimulus. No privileged external
  entry point.
- Code is a restricted Java subset: int/float slot declarations, arithmetic,
  comparison, conditionals, loops, sleep and returns. No numeric literals or
  variable assignments in the generated language. A declaration binds a live
  network; each read sees the latest output. Networks fire independently of
  the functions that read them. Functions return numbers.
- Grammar structure is an ordered enum vocabulary with explicit slot references;
  filling a structural slot can introduce further structural slots. The exact
  representation and admissibility rules are experiments, not CLIPS.
- Each network has its own loss, delivered as discrete events, potentially
  from another network, function or outside system. SPSA compares positive
  and negative weight perturbations against corresponding loss observations.
  It does not require differentiating the loss source or the hash. Credit
  assignment and noisy/nonstationary loss remain experiments. Learning and
  firing schedules are independent.
- Wiring is also selection. Eligible objects have deterministic unsigned-ID order.
  Identity outputs can select the closest eligible identity by Hamming distance,
  as demonstrated in Lab 4; an exact match has zero distance. The raw output
  remains available for normalized Hamming loss, and the selected identity is
  propagated. Numeric index selection remains an available operation from
  Lab 1. Dynamic resolution, recursive wiring, function invocation and object
  growth remain questions for later labs.
- Retain a graph database for discovered structure and material provenance.
  Live computation belongs in memory; no database transaction per neuron firing.
  Start with primitive Java neural math; compare ND4J or vectorized alternatives
  only when a performance experiment justifies it.

### Output experiments (Labs 2 and 4)

Lab 2 uses a native scalar network with squared-error automatic evaluation, or
manually supplied loss events. Lab 4 uses identity networks with independent
loss events and normalized Hamming distance. The identity output is constructed
directly from bits, never hashed again. Deterministic thresholding is the active
implementation; probabilistic bit sampling remains commented out for comparison.

The owner observed that identity-to-scalar decoding could plateau and that
deterministic identity outputs learned more effectively than stochastic sampling
in Lab 4. These observations motivated separate output types, not separate
learning engines. Scalar loss is no longer divided by the identity encoding's
arbitrary range, so learning rates and histories from that experiment should
not be compared directly with the restored scalar lab.

No general Turing-completeness or useful learning claim is made by this design.
