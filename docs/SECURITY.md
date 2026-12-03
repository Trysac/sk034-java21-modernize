# Security notes

## Threat model

`java21-modernize` is a static analysis library. It does not perform network operations, does not execute the analyzed code, and does not maintain global mutable state. 

### Defended

- **Malicious Input**: The library defensively validates file paths and content limits (max file size 1MB, max depth 64). Invalid configurations throw typed `ModernizeException` exceptions.
- **Side Effects**: The scanner uses only the Java standard library to read files. It performs no write operations, no shell executions, and makes no network requests.

### Not defended

- **Untrusted Execution**: This utility does not sandbox the analyzed code. It is designed to be run in a trusted development environment by the project developer.
- **OS-level Compromise**: If the host environment where this tool is executed is compromised, the scanner's output or execution cannot be guaranteed.