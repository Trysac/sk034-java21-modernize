package fixtures.negative;

public final class R03_ArrowSwitch {
  public int priority(String level) {
    return switch (level) {
      case "HIGH" -> 1;
      default -> 2;
    };
  }
}
