# Project record

## Objective

Modernize Java 8/11/17 code to Java 21+ safely: records, sealed types, pattern matching, switch expressions, and virtual threads. Flags semantic risks before changing code.

## Scope

- Static analysis of Java source code for modernization candidates (SK034-R01 through SK034-R08).
- Semantic risk assessment (safety classification: safe, review, unsafe).
- Configurable CLI and programmatic access.
- JSON and Markdown reporting.

## Out of scope

- Automated code rewriting (modifying source files).
- Framework migration (e.g., Spring or Jakarta EE migrations).
- Language migration (e.g., Java to Kotlin).
- Network-bound code analysis (scanner is purely local and file-based).

## Factory run sk034 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | google/gemini-4-argon | yes | 9019 | 26134 | 0 | 0 | 0.5588 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 193531 | 838 | 0 | 499011 | 0.1857 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 175261 | 1044 | 0 | 560069 | 0.1774 |
| 2026-12-03 | generation | google/gemini-4-argon | yes | 9019 | 33966 | 0 | 0 | 0.7154 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 152558 | 1490 | 0 | 624837 | 0.1669 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 196741 | 897 | 0 | 617316 | 0.1972 |
| 2026-12-03 | generation | google/gemini-4-argon | yes | 9019 | 32608 | 0 | 0 | 0.6882 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 271279 | 1124 | 0 | 337187 | 0.2330 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 95614 | 1255 | 0 | 402672 | 0.1066 |
| 2026-12-03 | audit | google/gemini-3.8-flash | no | 281568 | 776 | 0 | 308191 | 0.2372 |
| 2026-12-03 | fix-3 | google/gemini-3.8-flash | no | 36828 | 325 | 0 | 60807 | 0.0334 |
| 2026-12-03 | fix-4 | google/gemini-3.8-flash | no | 74278 | 497 | 0 | 222145 | 0.0742 |
| 2026-12-03 | docs | google/gemini-3.1-flash-lite | no | 24950 | 1242 | 0 | 0 | 0.0081 |

Total: $3.3821. Prices: vertex line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
