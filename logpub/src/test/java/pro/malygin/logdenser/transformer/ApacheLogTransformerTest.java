package pro.malygin.logdenser.transformer;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ApacheLogTransformerTest {

    private final ApacheLogTransformer transformer = new ApacheLogTransformer();

    static Stream<Arguments> lines() {
        return Stream.of(
                arguments(
                        "[Sun Dec 04 04:47:44 2005] [notice] workerEnv.init() ok /etc/httpd/conf/workers2.properties",
                        "workerEnv.init() ok /etc/httpd/conf/workers2.properties"
                ),
                arguments(
                        "[Sun Dec 04 05:15:09 2005] [error] [client 222.166.160.184] Directory index forbidden by rule: /var/www/html/",
                        "[client 222.166.160.184] Directory index forbidden by rule: /var/www/html/"
                ),
                arguments(
                        "[Sun Dec 04 17:43:08 2005] [error] jk2_init() Can't find child 1566 in scoreboard",
                        "jk2_init() Can't find child 1566 in scoreboard"
                ),
                arguments(
                        "[Sun Dec 04 17:43:12 2005] [error] mod_jk child init 1 -2",
                        "mod_jk child init 1 -2"
                )
        );
    }

    @ParameterizedTest
    @MethodSource("lines")
    void should_extract_content(String line, String content) {
        assertEquals(content, transformer.apply(line));
    }

    @ParameterizedTest
    @MethodSource("lines")
    void should_extract_content_ignoring_surrounding_whitespace(String line, String content) {
        assertEquals(content, transformer.apply("  " + line + " \t"));
    }

    @ParameterizedTest
    @MethodSource("lines")
    void should_extract_content_after_repeated_whitespace(String line, String content) {
        var spaced = line.replaceFirst("] \\[", "]  \t[").replaceFirst("(\\[[a-z]+]) ", "$1   ");

        assertEquals(content, transformer.apply(spaced));
    }

    @ParameterizedTest
    @MethodSource("lines")
    void should_keep_whitespace_inside_content(String line, String content) {
        var spacedContent = content.replace(" ", "  ");

        assertEquals(spacedContent, transformer.apply(line.replace(content, spacedContent)));
    }

    static Stream<Arguments> linesWithoutHeader() {
        return Stream.of(
                arguments("", ""),
                arguments("   ", ""),
                arguments("mod_jk child init 1 -2", "mod_jk child init 1 -2"),
                arguments(" [Sun Dec 04 17:43:12 2005] mod_jk child init 1 -2", "[Sun Dec 04 17:43:12 2005] mod_jk child init 1 -2"),
                arguments("[Sun Dec 04 17:43:12 2005] [error]", "[Sun Dec 04 17:43:12 2005] [error]"),
                arguments("[Sun Dec 04 17:43:12 2005][error] mod_jk child init 1 -2", "[Sun Dec 04 17:43:12 2005][error] mod_jk child init 1 -2")
        );
    }

    @ParameterizedTest
    @MethodSource("linesWithoutHeader")
    void should_return_stripped_line_when_header_is_missing(String line, String expected) {
        assertEquals(expected, transformer.apply(line));
    }
}
