package fixtures.positive;

public final class R02_InstanceofCast {
  public String describe(Object payload) {
    if (payload instanceof String) {
      String text = (String) payload;
      return text.trim();
    }
    return "";
  }
}
