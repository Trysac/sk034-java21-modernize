---
name: java21-modernize
description: "Modernize Java 8/11/17 code to Java 21+ safely: records, sealed types, pattern matching, switch expressions, virtual threads. Flags semantic risks before changing code. Use when upgrading a Java codebase to Java 21 or reviewing modernization changes."
metadata:
  version: "1.0.0"
---

# java21-modernize (Lite Skill)

Use this skill when modernizing Java 8, 11, or 17 codebases to Java 21+ so that boilerplate syntax is upgraded safely while semantic traps (JPA entities, carrier thread pinning, inheritance constraints) are flagged before any code is modified.

## When to Activate

- User asks to modernize a Java class or module to Java 17 or Java 21.
- Codebase contains immutable DTO classes with manual getters, `equals`, and `hashCode`.
- Codebase has chains of `instanceof` checks followed by explicit casts.
- Codebase uses traditional `switch` statements with `break;` or fixed thread pools with blocking I/O.

## When NOT to use

- Upgrading Spring Boot 2 to 3 together with the JDK: use spring-boot-2to3-migration, which covers jakarta and Spring Security 6.
- Reviewing Spring-specific pitfalls in already modern code: use spring-boot3-review.
- Virtual thread pinning and other concurrency issues beyond the upgrade: use concurrency-review.
- Codebases with no tests: pin behaviour first with characterization-tests; modernization changes semantics in subtle ways.
- Kotlin code on the JVM: use kotlin-server.

## Agent Workflow

1. **Detect target Java version**: Inspect `pom.xml`, `build.gradle`, or `--release` compiler settings.
2. **Run the candidate scanner**: Execute `sh skill/java21-modernize/scripts/scan-lite.sh <path>`.
3. **Classify every candidate**:
   - `safe`: Apply in small batches (`SK034-R01`, `SK034-R02`, `SK034-R03`, `SK034-R08`).
   - `review`: Inspect concurrency or hierarchy boundaries (`SK034-R04`, `SK034-R05`).
   - `unsafe`: Do not auto-convert; explain the semantic hazard and ask for an explicit decision (`SK034-R06`, `SK034-R07`).
4. **Apply safe changes in small batches**.
5. **Compile and run tests** after each batch.
6. **Explain semantic risks** for `review` and `unsafe` findings and request user confirmation.
7. **Summarize** with a before/after report.

## Running the Lite Scanner Without Building the CLI

```sh
sh skill/java21-modernize/scripts/scan-lite.sh src/main/java
```

Exit codes:
- `0`: No findings.
- `1`: One or more findings emitted as `file:line: RULE message`.
- `2`: Usage error (missing or invalid path).

See `skill/java21-modernize/references/equivalences-and-checklist.md` for the equivalence checklist.
