# Development and acceptance gates

The coordinator owns review and documentation. Sequential work in glassfish avoids overlapping changes to MainActivity. Each implementation starts after Codex approval of its prerequisite. One Gradle build at a time, one synthetic emulator. No cloud service, production keys, package change or schema rewrite.

| Gate | Depends on | Owner | Deliverable and evidence |
|---|---|---|---|
| M0 baseline | — | Codex | Reproduce startup crash, pantry, settings and journal issues, inspect screenshots and identify real Gradle tests. |
| M1 persistence and test reporting | M0 | Antigravity Neon High | SM01, SM02, SM06, SM09. Valid existing profile, session, journal and order data survive. Bad preferences cannot crash launch. Connected results count real checks. |
| M2 meal and purchase consistency | M1 | Antigravity Neon High | SM03, SM04, SM07. Strict ranking, atomic pack additions, independent selections. Test generate, restore, swap, empty states, portions, stock, units, capacity, prices and saved cart. |
| M3 interaction and platform | M2 | Antigravity Helium High | SM05, SM08, SM10, SM11. Draft survives rotation, safe media paths and legible Vietnamese controls. Compare real screenshots and recheck offline logging. |
| M4 independent release check | M3 | Fresh Codex review and coordinator | Review actual diff, upgrade from baseline debug with synthetic data, offline scenarios, test results, lint, signed debug artifact integrity and remaining risks. Record release decision, README and changelog. |

Each worker must inspect callers and tests first, reproduce, fix and report revision, files, commands, results and remaining gaps. One decision per review. Up to three focused revision attempts. No dependent work starts on a failed review. If unavailable, verify dispatch stopped, record evidence and transfer only unfinished work to Codex. Public distribution and new product features SM12–13 remain outside the local debug gate.
