package io.github.trysac.java21_modernize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.AlphaChars;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.StringLength;

/** Property-based tests for finding ordering and report determinism. */
class ModernizePropertiesTest {

  @Property
  void findingOrderingIsTotalAndDeterministic(
      @ForAll @AlphaChars @StringLength(min = 1, max = 12) String fileA,
      @ForAll @AlphaChars @StringLength(min = 1, max = 12) String fileB,
      @ForAll @IntRange(min = 1, max = 500) int lineA,
      @ForAll @IntRange(min = 1, max = 500) int lineB) {
    Finding f1 =
        new Finding(
            RuleId.SK034_R01, SafetyLevel.SAFE, fileA + ".java", lineA, "message A", "fix A");
    Finding f2 =
        new Finding(
            RuleId.SK034_R06, SafetyLevel.UNSAFE, fileB + ".java", lineB, "message B", "fix B");

    List<Finding> order1 = new ArrayList<>(List.of(f1, f2));
    List<Finding> order2 = new ArrayList<>(List.of(f2, f1));
    Collections.sort(order1);
    Collections.sort(order2);

    assertEquals(order1, order2);
    assertTrue(Integer.signum(f1.compareTo(f2)) == -Integer.signum(f2.compareTo(f1)));
  }
}
