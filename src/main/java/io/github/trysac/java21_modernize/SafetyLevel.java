package io.github.trysac.java21_modernize;

import java.util.Objects;

/** Safety classification attached to every modernization finding. */
public enum SafetyLevel {
  /** Behavior-preserving syntax modernization safe to apply in small batches. */
  SAFE("safe"),
  /** Modernization candidate requiring architectural or concurrency review. */
  REVIEW("review"),
  /** Semantic hazard where naive modernization alters runtime behavior or framework contracts. */
  UNSAFE("unsafe");

  private final String label;

  SafetyLevel(String label) {
    this.label = Objects.requireNonNull(label, "label");
  }

  /**
   * Returns the wire-format lowercase label (`safe`, `review`, or `unsafe`).
   *
   * @return lowercase safety label
   */
  public String label() {
    return label;
  }
}
