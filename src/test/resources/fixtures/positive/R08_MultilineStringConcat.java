package fixtures.positive;

public final class R08_MultilineStringConcat {
  public String sqlQuery() {
    return "SELECT id, name\n"
        + "FROM accounts\n"
        + "WHERE active = 1\n";
  }
}
