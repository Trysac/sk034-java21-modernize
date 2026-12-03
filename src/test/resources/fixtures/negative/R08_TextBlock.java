package fixtures.negative;

public final class R08_TextBlock {
  public String sqlQuery() {
    return """
        SELECT id, name
        FROM accounts
        WHERE active = 1
        """;
  }
}
