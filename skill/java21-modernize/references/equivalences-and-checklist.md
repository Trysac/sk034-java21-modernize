# Java 21 Equivalence Checklist (Lite)

## Pre-Change Verification Checklist

- [ ] Confirm target JDK release is `17` or `21` in `pom.xml` or `build.gradle`.
- [ ] Verify candidate POJO has no `@Entity`, `@Table`, `@MappedSuperclass`, or `@Embeddable` annotations (`SK034-R07`).
- [ ] Verify candidate POJO is `final`, has no superclass, and exposes no setter methods (`SK034-R01`).
- [ ] Verify `instanceof` pattern variable does not shadow an existing local variable in scope (`SK034-R02`).
- [ ] Verify `switch` statement has no intentional fall-through between non-empty cases (`SK034-R03`).
- [ ] Audit `synchronized` blocks for blocking I/O before enabling virtual threads (`SK034-R06`).

## Rule Equivalences

| Rule | Legacy Pattern | Java 21+ Equivalent | Safety |
|---|---|---|---|
| `SK034-R01` | `final class` with `private final` fields + getters | `public record Name(...) {}` | `safe` |
| `SK034-R02` | `if (x instanceof T) { T v = (T) x; }` | `if (x instanceof T v) { ... }` | `safe` |
| `SK034-R03` | `switch (k) { case A: r = 1; break; }` | `switch (k) { case A -> 1; ... }` | `safe` |
| `SK034-R04` | `abstract class` with only `final` subclasses | `sealed class Base permits ...` | `review` |
| `SK034-R05` | `Executors.newFixedThreadPool(n)` with blocking I/O | `Executors.newVirtualThreadPerTaskExecutor()` | `review` |
| `SK034-R06` | `synchronized` block around socket/HTTP/JDBC I/O | `ReentrantLock` around blocking I/O | `unsafe` |
| `SK034-R07` | `@Entity` or mutable bean converted to `record` | Keep as class or separate DTO `record` | `unsafe` |
| `SK034-R08` | `"line1\n" + "line2\n"` | `""" ... """` text block | `safe` |
