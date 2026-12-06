package pro.malygin.logdenser.tokenizer;

import pro.malygin.logdenser.token.TokenString;
import pro.malygin.logdenser.token.TokenStringBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.ParameterizedTest.INDEX_PLACEHOLDER;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class SingleLevelTokenizerTest {

    private SingleLevelTokenizer tokenizer;

    public static Stream<Arguments> tokenizedStrings() {
        return Stream.of(
                arguments(
                        "Lorem ipsum dolor sit amet, consectetur adipiscing",
                        new TokenStringBuilder()
                                .addWords("Lorem", "ipsum", "dolor", "sit", "amet,", "consectetur", "adipiscing")
                                .build()
                ),
                arguments(
                        "Lorem [ipsum dolor sit] amet, (consectetur adipiscing)",
                        new TokenStringBuilder()
                                .addWord("Lorem").addEnclosedWords('[', ']', "ipsum", "dolor", "sit")
                                .addWord("amet,").addEnclosedWords('(', ')', "consectetur", "adipiscing")
                                .build()
                ),
                arguments(
                        "Lorem[ipsum dolor sit] amet, 100(ms)",
                        new TokenStringBuilder()
                                .addWord("Lorem").addEnclosedWords('[', ']', "ipsum", "dolor", "sit")
                                .addWord("amet,").addWord("100").addEnclosedWords('(', ')', "ms")
                                .build()
                ),
                arguments(
                        "Lorem[ipsum [dolor] sit] amet, (consectetur (adipiscing))",
                        new TokenStringBuilder()
                                .addWord("Lorem").addEnclosedWords('[', ']', "ipsum", "[dolor]", "sit")
                                .addWord("amet,").addEnclosedWords('(', ')', "consectetur", "(adipiscing)")
                                .build()
                ),
                arguments(
                        "[] [[[Lorem]]] ]]]ipsum[[[ dolor ]]]",
                        new TokenStringBuilder()
                                .addEnclosedWords('[', ']')
                                .addEnclosedWords('[', ']', "[[Lorem]]")
                                .addWord("]]]ipsum")
                                .addEnclosedWords('[', ']', "[[", "dolor", "]]")
                                .build()
                ),
                arguments(
                        "Lorem\u00A0ipsum dolor sit\u2007amet, consectetur\u202Fadipiscing",
                        new TokenStringBuilder()
                                .addWords("Lorem\u00A0ipsum", "dolor", "sit\u2007amet,", "consectetur\u202Fadipiscing")
                                .build()
                ),
                arguments(
                        "Lorem [ipsum dolor",
                        new TokenStringBuilder().addWords("Lorem", "[ipsum", "dolor").build()
                ),
                arguments(
                        "Lorem ipsum (",
                        new TokenStringBuilder().addWords("Lorem", "ipsum", "(").build()
                ),
                arguments(
                        "Lorem[ipsum dolor",
                        new TokenStringBuilder().addWords("Lorem[ipsum", "dolor").build()
                ),
                arguments(
                        "(Lorem (ipsum) dolor",
                        new TokenStringBuilder()
                                .addWord("(Lorem").addEnclosedWords('(', ')', "ipsum").addWord("dolor")
                                .build()
                ),
                arguments(
                        "[[Lorem (ipsum dolor) sit",
                        new TokenStringBuilder()
                                .addWord("[[Lorem").addEnclosedWords('(', ')', "ipsum", "dolor").addWord("sit")
                                .build()
                ),
                arguments(
                        "Lorem) (ipsum] [dolor] ] sit [",
                        new TokenStringBuilder()
                                .addWords("Lorem)", "(ipsum]").addEnclosedWords('[', ']', "dolor")
                                .addWords("]", "sit", "[")
                                .build()
                )
        );
    }

    public static Stream<Arguments> emptyStrings() {
        return Stream.of(
                arguments(""),
                arguments("      "),
                arguments(" \n\t\u000B\f\r\u001C\u001D\u001E\u001F  ")
        );
    }

    public static Stream<Arguments> illegalEnclosingMappings() {
        return Stream.of(
                arguments(Map.of()),
                arguments(Map.of(' ', ' ')),
                arguments(Map.of('[', ']', '(', '(')),
                // above the boxed Character cache, so key and value are different objects
                arguments(Map.of('«', '«'))
        );
    }

    @BeforeEach
    void setUp() {
        tokenizer = new SingleLevelTokenizer(Map.of('[', ']', '(', ')'));
    }

    @MethodSource("tokenizedStrings")
    @ParameterizedTest(name = INDEX_PLACEHOLDER)
    void should_tokenise_non_empty_strings(String input, TokenString expected) {
        var tokens = tokenizer.tokenize(input);

        assertEquals(expected, tokens);
    }

    @MethodSource("emptyStrings")
    @ParameterizedTest(name = INDEX_PLACEHOLDER)
    void should_tokenise_empty_strings(String input) {
        var tokens = tokenizer.tokenize(input);

        assertTrue(tokens.isEmpty());
    }

    @MethodSource("illegalEnclosingMappings")
    @ParameterizedTest(name = INDEX_PLACEHOLDER)
    void should_not_create_illegal_tokenizer(Map<Character, Character> enclosingMapping) {
        assertThrows(IllegalArgumentException.class, () -> new SingleLevelTokenizer(enclosingMapping));
    }

    @Test
    void should_not_create_tokenizer_with_null_closing() {
        var enclosingMapping = new HashMap<Character, Character>();
        enclosingMapping.put('[', null);

        assertThrows(NullPointerException.class, () -> new SingleLevelTokenizer(enclosingMapping));
    }

    @Test
    void should_ignore_enclosing_mapping_changes_after_creation() {
        var enclosingMapping = new HashMap<>(Map.of('[', ']'));
        var copyingTokenizer = new SingleLevelTokenizer(enclosingMapping);
        enclosingMapping.put('(', ')');

        var tokens = copyingTokenizer.tokenize("Lorem (ipsum dolor) sit");

        assertEquals(new TokenStringBuilder().addWords("Lorem", "(ipsum", "dolor)", "sit").build(), tokens);
    }
}