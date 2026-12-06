package pro.malygin.logdenser.benchmark;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import pro.malygin.logdenser.condenser.DefaultCondenser;
import pro.malygin.logdenser.result.SameResults;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.isRegularFile;
import static java.nio.file.Files.readAllBytes;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.openjdk.jmh.annotations.Mode.AverageTime;

/**
 * Condenses the lines of a real log with {@link DefaultCondenser}, tokenizing included and reading the file excluded.
 * <p>
 * The default log is Apache_2k from a Loghub-2.0 checkout next to this repository. Pass another one with
 * {@code ./gradlew :benchmark:jmh -PlogFile=<path>}. A relative path is resolved against the root project directory,
 * which the build passes in the {@code logdenser.rootDir} system property (the current directory without it).
 */
@State(Scope.Thread)
@BenchmarkMode(AverageTime)
@OutputTimeUnit(MILLISECONDS)
public class DefaultCondenserBenchmark {

    @Param({"../loghub-2.0/2k_dataset/Apache/Apache_2k.log"})
    public String logFile;

    @Param({"2"})
    public int maxDistance;

    public List<String> lines;
    public DefaultCondenser condenser;

    @Setup(Level.Trial)
    public void setUp() throws IOException {
        var path = Path.of(System.getProperty("logdenser.rootDir", ".")).resolve(logFile);
        if (!isRegularFile(path)) {
            throw new IllegalStateException("Log file not found: " + path + ". Pass another one with -PlogFile=<path>");
        }
        // decoding replaces malformed bytes instead of failing, so logs that aren't valid UTF-8 work too
        lines = new String(readAllBytes(path), UTF_8).lines().toList();
        condenser = new DefaultCondenser((left, right, editDistance) -> editDistance.distance() <= maxDistance);
    }

    @Benchmark
    public List<SameResults> condense() {
        return condenser.condense(lines);
    }
}
