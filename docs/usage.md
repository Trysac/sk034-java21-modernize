# Usage Guide

`java21-modernize` analyzes Java source files for safe modernization opportunities and semantic migration hazards when moving from Java 8, 11, or 17 to Java 21+.

## Command Syntax

```bash
java21-modernize scan <path> [--target 21] [--format json|md] [--only SK034-R01,...]
```

## Flags

| Flag | Default | Description |
|---|---|---|
| `<path>` | *(required)* | File or directory containing `.java` sources to analyze. |
| `--target <int>` | `21` | Target Java release (`8`, `11`, `17`, `21`, or newer). Suppresses rules requiring a newer language level. |
| `--format <json\|md>` | `md` | Output format: structured JSON (`json`) or human-readable Markdown (`md`). |
| `--only <rules>` | *(all)* | Comma-separated list of rule IDs to enable (for example `SK034-R01,SK034-R06`). |
| `--help`, `-h` | - | Print command usage help and exit with `0`. |

## Exit Codes

- `0`: Scan finished cleanly and produced `0` findings.
- `1`: Scan finished cleanly and produced `1` or more findings (`safe`, `review`, or `unsafe`).
- `2`: Usage error (missing path, nonexistent path, invalid `--target`, invalid `--format`, or unknown rule ID in `--only`).

## Determinism and Safety Guarantees

- No network calls are made.
- No environment variables are read.
- Analyzed Java code is never compiled or executed.
- Findings are sorted deterministically by relative file path, line number, rule ID, and message.
