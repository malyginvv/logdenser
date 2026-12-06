package pro.malygin.logdenser.token;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static java.util.Collections.shuffle;

public class TokenStringGenerator {

    /**
     * Number of words each template replaces in the shared base string.
     */
    public static final int CHANGES_PER_TEMPLATE = 3;
    private static final int WORD_LENGTH = 8;

    private final Random random;
    private final StringGenerator stringGenerator;

    public TokenStringGenerator(Random random) {
        this.random = random;
        stringGenerator = new StringGenerator(random);
    }

    public TokenStringGenerator() {
        this(new Random());
    }

    public TokenString generateSimpleString(int wordLength, int length) {
        List<Token> tokens = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            tokens.add(new Word(stringGenerator.generateWord(wordLength)));
        }
        return new TokenString(tokens);
    }

    /**
     * Generates token strings that look like the lines of a log written by {@code templates} logging statements.
     * <p>
     * Every template has {@code length} words. Templates share a base string and each one replaces
     * {@link #CHANGES_PER_TEMPLATE} of its words, so two templates are at least that many edits apart.
     * The last {@code variableSlots} words of a template are its parameters, so lines of one template are at most
     * {@code variableSlots} edits apart. There are {@code distinct} different token strings, spread evenly over the
     * templates, and each is repeated about {@code size / distinct} times. Repeats are separate objects, like lines
     * read from a log. The result is shuffled.
     *
     * @param size          number of token strings to generate
     * @param distinct      number of different token strings among them
     * @param templates     number of templates
     * @param length        number of words in every token string
     * @param variableSlots number of parameters in every template
     * @return generated token strings
     */
    public List<TokenString> generateFromTemplates(int size, int distinct, int templates, int length, int variableSlots) {
        if (templates < 1 || templates > distinct || distinct > size) {
            throw new IllegalArgumentException("Need 1 <= templates <= distinct <= size, got "
                    + templates + ", " + distinct + ", " + size);
        }
        int fixedLength = length - variableSlots;
        if (variableSlots < 1 || fixedLength < CHANGES_PER_TEMPLATE) {
            throw new IllegalArgumentException("Need at least one variable slot and "
                    + CHANGES_PER_TEMPLATE + " fixed words, got length " + length + ", variable slots " + variableSlots);
        }

        var base = words(fixedLength);
        var positions = new ArrayList<Integer>(fixedLength);
        for (int i = 0; i < fixedLength; i++) {
            positions.add(i);
        }
        var templateWords = new ArrayList<List<String>>(templates);
        for (int template = 0; template < templates; template++) {
            var words = new ArrayList<>(base);
            shuffle(positions, random);
            for (int position : positions.subList(0, CHANGES_PER_TEMPLATE)) {
                words.set(position, stringGenerator.generateWord(WORD_LENGTH));
            }
            templateWords.add(words);
        }

        var distinctWords = new ArrayList<List<String>>(distinct);
        for (int i = 0; i < distinct; i++) {
            var words = new ArrayList<>(templateWords.get(i % templates));
            // the first parameter makes the string unique within its template
            words.add("p" + i / templates);
            words.addAll(words(variableSlots - 1));
            distinctWords.add(words);
        }

        var tokenStrings = new ArrayList<TokenString>(size);
        for (int i = 0; i < size; i++) {
            tokenStrings.add(toTokenString(distinctWords.get(i % distinct)));
        }
        shuffle(tokenStrings, random);
        return tokenStrings;
    }

    private List<String> words(int count) {
        var words = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) {
            words.add(stringGenerator.generateWord(WORD_LENGTH));
        }
        return words;
    }

    private static TokenString toTokenString(List<String> words) {
        var tokens = new ArrayList<Token>(words.size());
        for (String word : words) {
            // a copy, so equal words are compared by content and not short-cut by identity
            tokens.add(new Word(new String(word.toCharArray())));
        }
        return new TokenString(tokens);
    }
}
