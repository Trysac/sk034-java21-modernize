package fixtures.negative;

public sealed interface R04_AlreadySealed permits R04_AlreadySealed.Leaf {
  record Leaf(String name) implements R04_AlreadySealed {}
}
