package fixtures.negative;

public final class R02_PatternInstanceof {
  public String describe(Object payload) {
    if (payload instanceof String text) {
      return text.trim();
    }
    return "";
  }
}
