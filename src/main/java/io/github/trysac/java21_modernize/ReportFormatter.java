package io.github.trysac.java21_modernize;

import java.util.List;
import java.util.Objects;

/** Formats scan results into deterministic JSON or Markdown reports. */
public final class ReportFormatter {

  private ReportFormatter() {}

  /**
   * Formats the ordered findings according to {@link ScanConfig#format()}.
   *
   * @param findings findings to render
   * @param config scan configuration
   * @return formatted report string ending with a newline
   */
  public static String format(List<Finding> findings, ScanConfig config) {
    Objects.requireNonNull(findings, "findings");
    Objects.requireNonNull(config, "config");
    List<Finding> sorted = findings.stream().sorted().toList();
    return switch (config.format()) {
      case JSON -> formatJson(sorted, config.targetVersion());
      case MARKDOWN -> formatMarkdown(sorted, config.targetVersion());
    };
  }

  private static String formatJson(List<Finding> findings, int targetVersion) {
    long safeCount = findings.stream().filter(f -> f.safety() == SafetyLevel.SAFE).count();
    long reviewCount = findings.stream().filter(f -> f.safety() == SafetyLevel.REVIEW).count();
    long unsafeCount = findings.stream().filter(f -> f.safety() == SafetyLevel.UNSAFE).count();

    StringBuilder sb = new StringBuilder(256 + findings.size() * 160);
    sb.append("{\n");
    sb.append("  \"target\": ").append(targetVersion).append(",\n");
    sb.append("  \"totalFindings\": ").append(findings.size()).append(",\n");
    sb.append("  \"counts\": {\n");
    sb.append("    \"safe\": ").append(safeCount).append(",\n");
    sb.append("    \"review\": ").append(reviewCount).append(",\n");
    sb.append("    \"unsafe\": ").append(unsafeCount).append("\n");
    sb.append("  },\n");
    sb.append("  \"findings\": [");
    if (!findings.isEmpty()) {
      sb.append('\n');
      for (int i = 0; i < findings.size(); i++) {
        Finding f = findings.get(i);
        sb.append("    {\n");
        sb.append("      \"rule\": \"").append(escapeJson(f.rule().id())).append("\",\n");
        sb.append("      \"safety\": \"").append(escapeJson(f.safety().label())).append("\",\n");
        sb.append("      \"file\": \"").append(escapeJson(f.file())).append("\",\n");
        sb.append("      \"line\": ").append(f.line()).append(",\n");
        sb.append("      \"message\": \"").append(escapeJson(f.message())).append("\",\n");
        sb.append("      \"suggestion\": \"").append(escapeJson(f.suggestion())).append("\"\n");
        sb.append("    }");
        if (i + 1 < findings.size()) {
          sb.append(',');
        }
        sb.append('\n');
      }
      sb.append("  ");
    }
    sb.append("]\n}\n");
    return sb.toString();
  }

  private static String formatMarkdown(List<Finding> findings, int targetVersion) {
    long safeCount = findings.stream().filter(f -> f.safety() == SafetyLevel.SAFE).count();
    long reviewCount = findings.stream().filter(f -> f.safety() == SafetyLevel.REVIEW).count();
    long unsafeCount = findings.stream().filter(f -> f.safety() == SafetyLevel.UNSAFE).count();

    StringBuilder sb = new StringBuilder(256 + findings.size() * 140);
    sb.append("# Java ").append(targetVersion).append(" Modernization Report\n\n");
    sb.append("- Target Java version: `").append(targetVersion).append("`\n");
    sb.append("- Total findings: `").append(findings.size()).append("` (");
    sb.append("`safe`: ").append(safeCount).append(", ");
    sb.append("`review`: ").append(reviewCount).append(", ");
    sb.append("`unsafe`: ").append(unsafeCount).append(")\n\n");
    sb.append("## Findings\n\n");
    if (findings.isEmpty()) {
      sb.append("No modernization findings detected.\n");
      return sb.toString();
    }
    for (Finding f : findings) {
      sb.append("- `").append(f.file()).append(':').append(f.line()).append("` ");
      sb.append("**").append(f.rule().id()).append("** ");
      sb.append("(`safety: ").append(f.safety().label()).append("`): ");
      sb.append(f.message()).append('\n');
      sb.append("  Suggested: `").append(f.suggestion().replace('\n', ' ')).append("`\n");
    }
    return sb.toString();
  }

  private static String escapeJson(String value) {
    StringBuilder out = new StringBuilder(value.length() + 8);
    for (int i = 0; i < value.length(); i++) {
      char ch = value.charAt(i);
      switch (ch) {
        case '"' -> out.append("\\\"");
        case '\\' -> out.append("\\\\");
        case '\n' -> out.append("\\n");
        case '\r' -> out.append("\\r");
        case '\t' -> out.append("\\t");
        default -> out.append(ch);
      }
    }
    return out.toString();
  }
}
