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
| 5. Self-wiring machine (implemented experiment) | Can networks discover useful computational connections? | Construct a population, wire any compatible port, change targets and observe live selections and learning. | Global identity selection, independent computation, typed ports, consumer-driven SPSA |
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
  variable assignments in the generated language. A declaration denotes a
  live scalar port; each read resolves its current binding and consumes the
  latest published output of the selected source. Functions execute
  independently and return numbers.
- Grammar structure is an ordered enum vocabulary with explicit slot references;
  filling a structural slot can introduce further structural slots. The exact
  representation and admissibility rules are experiments, not CLIPS.
- Each network has its own wireable scalar loss port. In Lab 5 the consumer
  samples its latest loss on each firing when it needs an observation;
  repeated consumption of the same publication is permitted. SPSA compares
  positive and negative weight perturbations against accumulated observations.
  It does not require differentiating the loss source or the hash. Changing a
  stimulus or binding does not invalidate the active SPSA pair. Credit
  assignment and noisy/nonstationary loss remain experimental.
- Wiring is also selection. Lab 5 resolves the closest compatible instance ID
  by Hamming distance over the entire current population, breaking ties by
  unsigned ID. The chosen source's published output is read, not the source ID
  itself. No per-port eligibility list, semantic embedding or input identifying
  the selector's purpose is imposed. Numeric index selection remains available
  in Lab 1. Autonomous creation and object growth remain Lab 6 questions.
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

## Experiment 5 — Self-wiring machine

The JavaFX **Lab 5: Self-Wiring** tab runs a separate computational population.
Labs 1–4 retain their original semantics (including Lab 4's experimental
perturbation restarts on input changes).

### Try it

1. Click **Load subtraction experiment**. It creates ten numeric sources,
   target, interval and learning parameter sources, an ordinary identity
   stimulus, two identity networks, a subtraction grammar and a loss grammar.
   The two grammars initially execute with manual slot bindings to establish real
   published values. Once both have published, they stop and the subtraction slots
   are bound through the selectors. No fabricated initial outputs are used.
2. Click **Start all** when the experiment is ready. Select Subtract in the
   population table to watch its two live slot bindings and output. Select either
   selector to inspect its weights' architecture, SPSA phase, losses, actual
   observations and iteration count.
3. Select Target, type a new number and click **Publish**. The existing target
   instance retains its identity. Plot the Loss source (or any other scalar
   source) to observe actual published results.
4. Select any port, choose DIRECT (a compatible scalar or identity producer),
   SELECTED (any identity producer whose output proposes an instance address),
   or UNBOUND, and apply the binding. All computations continue independently
   while the selected ports are rewired. Add more sources, or remove them,
   to change the global population. Identity constants can hash arbitrary text,
   refer to registered material, or publish exact bits using `hex:<84 digits>`.
   Create an instance/port address constant to make that address available as
   ordinary stimulus.
5. Construct your own ecosystem using Create. Paste a full prefix-token grammar
   or select one registered from Lab 3, then bind its scalar slots and interval.
   All new non-constant instances start stopped and have unbound ports. Create
   manual parameter/stimulus sources as needed. For a network, bind stimulus and
   interval to fire, and loss, magnitude and learning rate to learn. For a
   compositor, bind all its identity slots and interval. Observe or override
   individual bindings without restarting the computation.

### Runtime contract

- Scalar networks and executable grammars publish scalars; identity networks and
  fixed-positive-arity compositors publish identities. A manual source publishes
  either type and its owner may replace its value. Grammars retain their existing
  integer/decimal arithmetic within the scalar boundary; network outputs are doubles.
  A compositor hashes sorted, concatenated input identities, preserving repetition;
  an explicit one-input compositor also hashes its input. A failed attempt
  publishes saturation in the corresponding output domain.
- Definitions identify fixed structure (ordered grammar, network type and layer
  widths, compositor arity, manual-source type). Each instance has a distinct
  stable SHAKE256 identity generated from 42 random bytes. A port's address is
  derived from its instance identity and name. The graph records immutable
  definitions and instance provenance once, not every output or binding.
- The in-memory live population includes all registered instances of the
  compatible type, including stopped or not-yet-published instances and the
  destination itself. A raw identity proposal selects the closest instance
  address; a selected source with no publication is unavailable, not silently
  replaced by a different candidate. Unbound/deleted sources are also unavailable.
  Ties are deterministic and exact matches win. Inspecting wiring in the UI
  does not count as consumption; the port displays its last actual read.
- Every executing instance uses one independently scheduled Java 21 virtual
  thread. A read cannot invoke a source. A stop interrupts a sleeping grammar;
  a rapid restart waits for the old execution to finish. Stopping retains the most
  recent publication. A failed execution publishes a new saturation value, even
  if the previous value was saturated. An unseeded cycle may initially saturate
  when a required data input has not published. Intervals
  read live before execution and again for the subsequent delay, rounding
  positive fractions up to whole milliseconds; missing, invalid or unrepresentable
  intervals wait and retry without firing. Very long sampled delays are
  interruptible by Stop; changing the interval does not cancel a delay already
  in progress.
- A network fires independently of the availability of valid learning inputs.
  It samples a positive finite perturbation magnitude when a new SPSA pair
  begins, and the positive finite learning rate at the weight update. It reads
  its latest loss after publishing, even if already consumed previously. A
  saturated loss is interpreted as the maximum finite double. Missing loss
  (no publication) and unusable settings prevent the corresponding learning
  operation, not the production of an invented loss. Observations per phase
  remain an operator experiment setting (default 10); grammar operation and
  time limits remain operator-controlled safety budgets.
- There is no automatic fitness objective or filtering of candidates. For
  example, the subtraction slots can select the target, rate, loss or even
  Subtract itself. The preset loss grammar multiplies two live error expressions;
  if inputs change between those reads, its result need not be a perfect square.
  Its publications may also be stale relative to the selector's current firing.
  These are intentional observable consequences of asynchronous wiring, not a
  guarantee that either selector can learn a useful binding.
- The lab's active instances, learned weights and wiring live in memory for the
  session. The existing identity graph persists the definition and instance
  materials and their association; it does not yet reconstruct running ecosystems.
  Clearing the laboratory stops its instances without deleting registered
  material, earlier lab data or another version's database.

Lab 6 (inventing and automatically introducing new computational definitions
and instances) is deliberately not implemented.

No general Turing-completeness or useful learning claim is made by this design.

### Lab 5 live node graph and responsiveness

The default **Node graph** view shows actual active instances and their bindings.
Click an instance to inspect and wire its ports below. Drag an instance to move
it; drag the background to pan, scroll to zoom, or use Fit/Reset layout. Positions
are retained across publications and rewires. Solid gray edges are direct
bindings, dashed amber edges link a selector to its consumer, and teal edges
show the most recently consumed source for a selected binding (not a prediction
of the next read). The population table and scalar history are separate views.
The inspector still distinguishes the current resolved source from its last
actual read. Dense views can show only the selected instance's connections.

The laboratory samples telemetry off the JavaFX thread and renders the latest
snapshot, without rebuilding table cells or laying out the graph on each
publication. Model construction, database registration, and weight-changing
commands run on a separate command worker. Other laboratory displays pause
their monitoring while hidden; existing computational runners continue.

Both grammar laboratories expose a **numeric digit budget** (default 4096,
configurable from 1 to 65536) in addition to the operation and time budgets.
A grammar that exceeds the budget for integer magnitude or decimal
precision/scale reports NUMERIC_LIMIT and publishes saturation
in the live runtime. The guard prevents runaway feedback from allocating
unbounded integer or decimal representations in a single operation before
the timeout can be checked. This is a resource limit, not silent clipping,
wraparound, or a change to DECIMAL128 significant-digit precision. Sources
remain globally eligible, including self-references.

### Universal computational saturation

A failed computational attempt publishes an ordinary value with every bit set:
42 bytes of FF for an identity and the raw IEEE-754 double bits
FFFFFFFFFFFFFFFF for a scalar. Any incoming NaN is canonicalized on publication.
Saturation is not missing data, an assigned loss, an extra output type or a
status port. An identity consisting of all ones is still an ordinary candidate
in Hamming selection and an ordinary input to a compositor.

Scalar consumers decode saturation as Double.MAX_VALUE (the decimal
representation 1.7976931348623157E308 for integer/decimal grammar arithmetic).
This positive boundary is reserved: it encodes back to saturation, as do results
outside the signed scalar range. Grammar operations retain their existing integer
and DECIMAL128 behavior and configured resource budgets before the final
publication; arithmetic is not clamped at every operation. Subtracting two
saturated operands can therefore return zero. Arithmetic errors, numerical
limits, operation/time budgets and missing required data inputs all produce the
same encoded failure value; detailed reasons remain available for inspection.
An unavailable/invalid interval has not scheduled a computation, rather than
failed one; a manual stop does not start a new publication. JVM-fatal errors
remain outside the recoverable execution contract.

SPSA consumes the decoded value in exactly the same way as any other loss.
Means use a running weighted calculation; extreme gradients use wider decimal
intermediates so a representable final weight update is not lost to intermediate
double overflow. If the final proposed weights themselves cannot fit, the
update is rejected atomically, the prior weights retained, and the next pair can
be attempted. This is not a loss penalty or a restriction on wiring.
The node graph and output readouts explicitly label saturation, and the Lab 5
history plots the decoded numeric value. Earlier labs' JavaFX NumberAxis charts
omit values of magnitude 1e100 or greater to avoid unsafe auto-ranging; these
losses remain visible in the readouts and are fully consumed by the trainer.
