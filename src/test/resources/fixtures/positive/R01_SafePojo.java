package fixtures.positive;

public final class R01_SafePojo {
  private final String id;
  private final int count;

  public R01_SafePojo(String id, int count) {
    this.id = id;
    this.count = count;
  }

  public String getId() {
    return id;
  }

  public int getCount() {
    return count;
  }
}
