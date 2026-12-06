package pro.malygin.logdenser.condenser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pro.malygin.logdenser.distance.HammingDistanceCalculator;
import pro.malygin.logdenser.input.FileInputProcessor;
import pro.malygin.logdenser.mvv.filter.WhitespaceQuotFilter;
import pro.malygin.logdenser.mvv.transformer.FirstWordsCutter;
import pro.malygin.logdenser.processor.LineProcessor;
import pro.malygin.logdenser.result.SameResults;
import pro.malygin.logdenser.tokenizer.SingleLevelTokenizer;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static java.nio.file.Files.readAllLines;
import static java.util.function.UnaryOperator.identity;
import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static pro.malygin.logdenser.test.ResourceUtil.fromResource;

class FileLogCondenserTest {

    private LogCondenser<File> logCondenser;

    @BeforeEach
    void setUp() {
        logCondenser = buildCondenser(2);
    }

    // The *.expected.txt files hold the full rendered output, one result per line, so any change in the output
    // fails these tests. When the output changes on purpose, update the expected file.

    @Test
    void should_condense_maven_log() throws IOException {
        var results = logCondenser.condense(fromResource("maven.compile.log.txt"));

        assertEquals(expected("maven.compile.log.expected.txt"), rendered(results));
    }

    @Test
    void should_condense_build_log() throws IOException {
        logCondenser = buildCondenser(0);

        var results = logCondenser.condense(fromResource("spring-core-test.log.txt"));

        assertEquals(expected("spring-core-test.log.expected.txt"), rendered(results));
    }

    // compared as one string, so a failure shows a diff of the whole output
    private static String expected(String resource) throws IOException {
        return String.join("\n", readAllLines(fromResource(resource).toPath()));
    }

    private static String rendered(List<SameResults> results) {
        return results.stream().map(SameResults::toString).collect(joining("\n"));
    }

    private LogCondenser<File> buildCondenser(int firstWordsToCut) {
        return new LogCondenser<>(
                new FileInputProcessor(),
                new WhitespaceQuotFilter(),
                new LineProcessor(
                        firstWordsToCut == 0 ? identity() : new FirstWordsCutter(firstWordsToCut),
                        new SingleLevelTokenizer(Map.of('[', ']', '(', ')'))
                ),
                new SameLengthTokenCondenser(
                        new HammingDistanceCalculator(),
                        (left, right, editDistance) -> left.firstToken().equals(right.firstToken()) && editDistance.distance() <= 2
                )
        );
    }
}
