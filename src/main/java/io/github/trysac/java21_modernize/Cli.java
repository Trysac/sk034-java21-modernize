package io.github.trysac.java21_modernize;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Command-line interface entry point for {@code java21-modernize}.
 *
 * <p>Usage: {@code java21-modernize scan <path> [--target 21] [--format json|md] [--only
 * SK034-R01,...]}
 */
public final class Cli {

  /** Exit code when no modernization candidates or risks are found. */
  public static final int EXIT_OK = 0;

  /** Exit code when one or more modernization candidates or risks are found. */
  public static final int EXIT_FINDINGS = 1;

  /** Exit code when CLI arguments or input paths are invalid. */
  public static final int EXIT_USAGE_ERROR = 2;

  private static final String USAGE_TEXT =
      "Usage: java21-modernize scan <path> [--target 21] [--format json|md] [--only SK034-R01,...]";

  private Cli() {}

  /**
   * Standard main entry point that exits with the CLI status code.
   *
   * @param args CLI arguments
   */
  public static void main(String[] args) {
    int code = run(args, System.out, System.err);
    System.exit(code);
  }

  /**
   * Executes the CLI without terminating the JVM.
   *
   * @param args command-line arguments
   * @param out standard output stream
   * @param err standard error stream
   * @return exit status (`0` no findings, `1` findings, `2` usage error)
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    Objects.requireNonNull(args, "args");
    Objects.requireNonNull(out, "out");
    Objects.requireNonNull(err, "err");

    if (args.length == 0) {
      err.println(USAGE_TEXT);
      return EXIT_USAGE_ERROR;
    }
    for (String arg : args) {
      if ("--help".equals(arg) || "-h".equals(arg)) {
        out.println(USAGE_TEXT);
        return EXIT_OK;
      }
    }

    try {
      ScanConfig config = parseArgs(args);
      JavaModernizeScanner scanner = new JavaModernizeScanner();
      List<Finding> findings = scanner.scan(config);
      out.print(ReportFormatter.format(findings, config));
      return findings.isEmpty() ? EXIT_OK : EXIT_FINDINGS;
    } catch (ModernizeException e) {
      err.println("Error [" + e.code() + "]: " + e.getMessage());
      err.println(USAGE_TEXT);
      return EXIT_USAGE_ERROR;
    }
  }

  static ScanConfig parseArgs(String[] args) {
    int index = 0;
    if ("scan".equals(args[0])) {
      index = 1;
    } else if (args[0].startsWith("-")) {
      throw new ModernizeException("MISSING_PATH", "Missing scan target path");
    }

    if (index >= args.length) {
      throw new ModernizeException("MISSING_PATH", "Missing <path> argument after 'scan'");
    }

    String rawPath = args[index++];
    if (rawPath.isBlank() || rawPath.startsWith("-")) {
      throw new ModernizeException("INVALID_PATH", "Invalid scan path: " + rawPath);
    }

    ScanConfig.Builder builder = ScanConfig.builder(Path.of(rawPath));
    while (index < args.length) {
      String token = args[index++];
      if ("--target".equals(token)) {
        if (index >= args.length) {
          throw new ModernizeException("MISSING_VALUE", "Missing value for --target");
        }
        builder.targetVersion(parseTarget(args[index++]));
      } else if (token.startsWith("--target=")) {
        builder.targetVersion(parseTarget(token.substring("--target=".length())));
      } else if ("--format".equals(token)) {
        if (index >= args.length) {
          throw new ModernizeException("MISSING_VALUE", "Missing value for --format");
        }
        builder.format(OutputFormat.parse(args[index++]));
      } else if (token.startsWith("--format=")) {
        builder.format(OutputFormat.parse(token.substring("--format=".length())));
      } else if ("--only".equals(token)) {
        if (index >= args.length) {
          throw new ModernizeException("MISSING_VALUE", "Missing value for --only");
        }
        builder.enabledRules(parseRuleList(args[index++]));
      } else if (token.startsWith("--only=")) {
        builder.enabledRules(parseRuleList(token.substring("--only=".length())));
      } else {
        throw new ModernizeException("UNKNOWN_FLAG", "Unknown argument: " + token);
      }
    }
    return builder.build();
  }

  private static int parseTarget(String value) {
    try {
      return Integer.parseInt(value.strip());
    } catch (NumberFormatException e) {
      throw new ModernizeException(
          "INVALID_TARGET", "Invalid --target integer value: '" + value + "'", e);
    }
  }

  private static Set<RuleId> parseRuleList(String csv) {
    if (csv == null || csv.isBlank()) {
      throw new ModernizeException("EMPTY_RULES", "--only requires at least one rule ID");
    }
    Set<RuleId> rules = EnumSet.noneOf(RuleId.class);
    int start = 0;
    while (start <= csv.length()) {
      int comma = csv.indexOf(',', start);
      String part = comma < 0 ? csv.substring(start) : csv.substring(start, comma);
      String trimmed = part.strip();
      if (trimmed.isEmpty()) {
        throw new ModernizeException("EMPTY_RULES", "Empty rule token in --only list");
      }
      rules.add(RuleId.parse(trimmed));
      if (comma < 0) {
        break;
      }
      start = comma + 1;
    }
    return rules;
  }
}
