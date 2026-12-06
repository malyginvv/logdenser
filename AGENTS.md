# AGENTS.md

Guidance for AI coding agents working in this repository.

## What this project is

**LogDenser** is a small, dependency-free Java 17 library that groups similar strings (typically log lines) into
templates. Lines produced by the same logging statement with different parameters collapse into one result such as

```
MockWebServer <[51213]|[51217]> received request: <HEAD|GET> /resource HTTP/1.1 {5}
```

`<a|b>` is a position with multiple observed values and `{N}` is how many input lines matched. By design, the result
does not keep which combinations of values actually occurred.

The published artifact is `pro.malygin.logdenser:logdenser-core` (see `version` in the root `build.gradle`, currently
`0.2.1`). `README.md` is the user-facing documentation. Keep it in step with public API changes and version bumps.

## Build and test

Gradle 8.4 wrapper, Java 17 toolchain (the build sets `languageVersion = 17`; a newer JDK can run Gradle).

```bash
./gradlew build                              # compile everything and run all tests
./gradlew test                               # all tests (core + integration-test)
./gradlew :core:test                         # unit tests only
./gradlew :core:test --tests 'pro.malygin.logdenser.condenser.SameLengthTokenCondenserTest'
./gradlew jacocoTestReport                   # core coverage report -> core/build/reports/jacoco/test/html
./gradlew jacocoTestCoverageVerification     # coverage gate CI enforces (see below)
./gradlew :benchmark:jmh                     # JMH benchmarks, about 7 minutes; results -> benchmark/build/results/jmh/results.txt
./gradlew :benchmark:jmh -PjmhIncludes=DefaultCondenserBenchmark   # only benchmarks matching the regex
./gradlew :benchmark:jmh -PlogFile=<path>    # another log for DefaultCondenserBenchmark (relative to the repo root)
```

For quick runs with other JMH options, build the jar with `./gradlew :benchmark:jmhJar` and run it from the repo root,
e.g. `java -jar benchmark/build/libs/benchmark-<version>-jmh.jar -wi 0 -i 1 -r 1s TokenCondenserBenchmark`.

CI (`.circleci/config.yml`, image `cimg/openjdk:17.0.9`) runs `build -x test`, then `test`, `jacocoTestReport`,
the Codecov upload and `jacocoTestCoverageVerification`. Before you finish a change, run
`./gradlew test jacocoTestCoverageVerification`.

**Coverage gate (core only):** every class in `pro.malygin.logdenser.*` must have at least **90% line** and
**80% branch** coverage. The `input` package is excluded. Any new class in `core` needs its own tests, or CI fails.

## Modules

| Module             | Purpose                                                                                                                                          |
|--------------------|--------------------------------------------------------------------------------------------------------------------------------------------------|
| `core`             | The library. The only published module (`maven-publish` + `signing`, javadoc/sources jars). Has `testFixtures`.                                 |
| `integration-test` | End-to-end tests of `LogCondenser<File>` against real logs in `src/test/resources`, compared with the full rendered output in `*.expected.txt`. Its `main` holds example filters/transformers (package `...mvv`). |
| `benchmark`        | JMH benchmarks (`me.champeau.jmh` plugin). `TokenCondenserBenchmark` condenses generated template-based input. `DefaultCondenserBenchmark` condenses a real log (default: Loghub Apache_2k from `../loghub-2.0`). `results-baseline.txt` is the reference run; older `results-*.txt` keep earlier runs. |
| `logpub`           | Runs LogDenser on [Loghub-2.0](https://github.com/logpai/loghub-2.0) datasets (local checkout `../loghub-2.0`) and writes `EventId,EventTemplate,Occurrences` CSV. |

Shared configuration is in the root `build.gradle`. All subprojects get `org.jetbrains:annotations` and Mockito, and
JUnit is added per module. Dependency versions are in `gradle.properties`.

## Architecture (core)

Base package `pro.malygin.logdenser`. The processing pipeline:

```
input ──filter──> LineProcessor (transform + tokenize) ──> drop empty ──> group by token count ──> TokenCondenser ──> List<SameResults>
```

| Package       | Key types                                                                                     | Role                                                                                                                                                                  |
|---------------|-----------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `condenser`   | `DefaultCondenser`, `LogCondenser<T>`, `TokenCondenser`, `SameLengthTokenCondenser`, `CondensingMatcher` | Entry points and the clustering algorithm. `DefaultCondenser` (takes `Collection<String>`) is the recommended API. `LogCondenser<T>` does the same with an `InputProcessor<T>`. |
| `input`       | `InputProcessor<T>`, `FileInputProcessor`                                                     | Turn an arbitrary source into a `Stream<String>`.                                                                                                                     |
| `processor`   | `LineProcessor`                                                                               | Applies a `UnaryOperator<String>` transformer, then a `Tokenizer`.                                                                                                    |
| `transformer` | `CompositeTransformer`                                                                        | Chains several `UnaryOperator<String>` transformers.                                                                                                                  |
| `tokenizer`   | `Tokenizer`, `SingleLevelTokenizer`                                                           | Splits on whitespace. Text between configured opening/closing chars (one nesting level) becomes a single `EnclosedWords` token.                                       |
| `token`       | `Token`, `Word`, `EnclosedWords`, `TokenString`                                               | Token model. Equality and comparison use `content()`.                                                                                                                 |
| `distance`    | `EditDistanceCalculator`, `HammingDistanceCalculator`, `EditDistance`, `Edit`, `EditType`     | Position-wise token distance. Extra tokens count as `DELETION`/`INSERTION`.                                                                                           |
| `result`      | `SameResults`, `FullResult`, `ResultPart`, `StaticPart`, `MultipleOptions`                    | Output model. `toString()` renders the `a <b\|c> d {N}` format.                                                                                                       |
| `merger`      | `ResultMerger`                                                                                | Merges `SameResults` with the same parts (equal static parts, options at the same positions), joining options and adding counts.                                     |

### How the algorithm behaves

- Only token strings with the **same token count** are compared. Lines of different lengths never merge.
- `SameLengthTokenCondenser` is a greedy single pass: it takes the first remaining string as the pivot and sends every
  string that the `CondensingMatcher` accepts against the pivot into its group. It repeats on the rest. Results
  therefore **depend on input order**, and the worst case is O(n²).
- Positions with a `SUBSTITUTION` edit against the pivot become `MultipleOptions`. Option order is first-seen order
  (`LinkedHashSet`). All other positions take the pivot's token as a `StaticPart`.
- `CondensingMatcher` is the user-supplied heuristic `(left, right, editDistance) -> boolean`. The
  `SameLengthTokenCondenser(calc, int maxDistance)` constructor uses `distance <= maxDistance`. The README examples use
  `<`.
- `DefaultCondenser` uses `SingleLevelTokenizer` with `[ ]`, `( )`, `{ }` and the Hamming calculator.
- Logging goes through `System.Logger` only. Do not add logging frameworks or other runtime dependencies to `core`.

## Code conventions

- Java 17 features: records for value types (`TokenString`, `EditDistance`, `SameResults`, …), `var`, pattern-matching
  `instanceof`, `Stream.toList()`.
- Annotate public API with `org.jetbrains.annotations.@NotNull`, including type-use positions such as
  `List<@NotNull SameResults>`.
- Public types and methods get Javadoc. The `javadoc` task runs with `html5` and is part of publishing, so keep it valid
  (escape `<`/`>` as `&lt;`/`&gt;` in prose).
- Prefer small interfaces with one default implementation. Extension points are plain functional types
  (`Predicate<String>` filters, `UnaryOperator<String>` transformers, `CondensingMatcher`).
- Packages follow the area names above. Tests mirror the main package of the class they test.
- Always use static imports, e.g. import `import static java.util.stream.Collectors.groupingBy;` 
  and use `.collect(groupingBy(TokenString::size))` instead of `Collectors.collect(groupingBy(TokenString::size))`

### Tests

- JUnit 5 (`junit-jupiter`) plus Mockito with the BDD style: `mock()` with type inference, `given(...).willReturn(...)`.
- Test classes and methods are package-private. Method names use `should_snake_case_description`.
- Build fixtures with the builders in `core/src/testFixtures` rather than by hand: `TokenStringBuilder`,
  `FullResultBuilder`, `EditDistanceBuilder`, and `ResourceUtil.fromResource(...)` for classpath files.
  `integration-test` uses them through `testFixtures(project(":core"))`.
- Compare result lists with `assertIterableEquals`. Assert `toString()` output when the rendered format matters.

## Gotchas and current state

- **Line endings:** the working copy uses CRLF and `core.autocrlf=input` stores LF in git. Leave the existing
  line endings of files you edit unchanged, and avoid whitespace-only diffs.
- **`logpub` is unfinished:** only Apache is wired up. `TemplateExtractor <log file> <templates csv>` uses the
  per-dataset transformer from `Transformers` (header stripping plus the masking regexes that Loghub's benchmark
  settings give every parser). `Transformers.java` also contains unrelated scratch methods (`minimumOperations*`).
  It is the user's work in progress, so don't "clean it up" unless asked. Loghub scores per-line
  `<log>_structured.csv` files, not the templates CSV this module writes, and `../loghub-2.0/full_dataset/` is
  empty until the full datasets are downloaded from Zenodo.
- **Benchmarks:** `TokenCondenserBenchmark` input comes from `TokenStringGenerator.generateFromTemplates` with a fixed
  seed, and `setUp` fails if the condenser doesn't find exactly `templates` groups, so a fast but wrong change can't
  pass for an improvement. Comparisons grow with input size × templates, which is why the 1000-template case dominates
  the run. `results-long-strings.txt`, `results-words.txt` and `results-sorting.txt` come from an old generator that
  produced a single distinct string: they measure only identical input, so don't compare them with newer runs.
  The `sorted` benchmark is disabled on purpose (it lost to `unsorted`). It also sorts the shared input in place.
- **Expected outputs:** when a change alters the condensed output on purpose, update the `*.expected.txt` files in
  `integration-test/src/test/resources` and check the diff makes sense.
- **Group order:** `DefaultCondenser`/`LogCondenser` collect with `groupingBy(TokenString::size)` (a `HashMap`). The
  order of groups across sizes is therefore a HashMap side effect, and some tests rely on it.
- `FullResult.template()` joins static parts with no separator, so different results can share a template. Don't use
  it as a key. `ResultMerger` compares parts position by position instead.
- `DefaultCondenser.condense` and `LogCondenser.condense` repeat the same pipeline. Change both together.
- Large untracked sample logs in the repo root (such as `maven.package.log`) are local data. Don't commit them, and
  don't read them whole.
- `.idea/`, `.gradle/` and `build/` directories are gitignored.
