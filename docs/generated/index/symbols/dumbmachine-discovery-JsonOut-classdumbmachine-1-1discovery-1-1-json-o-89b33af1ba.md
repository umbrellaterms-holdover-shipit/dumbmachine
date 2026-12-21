<!-- Ratchet generated index; do not edit. -->
# dumbmachine::discovery::JsonOut

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/discovery/JsonOut.java](../../../../src/main/java/dumbmachine/discovery/JsonOut.java) (snapshot line 10)

Minimal dependency-free JSON writer for the DiscoveryMain line protocol. The runtime has no general JSON writer ( oracle.Json provides reading and string quoting 
...\[excerpt omitted\]...
ers/booleans/null — exactly what the response envelopes need. Never passed NaN/infinity (finite scores only; non-finite become null).

Doxygen XML: [classdumbmachine\_1\_1discovery\_1\_1\_json\_out.xml](../../doxygen/xml/classdumbmachine_1_1discovery_1_1_json_out.xml)

## Related documentation

(none found)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.discovery.JsonOut.JsonOut() — snapshot line 11
- static String dumbmachine.discovery.JsonOut.write(Object value) — snapshot line 12
  - References: [dumbmachine.discovery.JsonOut.emit](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.err](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.ok](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static void dumbmachine.discovery.JsonOut.emit(StringBuilder sb, Object v) — snapshot line 17
  - References: [dumbmachine.discovery.JsonOut.emit](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md), [dumbmachine.discovery.JsonOut.emit0](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.discovery.JsonOut.emit](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md), [dumbmachine.discovery.JsonOut.emit0](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md), [dumbmachine.discovery.JsonOut.write](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
- static CharSequence dumbmachine.discovery.JsonOut.emit0(Object v) — snapshot line 51
  - References: [dumbmachine.discovery.JsonOut.emit](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
  - Referenced by: [dumbmachine.discovery.JsonOut.emit](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
