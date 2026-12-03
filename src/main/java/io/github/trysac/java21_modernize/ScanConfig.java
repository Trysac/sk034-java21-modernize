package io.github.trysac.java21_modernize;

import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration for a {@link JavaModernizeScanner} execution.
 *
 * @param rootPath file or directory to scan
 * @param targetVersion target Java version (8..25)
 * @param format output report format
 * @param enabledRules non-empty set of rules to evaluate
 * @param maxFileSizeBytes maximum size in bytes permitted for a single `.java` source file
 * @param maxDepth maximum directory traversal depth
 * @param maxFindings maximum number of findings collected in a single scan
 */
public record ScanConfig(
    Path rootPath,
    int targetVersion,
    OutputFormat format,
    Set<RuleId> enabledRules,
    int maxFileSizeBytes,
    int maxDepth,
    int maxFindings) {

  /** Default target Java release (`21`). */
  public static final int DEFAULT_TARGET_VERSION = 21;

  /** Minimum supported target Java release (`8`). */
  public static final int MIN_TARGET_VERSION = 8;

  /** Maximum supported target Java release (`25`). */
  public static final int MAX_TARGET_VERSION = 25;

  /** Default maximum size of an individual source file (`1 MiB`). */
  public static final int DEFAULT_MAX_FILE_SIZE_BYTES = 1_048_576;

  /** Default maximum directory recursion depth (`64`). */
  public static final int DEFAULT_MAX_DEPTH = 64;

  /** Default cap on stored findings (`10,000`). */
  public static final int DEFAULT_MAX_FINDINGS = 10_000;

  /** Validates configuration invariants and defensively copies {@code enabledRules}. */
  public ScanConfig {
    Objects.requireNonNull(rootPath, "rootPath");
    Objects.requireNonNull(format, "format");
    Objects.requireNonNull(enabledRules, "enabledRules");
    if (targetVersion < MIN_TARGET_VERSION || targetVersion > MAX_TARGET_VERSION) {
      throw new ModernizeException(
          "INVALID_TARGET",
          "Target Java version must be between "
              + MIN_TARGET_VERSION
              + " and "
              + MAX_TARGET_VERSION
              + ", got: "
              + targetVersion);
    }
    if (enabledRules.isEmpty()) {
      throw new ModernizeException("EMPTY_RULES", "At least one rule must be enabled");
    }
    if (maxFileSizeBytes <= 0) {
      throw new ModernizeException("INVALID_LIMIT", "maxFileSizeBytes must be positive");
    }
    if (maxDepth <= 0) {
      throw new ModernizeException("INVALID_LIMIT", "maxDepth must be positive");
    }
    if (maxFindings <= 0) {
      throw new ModernizeException("INVALID_LIMIT", "maxFindings must be positive");
    }
    enabledRules = Collections.unmodifiableSet(EnumSet.copyOf(enabledRules));
  }

  /**
   * Creates a new builder rooted at {@code rootPath}.
   *
   * @param rootPath file or directory to scan
   * @return a new {@link Builder}
   */
  public static Builder builder(Path rootPath) {
    return new Builder(rootPath);
  }

  /** Mutable builder for {@link ScanConfig}. */
  public static final class Builder {
    private final Path rootPath;
    private int targetVersion = DEFAULT_TARGET_VERSION;
    private OutputFormat format = OutputFormat.MARKDOWN;
    private Set<RuleId> enabledRules = EnumSet.allOf(RuleId.class);
    private int maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES;
    private int maxDepth = DEFAULT_MAX_DEPTH;
    private int maxFindings = DEFAULT_MAX_FINDINGS;

    private Builder(Path rootPath) {
      this.rootPath = Objects.requireNonNull(rootPath, "rootPath");
    }

    /**
     * Sets the target Java release.
     *
     * @param targetVersion target Java release
     * @return this builder
     */
    public Builder targetVersion(int targetVersion) {
      this.targetVersion = targetVersion;
      return this;
    }

    /**
     * Sets the output report format.
     *
     * @param format output format
     * @return this builder
     */
    public Builder format(OutputFormat format) {
      this.format = Objects.requireNonNull(format, "format");
      return this;
    }

    /**
     * Sets the enabled rules.
     *
     * @param enabledRules set of rules to evaluate
     * @return this builder
     */
    public Builder enabledRules(Set<RuleId> enabledRules) {
      Objects.requireNonNull(enabledRules, "enabledRules");
      if (enabledRules.isEmpty()) {
        throw new ModernizeException("EMPTY_RULES", "At least one rule must be enabled");
      }
      this.enabledRules = EnumSet.copyOf(enabledRules);
      return this;
    }

    /**
     * Sets the maximum allowed source file size in bytes.
     *
     * @param maxFileSizeBytes max file size in bytes
     * @return this builder
     */
    public Builder maxFileSizeBytes(int maxFileSizeBytes) {
      this.maxFileSizeBytes = maxFileSizeBytes;
      return this;
    }

    /**
     * Sets the maximum directory traversal depth.
     *
     * @param maxDepth max directory depth
     * @return this builder
     */
    public Builder maxDepth(int maxDepth) {
      this.maxDepth = maxDepth;
      return this;
    }

    /**
     * Sets the maximum number of findings to collect.
     *
     * @param maxFindings max findings cap
     * @return this builder
     */
    public Builder maxFindings(int maxFindings) {
      this.maxFindings = maxFindings;
      return this;
    }

    /**
     * Builds the immutable {@link ScanConfig}.
     *
     * @return configured {@link ScanConfig}
     */
    public ScanConfig build() {
      return new ScanConfig(
          rootPath, targetVersion, format, enabledRules, maxFileSizeBytes, maxDepth, maxFindings);
    }
  }
}
