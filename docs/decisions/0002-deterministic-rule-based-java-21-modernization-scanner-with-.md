# Deterministic Rule-Based Java 21 Modernization Scanner with Explicit Safety Classifications

Status: accepted (generated, pending human review)

## Context

Teams upgrading Java 8, 11, and 17 codebases to Java 21+ need static guidance that distinguishes behavior-preserving syntax modernizations from semantic hazards such as converting JPA entities to records or pinning virtual thread carriers inside synchronized blocks.

## Decision

Implement a zero-dependency, deterministic lexical/structural analyzer in Java 21 with explicit RuleId metadata (minimum Java version and SafetyLevel: safe, review, unsafe), paired with POSIX sh Lite/Pro skill scripts and JSON/Markdown report formatters.

## Consequences

The CLI and library run without external dependencies, network access, or environment reads, produce byte-identical output across runs, enforce target Java release filtering, and flag semantic risks before any code changes are applied.
