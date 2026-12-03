# java21-modernize

Modernize Java 8/11/17 code to Java 21+ safely: records, sealed types, pattern matching, switch expressions, and virtual threads while flagging semantic risks before changing code.

## Install

Build the project with Maven:

```bash
mvn clean compile test
```

## Usage

Scan a project for modernization opportunities via CLI:

```bash
java -cp target/classes io.github.trysac.java21_modernize.Cli scan src/main/java --target 21 --format md
```

Programmatic usage example:

```java
Path root = Path.of("src/main/java");
ScanConfig config = ScanConfig.builder(root).targetVersion(21).build();
List<Finding> findings = new JavaModernizeScanner().scan(config);
System.out.println(ReportFormatter.format(findings, config));
```

## Exit codes

| Code | Meaning |
|---|---|
| `0` | No modernization findings or risks found. |
| `1` | One or more modernization findings detected. |
| `2` | Usage error (invalid flag, path, or configuration). |

## Public API

- `JavaModernizeScanner`: Performs deterministic static analysis on source files.
- `ScanConfig`: Configuration builder for target versions, rule sets, and limits.
- `Finding`: Immutable record of a modernization opportunity or semantic risk.
- `RuleId`: Defines rules (SK034-R01 to SK034-R08).

**Limits**: Files larger than 1MB are skipped; max 10,000 findings collected.

## Why not existing refactoring tools?

General-purpose refactoring tools often perform automated rewrites without safety checks. `java21-modernize` is specialized for semantic safety, classifying results as `safe`, `review`, or `unsafe` to prevent runtime behavior changes when upgrading to Java 21+.

See [docs/SECURITY.md](docs/SECURITY.md) for security policy.