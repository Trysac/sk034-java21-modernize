package io.github.trysac.java21_modernize;

import java.util.Objects;

/**
 * Base unchecked exception for all {@code java21-modernize} validation, configuration, and scanning
 * errors.
 */
public final class ModernizeException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;
  private static final int MAX_MESSAGE_LENGTH = 200;

  private final String code;

  /**
   * Creates a typed modernization exception with a stable machine-readable error code.
   *
   * @param code stable machine-readable error code
   * @param message descriptive message capped at 200 characters
   */
  public ModernizeException(String code, String message) {
    super(truncate(Objects.requireNonNull(message, "message")));
    this.code = Objects.requireNonNull(code, "code");
    if (this.code.isBlank()) {
      throw new IllegalArgumentException("error code must not be blank");
    }
  }

  /**
   * Creates a typed modernization exception with a stable error code and underlying cause.
   *
   * @param code stable machine-readable error code
   * @param message descriptive message capped at 200 characters
   * @param cause underlying exception cause
   */
  public ModernizeException(String code, String message, Throwable cause) {
    super(truncate(Objects.requireNonNull(message, "message")), cause);
    this.code = Objects.requireNonNull(code, "code");
    if (this.code.isBlank()) {
      throw new IllegalArgumentException("error code must not be blank");
    }
  }

  /**
   * Returns the stable machine-readable error code.
   *
   * @return error code string
   */
  public String code() {
    return code;
  }

  private static String truncate(String text) {
    if (text.length() <= MAX_MESSAGE_LENGTH) {
      return text;
    }
    return text.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
  }
}
