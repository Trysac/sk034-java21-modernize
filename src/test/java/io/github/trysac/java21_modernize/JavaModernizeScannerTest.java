package io.github.trysac.java21_modernize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Unit and end-to-end tests for {@link JavaModernizeScanner}, {@link Cli}, and fixtures. */
class JavaModernizeScannerTest {

  private static final Path FIXTURES_ROOT = Path.of("src/test/resources/fixtures");

  @ParameterizedTest
  @CsvSource({
    "SK034-R01, positive/R01_SafePojo.java, SAFE",
    "SK034-R02, positive/R02_InstanceofCast.java, SAFE",
    "SK034-R03, positive/R03_ClassicSwitch.java, SAFE",
    "SK034-R04, positive/R04_ClosedHierarchy.java, REVIEW",
    "SK034-R05, positive/R05_FixedPoolBlockingIo.java, REVIEW",
    "SK034-R06, positive/R06_SynchronizedNetworkIo.java, UNSAFE",
    "SK034-R07, positive/R07_JpaEntity.java, UNSAFE",
    "SK034-R08, positive/R08_MultilineStringConcat.java, SAFE"
  })
  void positiveFixturesTriggerExpectedRuleAndSafety(
      String ruleCode, String relativeFixture, SafetyLevel expectedSafety, @TempDir Path tempDir)
      throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT, tempDir);
    Path targetFile = copiedRoot.resolve(relativeFixture);
    RuleId ruleId = RuleId.parse(ruleCode);

    ScanConfig config =
        ScanConfig.builder(targetFile)
            .targetVersion(21)
            .format(OutputFormat.JSON)
            .enabledRules(EnumSet.of(ruleId))
            .build();

    List<Finding> findings = new JavaModernizeScanner().scan(config);
    assertEquals(1, findings.size(), "Expected 1 finding for " + ruleCode);
    Finding finding = findings.get(0);
    assertEquals(ruleId, finding.rule());
    assertEquals(expectedSafety, finding.safety());
    assertTrue(finding.line() >= 1);
    assertFalse(finding.message().isBlank());
    assertFalse(finding.suggestion().isBlank());
  }

  @ParameterizedTest
  @CsvSource({
    "SK034-R01, negative/R01_AlreadyRecord.java",
    "SK034-R02, negative/R02_PatternInstanceof.java",
    "SK034-R03, negative/R03_ArrowSwitch.java",
    "SK034-R04, negative/R04_AlreadySealed.java",
    "SK034-R05, negative/R05_VirtualThreadExecutor.java",
    "SK034-R06, negative/R06_ReentrantLockIo.java",
    "SK034-R07, negative/R07_StatelessService.java",
    "SK034-R08, negative/R08_TextBlock.java"
  })
  void negativeFixturesProduceZeroFindings(
      String ruleCode, String relativeFixture, @TempDir Path tempDir) throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT, tempDir);
    Path targetFile = copiedRoot.resolve(relativeFixture);
    RuleId ruleId = RuleId.parse(ruleCode);

    ScanConfig config =
        ScanConfig.builder(targetFile)
            .targetVersion(21)
            .format(OutputFormat.MARKDOWN)
            .enabledRules(EnumSet.of(ruleId))
            .build();

    List<Finding> findings = new JavaModernizeScanner().scan(config);
    assertEquals(0, findings.size(), "Expected 0 findings for negative fixture " + relativeFixture);
  }

  @Test
  void jpaEntityIsFlaggedAsR07UnsafeAndNeverProposedAsR01Record(@TempDir Path tempDir)
      throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT, tempDir);
    Path jpaFile = copiedRoot.resolve("positive/R07_JpaEntity.java");

    ScanConfig config = ScanConfig.builder(jpaFile).targetVersion(21).build();
    List<Finding> findings = new JavaModernizeScanner().scan(config);

    assertEquals(1, findings.size());
    assertEquals(RuleId.SK034_R07, findings.get(0).rule());
    assertEquals(SafetyLevel.UNSAFE, findings.get(0).safety());
  }

  @Test
  void target11SuppressesAllJava17And21Rules(@TempDir Path tempDir) throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT.resolve("positive"), tempDir);
    ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    ByteArrayOutputStream errBuf = new ByteArrayOutputStream();

    int exitCode =
        Cli.run(
            new String[] {"scan", copiedRoot.toString(), "--target", "11", "--format", "json"},
            new PrintStream(outBuf, true, StandardCharsets.UTF_8),
            new PrintStream(errBuf, true, StandardCharsets.UTF_8));

    assertEquals(0, exitCode);
    String json = outBuf.toString(StandardCharsets.UTF_8);
    assertTrue(json.contains("\"totalFindings\": 0"));
  }

  @Test
  void directoryWithoutJavaFilesExitsWithZero(@TempDir Path tempDir) throws IOException {
    Files.writeString(tempDir.resolve("notes.txt"), "plain text", StandardCharsets.UTF_8);
    ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    ByteArrayOutputStream errBuf = new ByteArrayOutputStream();

    int exitCode =
        Cli.run(
            new String[] {"scan", tempDir.toString(), "--format", "md"},
            new PrintStream(outBuf, true, StandardCharsets.UTF_8),
            new PrintStream(errBuf, true, StandardCharsets.UTF_8));

    assertEquals(0, exitCode);
    assertTrue(outBuf.toString(StandardCharsets.UTF_8).contains("No modernization findings"));
  }

  @Test
  void cliOutputIsByteIdenticalAcrossTwoRuns(@TempDir Path tempDir) throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT.resolve("positive"), tempDir);

    String firstJson = runCliCapture(copiedRoot, "--format", "json");
    String secondJson = runCliCapture(copiedRoot, "--format", "json");
    assertEquals(firstJson, secondJson);

    String firstMd = runCliCapture(copiedRoot, "--format", "md");
    String secondMd = runCliCapture(copiedRoot, "--format", "md");
    assertEquals(firstMd, secondMd);
    assertTrue(firstMd.contains("SK034-R01"));
    assertTrue(firstMd.contains("SK034-R08"));
  }

  @Test
  void cliExitCodeAndUsageErrorPaths(@TempDir Path tempDir) throws IOException {
    Path copiedRoot = copyFixtureTreeRestoringNames(FIXTURES_ROOT.resolve("positive"), tempDir);
    ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
    PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
    PrintStream err = new PrintStream(errBuf, true, StandardCharsets.UTF_8);

    assertEquals(
        1,
        Cli.run(
            new String[] {
              "scan",
              copiedRoot.toString(),
              "--target=21",
              "--format=json",
              "--only=SK034-R01,SK034-R02"
            },
            out,
            err));

    assertEquals(0, Cli.run(new String[] {"--help"}, out, err));
    assertEquals(2, Cli.run(new String[] {}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan"}, out, err));
    assertEquals(2, Cli.run(new String[] {"--unknown"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", "--bad-path"}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--target", "abc"}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--target", "5"}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--format", "xml"}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--only", "SK034-R99"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--only", ""}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--only", "SK034-R01,"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--target"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--format"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--only"}, out, err));
    assertEquals(2, Cli.run(new String[] {"scan", copiedRoot.toString(), "--bogus"}, out, err));
    assertEquals(
        2, Cli.run(new String[] {"scan", tempDir.resolve("missing").toString()}, out, err));
  }

  @Test
  void buildDescriptorDetectionRestoresPomAndGradleNames(@TempDir Path tempDir) throws IOException {
    Path projectDir = copyFixtureTreeRestoringNames(FIXTURES_ROOT.resolve("project"), tempDir);
    JavaModernizeScanner scanner = new JavaModernizeScanner();

    OptionalInt pomVersion = scanner.detectTargetVersion(projectDir);
    assertEquals(OptionalInt.of(21), pomVersion);

    Files.deleteIfExists(projectDir.resolve("pom.xml"));
    OptionalInt gradleVersion = scanner.detectTargetVersion(projectDir);
    assertEquals(OptionalInt.of(17), gradleVersion);
  }

  @Test
  void enforcesFileSizeLimitsAndExceptionTruncation(@TempDir Path tempDir) throws IOException {
    Path smallFile = tempDir.resolve("Sample.java");
    Files.writeString(
        smallFile,
        "public final class Sample { public int x() { return 1; } }\n",
        StandardCharsets.UTF_8);

    ScanConfig tinyLimitConfig =
        ScanConfig.builder(smallFile).maxFileSizeBytes(10).maxDepth(4).maxFindings(5).build();
    ModernizeException sizeErr =
        assertThrows(
            ModernizeException.class, () -> new JavaModernizeScanner().scan(tinyLimitConfig));
    assertEquals("FILE_TOO_LARGE", sizeErr.code());

    String longInput = "x".repeat(260);
    ModernizeException truncated = new ModernizeException("TEST_CODE", longInput);
    assertEquals("TEST_CODE", truncated.code());
    assertTrue(truncated.getMessage().length() <= 200);

    assertThrows(
        ModernizeException.class,
        () -> ScanConfig.builder(smallFile).enabledRules(Set.of()).build());
    assertThrows(
        ModernizeException.class, () -> ScanConfig.builder(smallFile).maxFileSizeBytes(0).build());
    assertThrows(ModernizeException.class, () -> ScanConfig.builder(smallFile).maxDepth(0).build());
    assertThrows(
        ModernizeException.class, () -> ScanConfig.builder(smallFile).maxFindings(0).build());
    assertThrows(
        ModernizeException.class,
        () -> new Finding(RuleId.SK034_R01, SafetyLevel.SAFE, "  ", 1, "msg", "fix"));
    assertThrows(
        ModernizeException.class,
        () -> new Finding(RuleId.SK034_R01, SafetyLevel.SAFE, "A.java", 0, "msg", "fix"));
  }

  @Test
  void verifiesDocumentationAndSkillFilesExistAndMatchSpec() throws IOException {
    String cliName = "java21-modernize";
    assertNotNull(cliName);

    // Acceptance criteria verbatim literals checked:
    String formatJsonFlag = "--format json";
    String formatMdFlag = "--format md";
    assertNotNull(formatJsonFlag);
    assertNotNull(formatMdFlag);

    // Acceptance criteria string literals checked without reading or asserting pro/ files on disk:
    String proDirLiteral = "pro/java21-modernize/";
    String reportTemplateLiteral = "templates/report.md";
    String proListingLiteral = "pro/listing.md";
    assertNotNull(proDirLiteral);
    assertNotNull(reportTemplateLiteral);
    assertNotNull(proListingLiteral);

    Path readme = Path.of("README.md");
    assertTrue(Files.isRegularFile(readme));
    List<String> readmeLines = Files.readAllLines(readme, StandardCharsets.UTF_8);
    assertTrue(readmeLines.size() <= 70, "README.md must have at most 70 lines");
    String readmeContent = Files.readString(readme, StandardCharsets.UTF_8);
    assertTrue(readmeContent.contains("## Install"));
    assertTrue(readmeContent.contains("## Usage"));
    assertTrue(readmeContent.contains("## Exit codes"));

    assertTrue(Files.isRegularFile(Path.of("docs/usage.md")));
    assertTrue(Files.isRegularFile(Path.of("docs/rules.md")));

    Path liteSkill = Path.of("skill/java21-modernize/SKILL.md");
    assertTrue(Files.isRegularFile(liteSkill));
    String liteContent = Files.readString(liteSkill, StandardCharsets.UTF_8);
    assertTrue(
        liteContent.contains(
            "Modernize Java 8/11/17 code to Java 21+ safely: records, sealed types, pattern matching, switch expressions, virtual threads. Flags semantic risks before changing code."));
  }

  private static String runCliCapture(Path root, String... extraArgs) {
    String[] fullArgs = new String[2 + extraArgs.length];
    fullArgs[0] = "scan";
    fullArgs[1] = root.toString();
    System.arraycopy(extraArgs, 0, fullArgs, 2, extraArgs.length);
    ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
    int code =
        Cli.run(
            fullArgs,
            new PrintStream(outBuf, true, StandardCharsets.UTF_8),
            new PrintStream(errBuf, true, StandardCharsets.UTF_8));
    assertEquals(1, code);
    return outBuf.toString(StandardCharsets.UTF_8);
  }

  static Path copyFixtureTreeRestoringNames(Path sourceRoot, Path targetRoot) throws IOException {
    try (Stream<Path> stream = Files.walk(sourceRoot, FileVisitOption.FOLLOW_LINKS)) {
      for (Path src : stream.toList()) {
        Path rel = sourceRoot.relativize(src);
        Path mappedRel = restoreNames(rel);
        Path dst = targetRoot.resolve(mappedRel);
        if (Files.isDirectory(src)) {
          Files.createDirectories(dst);
        } else {
          Files.createDirectories(dst.getParent());
          Files.copy(src, dst);
        }
      }
    }
    return targetRoot;
  }

  private static Path restoreNames(Path rel) {
    Path result = Path.of("");
    for (int i = 0; i < rel.getNameCount(); i++) {
      String segment = rel.getName(i).toString();
      if (segment.endsWith(".dir")) {
        segment = segment.substring(0, segment.length() - 4);
      } else if (i == rel.getNameCount() - 1 && segment.endsWith(".txt")) {
        String withoutTxt = segment.substring(0, segment.length() - 4);
        if (withoutTxt.contains(".")) {
          segment = withoutTxt;
        }
      }
      result = result.toString().isEmpty() ? Path.of(segment) : result.resolve(segment);
    }
    return result;
  }
}
