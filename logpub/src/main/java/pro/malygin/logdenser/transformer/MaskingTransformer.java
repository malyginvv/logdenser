package pro.malygin.logdenser.transformer;

import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces every match of the given regular expressions with {@value #PLACEHOLDER}, applying the expressions in order.
 * <p>
 * This is the preprocessing step Loghub-2.0 gives every parser: each dataset in its benchmark settings lists
 * expressions for values that are always variable, such as IP addresses. Masking them before tokenization keeps
 * tokens like {@code [client 222.166.160.184]} identical across lines.
 */
public class MaskingTransformer implements UnaryOperator<String> {

    /**
     * The variable placeholder used in Loghub templates.
     */
    public static final String PLACEHOLDER = "<*>";

    private static final String REPLACEMENT = Matcher.quoteReplacement(PLACEHOLDER);

    private final List<Pattern> patterns;

    /**
     * Constructs a transformer that masks matches of the given regular expressions.
     *
     * @param regexes Regular expressions in {@link Pattern} syntax, applied in the given order.
     */
    public MaskingTransformer(@NotNull String... regexes) {
        this.patterns = Arrays.stream(regexes).map(Pattern::compile).toList();
    }

    @Override
    public @NotNull String apply(@NotNull String s) {
        for (Pattern pattern : patterns) {
            s = pattern.matcher(s).replaceAll(REPLACEMENT);
        }
        return s;
    }
}
