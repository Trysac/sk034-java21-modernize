package io.github.trysac.java21_modernize;

import java.util.Locale;
import java.util.Objects;

/** Supported CLI and programmatic report output formats. */
public enum OutputFormat {
  /** Structured JSON report format. */
  JSON("json"),
  /** Human-readable Markdown report format. */
  MARKDOWN("md");

  private final String flagValue;

  OutputFormat(String flagValue) {
    this.flagValue = Objects.requireNonNull(flagValue, "flagValue");
  }

  /**
   * Returns the CLI flag value (`json` or `md`).
   *
   * @return CLI flag value
   */
  public String flagValue() {
    return flagValue;
  }

  /**
   * Parses a CLI `--format` token into an {@link OutputFormat}.
   *
   * @param raw raw format token
   * @return parsed {@link OutputFormat}
   * @throws ModernizeException when {@code raw} is not `json` or `md`
   */
  public static OutputFormat parse(String raw) {
    Objects.requireNonNull(raw, "raw");
    String normalized = raw.strip().toLowerCase(Locale.ROOT);
    return switch (normalized) {
      case "json" -> JSON;
      case "md", "markdown" -> MARKDOWN;
      default ->
          throw new ModernizeException(
              "INVALID_FORMAT", "Unsupported output format '" + normalized + "'; expected json|md");
    };
  }
}
