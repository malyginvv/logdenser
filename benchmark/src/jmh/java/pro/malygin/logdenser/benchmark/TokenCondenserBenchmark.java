package pro.malygin.logdenser.benchmark;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.infra.Blackhole;
import pro.malygin.logdenser.condenser.SameLengthOrderedTokenCondenser;
import pro.malygin.logdenser.condenser.SameLengthTokenCondenser;
import pro.malygin.logdenser.distance.HammingDistanceCalculator;
import pro.malygin.logdenser.token.TokenString;
import pro.malygin.logdenser.token.TokenStringGenerator;

import java.util.List;
import java.util.Random;

import static java.lang.Math.round;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.openjdk.jmh.annotations.Mode.AverageTime;

/**
 * Condenses generated token strings of one length that come from a known number of templates.
 * See {@link TokenStringGenerator#generateFromTemplates} for how the input is built.
 */
@State(Scope.Thread)
@BenchmarkMode(AverageTime)
@OutputTimeUnit(MILLISECONDS)
public class TokenCondenserBenchmark {

    // lines of one template differ only in their parameters, so this is also the distance that groups them
    private static final int VARIABLE_SLOTS = 2;
    private static final long SEED = 42;

    @Param({"20000"})
    public int inputSize;

    // the number of groups to find: the greedy pass makes about inputSize * templates / 2 comparisons
    @Param({"10", "100", "1000"})
    public int templates;

    // the share of distinct token strings in the input; the rest are repeats
    @Param({"0.1", "0.5"})
    public double uniqueRatio;

    @Param({"20"})
    public int wordsInString;

    public List<TokenString> list;
    public SameLengthTokenCondenser tokenCondenser;
    public SameLengthOrderedTokenCondenser orderedTokenCondenser;

    @Setup(Level.Trial)
    public void setUp() {
        int distinct = (int) round(inputSize * uniqueRatio);
        list = new TokenStringGenerator(new Random(SEED))
                .generateFromTemplates(inputSize, distinct, templates, wordsInString, VARIABLE_SLOTS);

        tokenCondenser = new SameLengthTokenCondenser(new HammingDistanceCalculator(), VARIABLE_SLOTS);
        orderedTokenCondenser = new SameLengthOrderedTokenCondenser(new HammingDistanceCalculator(), VARIABLE_SLOTS);

        // a fast but wrong condenser must not pass for an improvement
        int groups = tokenCondenser.condense(list).size();
        if (groups != templates) {
            throw new IllegalStateException("Expected " + templates + " groups, found " + groups);
        }
    }

    @Benchmark
    public void unsorted(Blackhole blackhole) {
        blackhole.consume(tokenCondenser.condense(list));
    }

    // as you can see in results.txt, sorted implementation performs way worse that unsorted; benchmark disabled
    public void sorted(Blackhole blackhole) {
        blackhole.consume(orderedTokenCondenser.condense(list));
    }
}
