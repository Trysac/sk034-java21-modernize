package io.github.trysac.java21_modernize;

import java.util.Locale;
import java.util.Objects;

/** Catalog of Java 21 modernization rules and semantic risk detectors. */
public enum RuleId {
  /** Immutable POJO class convertible to a Java record. */
  SK034_R01("SK034-R01", 16, SafetyLevel.SAFE, "Immutable POJO class convertible to record"),
  /** `instanceof` check followed by explicit cast convertible to pattern matching. */
  SK034_R02("SK034-R02", 16, SafetyLevel.SAFE, "instanceof + cast convertible to pattern matching"),
  /** Traditional `switch` statement with `break` convertible to switch expression. */
  SK034_R03(
      "SK034-R03", 14, SafetyLevel.SAFE, "switch with break convertible to switch expression"),
  /** Closed class hierarchy candidate for `sealed` type declaration. */
  SK034_R04("SK034-R04", 17, SafetyLevel.REVIEW, "Closed hierarchy candidate for sealed type"),
  /** Fixed or cached thread pool with blocking I/O candidate for virtual threads. */
  SK034_R05(
      "SK034-R05",
      21,
      SafetyLevel.REVIEW,
      "Fixed thread pool with blocking I/O candidate for virtual threads"),
  /** Risk: `synchronized` block or method with blocking I/O pins carrier thread. */
  SK034_R06(
      "SK034-R06",
      21,
      SafetyLevel.UNSAFE,
      "Risk: synchronized with blocking I/O pins virtual thread carrier"),
  /** Risk: JPA entity, inherited class, or mutable bean unsafe to convert to record. */
  SK034_R07(
      "SK034-R07",
      16,
      SafetyLevel.UNSAFE,
      "Risk: framework entity, inheritance, or setters unsafe for record conversion"),
  /** Multiline concatenated string literals convertible to text blocks. */
  SK034_R08(
      "SK034-R08",
      15,
      SafetyLevel.SAFE,
      "Multiline string concatenation convertible to text block");

  private final String id;
  private final int minJavaVersion;
  private final SafetyLevel defaultSafety;
  private final String title;

  RuleId(String id, int minJavaVersion, SafetyLevel defaultSafety, String title) {
    this.id = Objects.requireNonNull(id, "id");
    this.minJavaVersion = minJavaVersion;
    this.defaultSafety = Objects.requireNonNull(defaultSafety, "defaultSafety");
    this.title = Objects.requireNonNull(title, "title");
  }

  /**
   * Returns the canonical rule identifier (for example {@code SK034-R01}).
   *
   * @return canonical rule ID
   */
  public String id() {
    return id;
  }

  /**
   * Returns the minimum Java release version that supports this modernization rule.
   *
   * @return minimum Java release version
   */
  public int minJavaVersion() {
    return minJavaVersion;
  }

  /**
   * Returns the default safety classification for this rule.
   *
   * @return default {@link SafetyLevel}
   */
  public SafetyLevel defaultSafety() {
    return defaultSafety;
  }

  /**
   * Returns a short human-readable summary of the rule.
   *
   * @return rule summary title
   */
  public String title() {
    return title;
  }

  /**
   * Checks whether this rule applies to the given target Java version.
   *
   * @param targetVersion target Java version
   * @return {@code true} if {@code targetVersion >= minJavaVersion()}
   */
  public boolean supportsTarget(int targetVersion) {
    return targetVersion >= minJavaVersion;
  }

  /**
   * Parses a canonical rule identifier such as {@code SK034-R01}.
   *
   * @param raw rule identifier string
   * @return matching {@link RuleId}
   * @throws ModernizeException when the rule identifier is unknown
   */
  public static RuleId parse(String raw) {
    Objects.requireNonNull(raw, "raw");
    String normalized = raw.strip().toUpperCase(Locale.ROOT);
    for (RuleId rule : values()) {
      if (rule.id.equals(normalized)) {
        return rule;
      }
    }
    throw new ModernizeException("UNKNOWN_RULE", "Unknown rule identifier: '" + normalized + "'");
  }
}
