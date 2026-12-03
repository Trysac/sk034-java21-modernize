package fixtures.positive;

@interface Entity {}

@Entity
public class R07_JpaEntity {
  private String id;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }
}
