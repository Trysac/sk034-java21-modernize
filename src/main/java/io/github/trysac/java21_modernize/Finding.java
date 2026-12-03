package io.github.trysac.java21_modernize;

import java.util.Comparator;
import java.util.Objects;

/**
 * An immutable modernization candidate or semantic risk finding at a specific source location.
 *
 * @param rule the rule identifier that triggered this finding
 * @param safety safety classification (`safe`, `review`, or `unsafe`)
 * @param file normalized POSIX path relative to the scan root
 * @param line 1-based line number in the source file
 * @param message explanation of the modernization candidate or semantic risk
 * @param suggestion suggested code replacement or remediation guidance
 */
public record Finding(
    RuleId rule, SafetyLevel safety, String file, int line, String message, String suggestion)
    implements Comparable<Finding> {

  private static final Comparator<Finding> NATURAL_ORDER =
      Comparator.comparing(Finding::file)
          .thenComparingInt(Finding::line)
          .thenComparing(f -> f.rule().id())
          .thenComparing(Finding::message);

  /** Validates all finding components. */
  public Finding {
    Objects.requireNonNull(rule, "rule");
    Objects.requireNonNull(safety, "safety");
    Objects.requireNonNull(file, "file");
    Objects.requireNonNull(message, "message");
    Objects.requireNonNull(suggestion, "suggestion");
    if (file.isBlank()) {
      throw new ModernizeException("INVALID_FINDING", "Finding file path must not be blank");
    }
    if (line < 1) {
      throw new ModernizeException("INVALID_FINDING", "Finding line number must be >= 1");
    }
  }

  @Override
  public int compareTo(Finding other) {
    Objects.requireNonNull(other, "other");
    return NATURAL_ORDER.compare(this, other);
  }
}
