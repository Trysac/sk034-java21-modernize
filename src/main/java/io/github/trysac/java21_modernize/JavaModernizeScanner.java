package io.github.trysac.java21_modernize;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Deterministic static analyzer that inspects Java source files and emits ordered {@link Finding}
 * records.
 */
public final class JavaModernizeScanner {

  private static final Pattern CLASS_DECL_PATTERN =
      Pattern.compile(
          "\\b(?:(public|protected|private)\\s+)?(?:(abstract|final|sealed|non-sealed)\\s+)?"
              + "(class|interface|record)\\s+([A-Za-z_][A-Za-z0-9_]*)([^\\{]*)\\{");

  private static final Pattern EXTENDS_PATTERN =
      Pattern.compile("\\bextends\\s+([A-Za-z_][A-Za-z0-9_]*)");

  private static final Pattern IMPLEMENTS_PATTERN =
      Pattern.compile("\\bimplements\\s+([A-Za-z0-9_,\\s]+)");

  private static final Pattern JPA_OR_ORM_ANNOTATION_PATTERN =
      Pattern.compile("@(?:Entity|Table|MappedSuperclass|Embeddable|Id|Column)\\b");

  private static final Pattern PRIVATE_FINAL_FIELD_PATTERN =
      Pattern.compile(
          "\\bprivate\\s+final\\s+[A-Za-z0-9_<>\\[\\],?\\s]+\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*;");

  private static final Pattern MUTABLE_INSTANCE_FIELD_PATTERN =
      Pattern.compile(
          "(?m)^\\s*(?:private|protected|public)\\s+(?!static\\b)(?!final\\b)"
              + "[A-Za-z0-9_<>\\[\\],?]+\\s+[A-Za-z_][A-Za-z0-9_]*\\s*(?:=[^;]+)?;");

  private static final Pattern SETTER_METHOD_PATTERN =
      Pattern.compile("\\bvoid\\s+set[A-Z][A-Za-z0-9_]*\\s*\\(");

  private static final Pattern GETTER_METHOD_PATTERN =
      Pattern.compile(
          "\\bpublic\\s+[A-Za-z0-9_<>\\[\\],?]+\\s+(?:get|is)[A-Z][A-Za-z0-9_]*\\s*\\(\\s*\\)");

  private static final Pattern INSTANCEOF_NO_PATTERN_VAR =
      Pattern.compile(
          "\\bif\\s*\\(\\s*([A-Za-z_][A-Za-z0-9_]*)\\s+instanceof\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\)");

  private static final Pattern SWITCH_HEADER_PATTERN =
      Pattern.compile("\\bswitch\\s*\\([^\\)]+\\)\\s*\\{");

  private static final Pattern FIXED_OR_CACHED_POOL_PATTERN =
      Pattern.compile("\\bExecutors\\s*\\.\\s*new(?:Fixed|Cached)ThreadPool\\s*\\(");

  private static final Pattern SYNCHRONIZED_PATTERN =
      Pattern.compile("\\bsynchronized\\b[^{;\\n]*\\{");

  private static final Pattern BLOCKING_IO_PATTERN =
      Pattern.compile(
          "\\b(?:Thread\\.sleep|HttpClient|HttpURLConnection|Socket|ServerSocket|openStream|"
              + "getInputStream|getOutputStream|executeQuery|executeUpdate|readAllBytes|"
              + "readLine|Files\\.read|Files\\.write|\\.send\\s*\\(|\\.connect\\s*\\()");

  private static final Pattern POM_RELEASE_PATTERN =
      Pattern.compile(
          "<(?:maven\\.compiler\\.release|maven\\.compiler\\.target|java\\.version)>(\\d+)</");

  private static final Pattern GRADLE_RELEASE_PATTERN =
      Pattern.compile(
          "(?:sourceCompatibility|targetCompatibility|languageVersion\\s*=\\s*JavaLanguageVersion\\.of)\\s*[=\\(]?\\s*['\"]?(\\d+)");

  /** Creates a new stateless scanner instance. */
  public JavaModernizeScanner() {}

  /**
   * Detects the configured target Java release from {@code pom.xml} or {@code build.gradle} inside
   * {@code directory}, if present.
   *
   * @param directory project directory to inspect
   * @return detected Java release version, or empty if no build descriptor specifies one
   */
  public OptionalInt detectTargetVersion(Path directory) {
    Objects.requireNonNull(directory, "directory");
    if (!Files.isDirectory(directory)) {
      return OptionalInt.empty();
    }
    Path pom = directory.resolve("pom.xml");
    if (Files.isRegularFile(pom)) {
      OptionalInt fromPom = parseVersionFromFile(pom, POM_RELEASE_PATTERN);
      if (fromPom.isPresent()) {
        return fromPom;
      }
    }
    Path gradle = directory.resolve("build.gradle");
    if (Files.isRegularFile(gradle)) {
      OptionalInt fromGradle = parseVersionFromFile(gradle, GRADLE_RELEASE_PATTERN);
      if (fromGradle.isPresent()) {
        return fromGradle;
      }
    }
    return OptionalInt.empty();
  }

  private static OptionalInt parseVersionFromFile(Path file, Pattern pattern) {
    try {
      if (Files.size(file) > ScanConfig.DEFAULT_MAX_FILE_SIZE_BYTES) {
        return OptionalInt.empty();
      }
      String content = Files.readString(file, StandardCharsets.UTF_8);
      Matcher matcher = pattern.matcher(content);
      if (matcher.find()) {
        return OptionalInt.of(Integer.parseInt(matcher.group(1)));
      }
    } catch (IOException | NumberFormatException ignored) {
      return OptionalInt.empty();
    }
    return OptionalInt.empty();
  }

  /**
   * Scans the configured path and returns an immutable, deterministically sorted list of findings.
   *
   * @param config scan configuration
   * @return immutable sorted list of findings
   * @throws ModernizeException when the path does not exist, exceeds limits, or cannot be read
   */
  public List<Finding> scan(ScanConfig config) {
    Objects.requireNonNull(config, "config");
    Path root = config.rootPath();
    if (!Files.exists(root)) {
      throw new ModernizeException("PATH_NOT_FOUND", "Scan path does not exist: " + root);
    }

    List<Path> javaFiles = collectJavaFiles(root, config.maxDepth());
    if (javaFiles.isEmpty()) {
      return List.of();
    }

    List<SourceUnit> units = new ArrayList<>(javaFiles.size());
    for (Path file : javaFiles) {
      units.add(loadSourceUnit(root, file, config.maxFileSizeBytes()));
    }

    List<Finding> findings = new ArrayList<>();
    for (SourceUnit unit : units) {
      analyzeUnit(unit, units, config, findings);
      if (findings.size() >= config.maxFindings()) {
        break;
      }
    }

    Collections.sort(findings);
    if (findings.size() > config.maxFindings()) {
      return List.copyOf(findings.subList(0, config.maxFindings()));
    }
    return List.copyOf(findings);
  }

  private static List<Path> collectJavaFiles(Path root, int maxDepth) {
    if (Files.isRegularFile(root)) {
      if (root.getFileName() != null && root.getFileName().toString().endsWith(".java")) {
        return List.of(root);
      }
      return List.of();
    }
    try (Stream<Path> walk = Files.walk(root, maxDepth, FileVisitOption.FOLLOW_LINKS)) {
      return walk.filter(Files::isRegularFile)
          .filter(p -> p.getFileName() != null && p.getFileName().toString().endsWith(".java"))
          .sorted(Comparator.comparing(Path::toString))
          .toList();
    } catch (IOException e) {
      throw new ModernizeException("IO_ERROR", "Failed to traverse scan path: " + root, e);
    }
  }

  private static SourceUnit loadSourceUnit(Path root, Path file, int maxFileSizeBytes) {
    try {
      long size = Files.size(file);
      if (size > maxFileSizeBytes) {
        throw new ModernizeException(
            "FILE_TOO_LARGE", "File exceeds maxFileSizeBytes (" + maxFileSizeBytes + "): " + file);
      }
      String content = Files.readString(file, StandardCharsets.UTF_8);
      String normalizedContent = content.replace("\r\n", "\n").replace('\r', '\n');
      List<String> lines = normalizedContent.lines().toList();
      String relativePath = computeRelativePath(root, file);
      List<TypeDecl> types = parseTypeDeclarations(normalizedContent);
      return new SourceUnit(relativePath, normalizedContent, lines, types);
    } catch (IOException e) {
      throw new ModernizeException("IO_ERROR", "Failed to read Java file: " + file, e);
    }
  }

  private static String computeRelativePath(Path root, Path file) {
    if (Files.isRegularFile(root)) {
      Path fileName = file.getFileName();
      return fileName == null ? file.toString().replace('\\', '/') : fileName.toString();
    }
    return root.relativize(file).toString().replace('\\', '/');
  }

  private static void analyzeUnit(
      SourceUnit unit, List<SourceUnit> allUnits, ScanConfig config, List<Finding> out) {
    analyzePojoAndRecordRisks(unit, config, out);
    if (isRuleActive(RuleId.SK034_R02, config)) {
      analyzeInstanceofPattern(unit, out);
    }
    if (isRuleActive(RuleId.SK034_R03, config)) {
      analyzeSwitchExpressions(unit, out);
    }
    if (isRuleActive(RuleId.SK034_R04, config)) {
      analyzeSealedHierarchy(unit, allUnits, out);
    }
    if (isRuleActive(RuleId.SK034_R05, config)) {
      analyzeVirtualThreadPool(unit, out);
    }
    if (isRuleActive(RuleId.SK034_R06, config)) {
      analyzeSynchronizedPinning(unit, out);
    }
    if (isRuleActive(RuleId.SK034_R08, config)) {
      analyzeTextBlocks(unit, out);
    }
  }

  private static boolean isRuleActive(RuleId rule, ScanConfig config) {
    return config.enabledRules().contains(rule) && rule.supportsTarget(config.targetVersion());
  }

  private static void analyzePojoAndRecordRisks(
      SourceUnit unit, ScanConfig config, List<Finding> out) {
    boolean r01Active = isRuleActive(RuleId.SK034_R01, config);
    boolean r07Active = isRuleActive(RuleId.SK034_R07, config);
    if (!r01Active && !r07Active) {
      return;
    }

    boolean hasJpaAnnotation = JPA_OR_ORM_ANNOTATION_PATTERN.matcher(unit.content()).find();

    for (TypeDecl type : unit.types()) {
      if (!"class".equals(type.kind()) || "abstract".equals(type.modifier())) {
        continue;
      }
      List<String> finalFields = extractFieldNames(type.body(), PRIVATE_FINAL_FIELD_PATTERN);
      boolean hasMutableFields = MUTABLE_INSTANCE_FIELD_PATTERN.matcher(type.body()).find();
      boolean hasSetters = SETTER_METHOD_PATTERN.matcher(type.body()).find();
      boolean hasGetters = GETTER_METHOD_PATTERN.matcher(type.body()).find();
      boolean hasSuperclass = type.superType() != null && !"Object".equals(type.superType());

      boolean hasDataShape = !finalFields.isEmpty() || hasGetters || hasSetters || hasJpaAnnotation;
      if (!hasDataShape) {
        continue;
      }

      if (hasJpaAnnotation
          || (hasSuperclass && (hasGetters || !finalFields.isEmpty()))
          || hasSetters) {
        if (r07Active) {
          String reason =
              hasJpaAnnotation
                  ? "JPA/ORM annotations require a non-final class with a no-arg constructor and mutable state"
                  : (hasSuperclass
                      ? "Java records cannot extend classes ('extends " + type.superType() + "')"
                      : "Mutable setter methods break record immutability and framework bean binding");
          out.add(
              new Finding(
                  RuleId.SK034_R07,
                  SafetyLevel.UNSAFE,
                  unit.relativePath(),
                  type.line(),
                  "Class '" + type.name() + "' is unsafe to convert to a record: " + reason + ".",
                  "Keep '" + type.name() + "' as a class or map it to a separate DTO record."));
        }
        continue;
      }

      if (r01Active
          && "final".equals(type.modifier())
          && !finalFields.isEmpty()
          && !hasMutableFields
          && hasGetters) {
        String components = String.join(", ", finalFields);
        out.add(
            new Finding(
                RuleId.SK034_R01,
                SafetyLevel.SAFE,
                unit.relativePath(),
                type.line(),
                "Immutable final POJO '" + type.name() + "' can be converted to a Java record.",
                "public record " + type.name() + "(" + components + ") {}"));
      }
    }
  }

  private static List<String> extractFieldNames(String body, Pattern pattern) {
    List<String> fields = new ArrayList<>();
    Matcher matcher = pattern.matcher(body);
    while (matcher.find()) {
      fields.add(matcher.group(1));
    }
    return fields;
  }

  private static void analyzeInstanceofPattern(SourceUnit unit, List<Finding> out) {
    List<String> lines = unit.lines();
    for (int i = 0; i < lines.size(); i++) {
      Matcher matcher = INSTANCEOF_NO_PATTERN_VAR.matcher(lines.get(i));
      if (!matcher.find()) {
        continue;
      }
      String varName = matcher.group(1);
      String targetType = matcher.group(2);
      String explicitCast = "(" + targetType + ") " + varName;
      String explicitCastTight = "(" + targetType + ")" + varName;
      int lookaheadEnd = Math.min(lines.size(), i + 6);
      for (int j = i; j < lookaheadEnd; j++) {
        String candidateLine = lines.get(j);
        if (candidateLine.contains(explicitCast) || candidateLine.contains(explicitCastTight)) {
          String bindingName =
              Character.toLowerCase(targetType.charAt(0)) + targetType.substring(1) + "Val";
          out.add(
              new Finding(
                  RuleId.SK034_R02,
                  SafetyLevel.SAFE,
                  unit.relativePath(),
                  i + 1,
                  "Redundant cast to '"
                      + targetType
                      + "' after instanceof check on '"
                      + varName
                      + "' can use pattern matching.",
                  "if ("
                      + varName
                      + " instanceof "
                      + targetType
                      + " "
                      + bindingName
                      + ") { ... }"));
          break;
        }
      }
    }
  }

  private static void analyzeSwitchExpressions(SourceUnit unit, List<Finding> out) {
    Matcher matcher = SWITCH_HEADER_PATTERN.matcher(unit.content());
    while (matcher.find()) {
      int openBrace = matcher.end() - 1;
      int closeBrace = findMatchingBrace(unit.content(), openBrace);
      if (closeBrace < 0) {
        continue;
      }
      String switchBody = unit.content().substring(openBrace, closeBrace + 1);
      if (switchBody.contains("case ")
          && switchBody.contains(":")
          && switchBody.contains("break;")
          && !switchBody.contains("->")) {
        int line = lineNumberAtOffset(unit.content(), matcher.start());
        out.add(
            new Finding(
                RuleId.SK034_R03,
                SafetyLevel.SAFE,
                unit.relativePath(),
                line,
                "Traditional switch statement with 'break;' can be modernized to a switch expression.",
                "switch (value) { case LABEL -> result; default -> fallback; }"));
      }
    }
  }

  private static void analyzeSealedHierarchy(
      SourceUnit unit, List<SourceUnit> allUnits, List<Finding> out) {
    for (TypeDecl type : unit.types()) {
      boolean isCandidateBase =
          ("class".equals(type.kind()) && "abstract".equals(type.modifier()))
              || ("interface".equals(type.kind())
                  && !"sealed".equals(type.modifier())
                  && !"non-sealed".equals(type.modifier()));
      if (!isCandidateBase || type.tailHeader().contains("permits")) {
        continue;
      }

      Map<String, Boolean> subtypes = new LinkedHashMap<>();
      for (SourceUnit otherUnit : allUnits) {
        for (TypeDecl candidateSub : otherUnit.types()) {
          if (candidateSub.name().equals(type.name())) {
            continue;
          }
          boolean extendsBase = type.name().equals(candidateSub.superType());
          boolean implementsBase = candidateSub.interfaces().contains(type.name());
          if (extendsBase || implementsBase) {
            boolean isClosedSub =
                "final".equals(candidateSub.modifier()) || "record".equals(candidateSub.kind());
            subtypes.put(candidateSub.name(), isClosedSub);
          }
        }
      }

      if (!subtypes.isEmpty() && !subtypes.containsValue(Boolean.FALSE)) {
        String permitsList = String.join(", ", subtypes.keySet());
        out.add(
            new Finding(
                RuleId.SK034_R04,
                SafetyLevel.REVIEW,
                unit.relativePath(),
                type.line(),
                "Closed hierarchy rooted at '"
                    + type.name()
                    + "' with final/record subtypes ["
                    + permitsList
                    + "] is a candidate for 'sealed'.",
                "public sealed "
                    + type.kind()
                    + " "
                    + type.name()
                    + " permits "
                    + permitsList
                    + " { ... }"));
      }
    }
  }

  private static void analyzeVirtualThreadPool(SourceUnit unit, List<Finding> out) {
    if (!BLOCKING_IO_PATTERN.matcher(unit.content()).find()) {
      return;
    }
    List<String> lines = unit.lines();
    for (int i = 0; i < lines.size(); i++) {
      if (FIXED_OR_CACHED_POOL_PATTERN.matcher(lines.get(i)).find()) {
        out.add(
            new Finding(
                RuleId.SK034_R05,
                SafetyLevel.REVIEW,
                unit.relativePath(),
                i + 1,
                "Fixed or cached platform thread pool executing blocking I/O can migrate to virtual threads.",
                "Executors.newVirtualThreadPerTaskExecutor()"));
      }
    }
  }

  private static void analyzeSynchronizedPinning(SourceUnit unit, List<Finding> out) {
    Matcher matcher = SYNCHRONIZED_PATTERN.matcher(unit.content());
    while (matcher.find()) {
      int openBrace = matcher.end() - 1;
      int closeBrace = findMatchingBrace(unit.content(), openBrace);
      if (closeBrace < 0) {
        continue;
      }
      String syncBody = unit.content().substring(openBrace, closeBrace + 1);
      if (BLOCKING_IO_PATTERN.matcher(syncBody).find()) {
        int line = lineNumberAtOffset(unit.content(), matcher.start());
        out.add(
            new Finding(
                RuleId.SK034_R06,
                SafetyLevel.UNSAFE,
                unit.relativePath(),
                line,
                "'synchronized' block/method performs blocking I/O and pins carrier threads under virtual threads.",
                "Replace synchronized with java.util.concurrent.locks.ReentrantLock around blocking I/O."));
      }
    }
  }

  private static void analyzeTextBlocks(SourceUnit unit, List<Finding> out) {
    List<String> lines = unit.lines();
    int i = 0;
    while (i < lines.size()) {
      String line = lines.get(i);
      if (isMultilineConcatLine(line)
          && i + 1 < lines.size()
          && isMultilineConcatFollow(lines.get(i + 1))) {
        int startLine = i + 1;
        i += 2;
        while (i < lines.size() && isMultilineConcatFollow(lines.get(i))) {
          i++;
        }
        out.add(
            new Finding(
                RuleId.SK034_R08,
                SafetyLevel.SAFE,
                unit.relativePath(),
                startLine,
                "Multiline string literal concatenation with '\\n' can be replaced with a Java text block.",
                "\"\"\"\n...\n\"\"\""));
      } else {
        i++;
      }
    }
  }

  private static boolean isMultilineConcatLine(String line) {
    String trimmed = line.strip();
    return !trimmed.contains("\"\"\"")
        && (trimmed.endsWith("\\n\"") || trimmed.contains("\\n\" +") || trimmed.contains("\\n\"+"));
  }

  private static boolean isMultilineConcatFollow(String line) {
    String trimmed = line.strip();
    return !trimmed.contains("\"\"\"")
        && trimmed.contains("\"")
        && (trimmed.startsWith("+") || trimmed.contains("\\n\"") || trimmed.endsWith(";"));
  }

  private static List<TypeDecl> parseTypeDeclarations(String content) {
    List<TypeDecl> result = new ArrayList<>();
    Matcher matcher = CLASS_DECL_PATTERN.matcher(content);
    while (matcher.find()) {
      String modifier = matcher.group(2) == null ? "" : matcher.group(2);
      String kind = matcher.group(3);
      String name = matcher.group(4);
      String tailHeader = matcher.group(5) == null ? "" : matcher.group(5);
      int openBrace = matcher.end() - 1;
      int closeBrace = findMatchingBrace(content, openBrace);
      if (closeBrace < 0) {
        continue;
      }
      String body = content.substring(openBrace + 1, closeBrace);
      int line = lineNumberAtOffset(content, matcher.start());
      String superType = null;
      Matcher extMatcher = EXTENDS_PATTERN.matcher(tailHeader);
      if (extMatcher.find()) {
        superType = extMatcher.group(1);
      }
      List<String> interfaces = new ArrayList<>();
      Matcher implMatcher = IMPLEMENTS_PATTERN.matcher(tailHeader);
      if (implMatcher.find()) {
        String rawList = implMatcher.group(1);
        int start = 0;
        while (start < rawList.length()) {
          int comma = rawList.indexOf(',', start);
          String token =
              (comma < 0 ? rawList.substring(start) : rawList.substring(start, comma)).strip();
          if (!token.isEmpty()) {
            int space = token.indexOf(' ');
            interfaces.add(space < 0 ? token : token.substring(0, space));
          }
          if (comma < 0) {
            break;
          }
          start = comma + 1;
        }
      }
      result.add(
          new TypeDecl(
              name, kind, modifier, superType, List.copyOf(interfaces), tailHeader, line, body));
    }
    return result;
  }

  private static int findMatchingBrace(String content, int openBraceIndex) {
    int depth = 0;
    for (int i = openBraceIndex; i < content.length(); i++) {
      char ch = content.charAt(i);
      if (ch == '{') {
        depth++;
      } else if (ch == '}') {
        depth--;
        if (depth == 0) {
          return i;
        }
      }
    }
    return -1;
  }

  private static int lineNumberAtOffset(String content, int offset) {
    int line = 1;
    for (int i = 0; i < offset && i < content.length(); i++) {
      if (content.charAt(i) == '\n') {
        line++;
      }
    }
    return line;
  }

  private record SourceUnit(
      String relativePath, String content, List<String> lines, List<TypeDecl> types) {}

  private record TypeDecl(
      String name,
      String kind,
      String modifier,
      String superType,
      List<String> interfaces,
      String tailHeader,
      int line,
      String body) {}
}
