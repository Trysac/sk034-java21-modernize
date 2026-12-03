# Modernization Rules Catalog

Every finding emitted by `java21-modernize` carries a rule identifier (`SK034-R01` through `SK034-R08`) and a mandatory safety classification (`safety: safe|review|unsafe`).

## SK034-R01 — Immutable POJO Convertible to Record

- **Minimum Target**: Java 16 (`--target 17` or `--target 21`)
- **Safety**: `safe`
- **What**: Detects `final` classes with only `private final` instance fields, standard getters/constructors, and no inheritance or mutable state.
- **Why**: Java `record` declarations eliminate boilerplate constructors, accessors, `equals`, `hashCode`, and `toString` while guaranteeing shallow immutability.
- **Fix**: Replace the `final class` and its boilerplate members with a concise `record` header.
- **Heuristic caveat**: Reflection callers expecting `getXxx()` JavaBeans naming instead of `xxx()` component accessors must be updated.

## SK034-R02 — `instanceof` + Cast Convertible to Pattern Matching

- **Minimum Target**: Java 16 (`--target 17` or `--target 21`)
- **Safety**: `safe`
- **What**: Detects `if (x instanceof Type)` checks followed immediately by an explicit `(Type) x` cast inside the conditional branch.
- **Why**: Pattern matching for `instanceof` (`if (x instanceof Type t)`) removes redundant casts and prevents accidental `ClassCastException` mistakes.
- **Fix**: Bind a pattern variable directly in the `instanceof` expression and remove the redundant cast line.
- **Heuristic caveat**: Only applies when the tested expression is a stable local variable or parameter.

## SK034-R03 — `switch` Statement with `break` Convertible to Switch Expression

- **Minimum Target**: Java 14 (`--target 17` or `--target 21`)
- **Safety**: `safe`
- **What**: Detects classic colon-delimited `switch` blocks with `case ...:` and `break;` statements.
- **Why**: Arrow-form `switch` expressions (`case X -> ...`) eliminate accidental fall-through bugs and allow exhaustive expression evaluation.
- **Fix**: Convert `case VALUE:` arms with `break;` to `case VALUE ->` arms.
- **Heuristic caveat**: Intentional fall-through between non-empty `case` labels requires manual review before conversion.

## SK034-R04 — Closed Class Hierarchy Candidate for `sealed`

- **Minimum Target**: Java 17 (`--target 17` or `--target 21`)
- **Safety**: `review`
- **What**: Detects `abstract class` or `interface` declarations that are extended or implemented by a closed set of `final` or `record` subtypes in the scanned source tree.
- **Why**: Declaring the hierarchy `sealed` enables exhaustive pattern `switch` checks without a catch-all `default` branch.
- **Fix**: Add `sealed` and an explicit `permits SubA, SubB` clause to the base type.
- **Heuristic caveat**: Requires review if external modules or test mocks subclass the base type outside the scanned directory.

## SK034-R05 — Fixed Thread Pool with Blocking I/O Candidate for Virtual Threads

- **Minimum Target**: Java 21 (`--target 21`)
- **Safety**: `review`
- **What**: Detects `Executors.newFixedThreadPool(...)` or `Executors.newCachedThreadPool()` in classes that perform blocking network, database, or stream I/O.
- **Why**: Virtual threads (`Executors.newVirtualThreadPerTaskExecutor()`) scale concurrent blocking I/O tasks without pooling scarce OS platform threads.
- **Fix**: Replace the fixed pool with `Executors.newVirtualThreadPerTaskExecutor()` and bound downstream concurrency with a `Semaphore` if rate-limiting was intended.
- **Heuristic caveat**: If the fixed pool size was intentionally throttling a fragile downstream resource, replace the implicit pool limit with an explicit `Semaphore`.

## SK034-R06 — Risk: `synchronized` with Blocking I/O Causes Carrier Thread Pinning

- **Minimum Target**: Java 21 (`--target 21`)
- **Safety**: `unsafe`
- **What**: Detects `synchronized` methods or blocks that perform blocking network, socket, HTTP, JDBC, or stream I/O.
- **Why**: In Java 21, blocking inside a `synchronized` monitor pins the underlying carrier platform thread, degrading virtual-thread scalability and risking deadlocks.
- **Fix**: Replace the `synchronized` monitor with `java.util.concurrent.locks.ReentrantLock` around blocking I/O calls.
- **Heuristic caveat**: Static analysis flags lexical I/O calls inside the `synchronized` block; helper methods called indirectly should also be audited.

## SK034-R07 — Risk: JPA Entity or Mutable/Inherited Class Unsafe as Record

- **Minimum Target**: Java 16 (`--target 17` or `--target 21`)
- **Safety**: `unsafe`
- **What**: Detects classes annotated with `@Entity`, `@Table`, `@MappedSuperclass`, or `@Embeddable`, or data classes using class inheritance (`extends`) or setter-based mutation.
- **Why**: Java `record` types are implicitly `final`, cannot extend classes, lack a no-arg constructor and setters required by JPA/Hibernate proxies, and serialize by canonical constructor.
- **Fix**: Keep the class as a standard class (or map between the JPA `@Entity` class and a separate immutable DTO `record`).
- **Heuristic caveat**: Framework annotations matched by simple name are flagged conservatively to avoid breaking persistence layers.

## SK034-R08 — Multiline String Concatenation Convertible to Text Block

- **Minimum Target**: Java 15 (`--target 17` or `--target 21`)
- **Safety**: `safe`
- **What**: Detects string literals containing explicit `\n` escapes concatenated across multiple lines with `+`.
- **Why**: Java text blocks (`"""..."""`) preserve multiline formatting directly without noisy quote and newline escaping.
- **Fix**: Replace the concatenated string literal lines with a triple-quoted text block.
- **Heuristic caveat**: Verify trailing whitespace and indentation stripping semantics of text blocks.
