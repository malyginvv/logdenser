package pro.malygin.logdenser.transformer;

import org.jetbrains.annotations.NotNull;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * Extracts the message content from an Apache error log line by dropping its {@code [time] [level]} header.
 * <p>
 * Follows the Loghub-2.0 log format for Apache, {@code \[<Time>\] \[<Level>\] <Content>}: the line is stripped of
 * surrounding whitespace, then the first two bracketed fields and the whitespace after each of them are removed.
 * For example,
 * <pre>[Sun Dec 04 04:47:44 2005] [notice] workerEnv.init() ok /etc/httpd/conf/workers2.properties</pre>
 * becomes
 * <pre>workerEnv.init() ok /etc/httpd/conf/workers2.properties</pre>
 * A line without such a header (Loghub skips these lines) is returned stripped but otherwise unchanged.
 */
public class ApacheLogTransformer implements UnaryOperator<String> {

    private static final Pattern LOG_FORMAT = Pattern.compile("\\[(?<time>.*?)\\]\\s+\\[(?<level>.*?)\\]\\s+(?<content>.*)");

    @Override
    public @NotNull String apply(@NotNull String line) {
        var stripped = line.strip();
        var matcher = LOG_FORMAT.matcher(stripped);
        return matcher.matches() ? matcher.group("content") : stripped;
    }
}
