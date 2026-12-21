<!-- Ratchet generated index; do not edit. -->
# dumbmachine::discovery::Discovery

## Symbols

- [dumbmachine::discovery::Discovery::Kind](../symbols/dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md) (enum, 3 members) — [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java)
  - Decision kinds recorded in the ledger.
  - Members: SLOT\_CHOICE, COLOR\_CHOICE, GENERATION\_BRANCH
- [dumbmachine::discovery::Discovery::ScoreProvider](../symbols/dumbmachine-discovery-Discovery-ScoreProvider-interfacedumbmachine-1-1-cade22c719.md) (interface, 1 members) — [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java)
  - External scorer boundary: actual Ganglion scores for candidates. Return NaN to decline.
  - Members: score

## Related documentation

(none found)

## SQL object mentions

- [derivation\_children](../database/derivation-children-955f43fdd8.md)
- [derivations](../database/derivations-4008117351.md)
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
