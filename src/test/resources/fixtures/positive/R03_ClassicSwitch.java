package fixtures.positive;

public final class R03_ClassicSwitch {
  public int priority(String level) {
    int result;
    switch (level) {
      case "HIGH":
        result = 1;
        break;
      default:
        result = 2;
        break;
    }
    return result;
  }
}
