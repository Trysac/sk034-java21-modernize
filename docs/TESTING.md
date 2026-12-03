# Testing

## Test suites

Tests are located in `src/test/java/io/github/trysac/java21_modernize/JavaModernizeScannerTest.java` and cover both unit and integration scenarios.

## Coverage

- `JavaModernizeScannerTest`: Executes analysis against fixture sets stored in `src/test/resources/fixtures/`.
    - **Positive cases**: Verified for each rule ID (R01-R08) to ensure they trigger the correct finding, safety level, and message.
    - **Negative cases**: Verified for each rule ID to ensure no findings are produced for already modernized code.
- `Cli` integration: Tests verify exit codes (0, 1, 2) and output format correctness (JSON vs Markdown) across multiple runs to ensure determinism.
- `ScanConfig` validation: Ensures limits for file size, depth, and findings count are strictly enforced.
- Build descriptor detection: Tests verify that the scanner correctly parses target Java versions from `pom.xml` and `build.gradle` fixtures.