package pro.malygin.logdenser.tokenizer;

import pro.malygin.logdenser.token.EnclosedWords;
import pro.malygin.logdenser.token.Token;
import pro.malygin.logdenser.token.TokenString;
import pro.malygin.logdenser.token.Word;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import static java.lang.Character.isWhitespace;
import static java.util.Collections.emptyList;
import static java.util.Map.copyOf;

/**
 * Tokenizes a string to a combination of Word and EnclosedWords tokens dropping all whitespaces between tokens.
 * The enclosing mapping decides which parts of the string should be extracted as separate tokens.
 * Only one level of enclosing is supported.
 * <p>
 * Example: let's use two enclosing mapping: {@code '[' => ']'} and {@code '(' => ')'}
 * then the following string
 * <pre>"[INFO] Call (Call@1234 details=[1, 2, 3]) finished successfully in  (32 ms)"</pre>
 * will be tokenized as
 * <pre>"[INFO]", "Call", "(Call@1234 details=[1, 2, 3])", "finished", "successfully", "in", "(32 ms)"</pre>
 * Notice how the third token, {@code "(Call@1234 details=[1, 2, 3])"}, contains symbols [ and ],
 * but token boundaries are defined by ( and ) because the opening parenthesis was the first matching enclosing.
 * <p>
 * An opening character without a matching closing character, such as the bracket in {@code "array [1, 2"},
 * is an ordinary character of its word, the same as a closing character without an opening one:
 * <pre>"array", "[1,", "2"</pre>
 */
public class SingleLevelTokenizer implements Tokenizer {

    private final Map<Character, Character> enclosingMapping;

    /**
     * Constructs a tokenizer with the specified enclosing mapping.
     * The mapping is copied, so later changes to it don't affect the tokenizer.
     *
     * @param enclosingMapping opening characters mapped to their closing characters
     * @throws IllegalArgumentException if the mapping is empty or maps a character to itself
     * @throws NullPointerException     if the mapping contains a null key or value
     */
    public SingleLevelTokenizer(@NotNull Map<Character, Character> enclosingMapping) {
        var mapping = copyOf(enclosingMapping);
        if (mapping.isEmpty()) {
            throw new IllegalArgumentException("Enclosing mapping should not be empty.");
        }
        for (Entry<Character, Character> entry : mapping.entrySet()) {
            if (entry.getKey().equals(entry.getValue())) {
                throw new IllegalArgumentException("Illegal mapping: " + entry + ". Key and value should not be equal");
            }
        }
        this.enclosingMapping = mapping;
    }

    @Override
    public @NotNull TokenString tokenize(@NotNull String s) {
        if (s.isEmpty()) {
            return new TokenString(emptyList());
        }

        char[] charArray = s.toCharArray();
        var result = new ArrayList<Token>();
        // closing positions for the rest of the string, computed once an opening without a closing is found
        int[] closings = null;
        int wordStart = 0;
        int i = 0;
        while (i < charArray.length) {
            char c = charArray[i];
            if (isWhitespace(c)) {
                addWord(result, charArray, wordStart, i);
                i++;
                wordStart = i;
                continue;
            }
            Character closing = enclosingMapping.get(c);
            if (closing != null) {
                int end;
                if (closings != null) {
                    end = closings[i];
                } else {
                    end = findClosing(charArray, i, c, closing);
                    if (end < 0) {
                        closings = findAllClosings(charArray, i);
                    }
                }
                if (end >= 0) {
                    // save previous characters as a Word, then everything up to the closing as one token
                    addWord(result, charArray, wordStart, i);
                    result.add(tokenizeEnclosed(charArray, i + 1, end, c, closing));
                    i = end + 1;
                    wordStart = i;
                    continue;
                }
                // an opening without a closing is an ordinary character of the current word
            }
            i++;
        }
        addWord(result, charArray, wordStart, charArray.length);

        return new TokenString(result);
    }

    /**
     * Returns the position of the closing character that matches the opening at {@code start}, or -1 if there is none.
     * Only the characters of this pair are counted, so other pairs inside the enclosure are ignored.
     */
    private static int findClosing(char[] chars, int start, char opening, char closing) {
        int depth = 0;
        for (int i = start; i < chars.length; i++) {
            if (chars[i] == opening) {
                depth++;
            } else if (chars[i] == closing && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Matches every opening at or after {@code from} the way {@link #findClosing} does, in a single pass.
     * The result holds the matching closing position at each opening position, or -1 for an opening that is never
     * closed.
     */
    private int[] findAllClosings(char[] chars, int from) {
        int[] closings = new int[chars.length];
        Arrays.fill(closings, -1);
        var unclosed = new HashMap<Character, Deque<Integer>>();
        for (int i = from; i < chars.length; i++) {
            char c = chars[i];
            for (var pair : enclosingMapping.entrySet()) {
                if (c == pair.getKey()) {
                    unclosed.computeIfAbsent(c, key -> new ArrayDeque<>()).push(i);
                } else if (c == pair.getValue()) {
                    var openings = unclosed.get(pair.getKey());
                    if (openings != null && !openings.isEmpty()) {
                        closings[openings.pop()] = i;
                    }
                }
            }
        }
        return closings;
    }

    private static void addWord(List<Token> tokens, char[] chars, int from, int to) {
        if (from < to) {
            tokens.add(new Word(String.valueOf(chars, from, to - from)));
        }
    }

    private EnclosedWords tokenizeEnclosed(char[] chars, int from, int to, char opening, char closing) {
        return new EnclosedWords(tokenizeWords(chars, from, to), opening, closing);
    }

    private List<Word> tokenizeWords(char[] chars, int from, int to) {
        var words = new ArrayList<Word>();
        int wordStart = from;
        for (int i = from; i <= to; i++) {
            if (i == to || isWhitespace(chars[i])) {
                if (i > wordStart) {
                    words.add(new Word(String.valueOf(chars, wordStart, i - wordStart)));
                }
                wordStart = i + 1;
            }
        }
        return words;
    }
}
