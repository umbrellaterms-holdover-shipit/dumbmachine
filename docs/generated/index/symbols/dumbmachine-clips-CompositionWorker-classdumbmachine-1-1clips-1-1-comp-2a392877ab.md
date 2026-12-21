<!-- Ratchet generated index; do not edit. -->
# dumbmachine::clips::CompositionWorker

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/clips/CompositionWorker.java](../../../../src/main/java/dumbmachine/clips/CompositionWorker.java) (snapshot line 22)

Runs only fixed templates and validated rules lowered from CompositionRule (COMPOSE and CLASSIFY kinds; protocol v2, plan Section 3.2). Rules arrive in canonical 
...\[excerpt omitted\]...
 Response rows: D \<handle\> \<color\> \<production\> \<basis\> \<confidence\> derived facts, C ... composition candidates and DONE \<firings\> .

Doxygen XML: [classdumbmachine\_1\_1clips\_1\_1\_composition\_worker.xml](../../doxygen/xml/classdumbmachine_1_1clips_1_1_composition_worker.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [productions](../database/productions-1754e706ee.md) — source line 9
- [colors](../database/colors-5f40adcebb.md) — source line 17
- [derivations](../database/derivations-4008117351.md) — source line 130

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 22
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 19

## Members

- static void dumbmachine.clips.CompositionWorker.main(String\[\] args) — snapshot line 23
  - References: [dumbmachine.clips.CompositionRule](dumbmachine-clips-namespacedumbmachine-1-1clips-7dd31c5ca9.md), [dumbmachine.clips.CompositionWorker.confidence](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionWorker.unescape](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static void dumbmachine.clips.CompositionWorker.emitDerived(Environment clips, Map\< String, Long \> rules, Map\< Long, Double \> confidence, Map\< Long, Set\< Long \> \> refsByRule) — snapshot line 133
  - Reads derived color facts and emits D rows with conflict/alternative semantics (plan Section 3.2, correction 9): same color from multiple productions is RULE\_ALTE
...\[excerpt omitted\]...
pendency chain (verb -\> action) is an extension, not a contradiction. EVIDENCE\_CONFLICT is host-side (observed evidence), never here.
  - References: [dumbmachine.clips.CompositionWorker.confidence](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionWorker.hasConflict](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionRunner.Basis.RULE](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionRunner.Basis.RULE\_ALTERNATIVE](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionRunner.Basis.RULE\_CONFLICT](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionWorker.slot](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static boolean dumbmachine.clips.CompositionWorker.hasConflict(LinkedHashMap\< Long, LinkedHashSet\< String \> \> byColor, Map\< String, Long \> rules, Map\< Long, Set\< Long \> \> refsByRule) — snapshot line 169
  - True when some pair of derived colors for the handle has no has-color dependency link in either direction: the deriving rules state incompatible color facts for the fragment.
  - References: [dumbmachine.clips.CompositionWorker.linked](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
  - Referenced by: [dumbmachine.clips.CompositionWorker.emitDerived](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static boolean dumbmachine.clips.CompositionWorker.linked(long a, long b, LinkedHashMap\< Long, LinkedHashSet\< String \> \> byColor, Map\< String, Long \> rules, Map\< Long, Set\< Long \> \> refsByRule) — snapshot line 180
  - Referenced by: [dumbmachine.clips.CompositionWorker.hasConflict](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static double dumbmachine.clips.CompositionWorker.confidence(String production, Map\< String, Long \> rules, Map\< Long, Double \> confidence) — snapshot line 192
  - References: [dumbmachine.clips.CompositionWorker.confidence](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
  - Referenced by: [dumbmachine.clips.CompositionWorker.confidence](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionWorker.emitDerived](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionWorker.main](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static String dumbmachine.clips.CompositionWorker.slot(Environment clips, String fact, String slotName) — snapshot line 198
  - Referenced by: [dumbmachine.clips.CompositionWorker.emitDerived](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md), [dumbmachine.clips.CompositionWorker.slots](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static List\< Long \> dumbmachine.clips.CompositionWorker.slots(Environment clips, String fact, String slotName) — snapshot line 201
  - References: [dumbmachine.clips.CompositionWorker.slot](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
- static String dumbmachine.clips.CompositionWorker.quote(String s) — snapshot line 209
- static String dumbmachine.clips.CompositionWorker.escape(String s) — snapshot line 218
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- static String dumbmachine.clips.CompositionWorker.unescape(String s) — snapshot line 232
  - Referenced by: [dumbmachine.clips.CompositionWorker.main](dumbmachine-clips-CompositionWorker-classdumbmachine-1-1clips-1-1-comp-2a392877ab.md)
