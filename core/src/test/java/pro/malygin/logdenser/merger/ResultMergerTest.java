package pro.malygin.logdenser.merger;

import pro.malygin.logdenser.result.FullResultBuilder;
import pro.malygin.logdenser.result.SameResults;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

class ResultMergerTest {

    private ResultMerger resultMerger;

    @BeforeEach
    void setUp() {
        resultMerger = new ResultMerger();
    }

    @Test
    void should_merge_results() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").build(), 2),
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").build(), 3),
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsumm").build(), 4),
                new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsum").build(), 3),
                new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsumm").build(), 3),
                new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsum").build(), 1)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(
                List.of(
                        new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu", "ipsumm").build(), 9),
                        new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsum").build(), 4),
                        new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsumm").build(), 3)
                ),
                merged);
    }

    @Test
    void should_merge_unique_results() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").addStatic("dolor").build(), 2),
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").addStatic("dolo").build(), 3),
                new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsumm").addStatic("dol").build(), 4),
                new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsum").build(), 3),
                new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsumm").build(), 3)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(
                List.of(
                        new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").addStatic("dolor").build(), 2),
                        new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsu").addStatic("dolo").build(), 3),
                        new SameResults(new FullResultBuilder().addStatics("Lorem").addOptions("ipsum", "ipsumm").addStatic("dol").build(), 4),
                        new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsum").build(), 3),
                        new SameResults(new FullResultBuilder().addStatics("Lorem", "ipsumm").build(), 3)
                ),
                merged);
    }

    @Test
    void should_merge_empty_results() {
        List<SameResults> input = emptyList();

        var merged = resultMerger.merge(input);

        assertIterableEquals(List.of(), merged);
    }

    @Test
    void should_not_merge_results_with_different_number_of_parts() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatics("Error:", "abc").build(), 5),
                new SameResults(new FullResultBuilder().addStatic("Error:abc").build(), 3)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(input, merged);
    }

    @Test
    void should_not_merge_results_with_same_text_split_into_different_parts() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatics("user", "name=bob").build(), 2),
                new SameResults(new FullResultBuilder().addStatics("username=", "bob").build(), 3)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(input, merged);
    }

    @Test
    void should_not_merge_results_with_options_at_different_positions() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatic("ab").addOptions("x", "y").build(), 2),
                new SameResults(new FullResultBuilder().addStatics("a", "b").addOptions("z").build(), 3)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(input, merged);
    }

    @Test
    void should_not_merge_options_with_static_part_that_looks_like_placeholder() {
        var input = List.of(
                new SameResults(new FullResultBuilder().addStatic("price:").addOptions("1", "2").addStatic("USD").build(), 2),
                new SameResults(new FullResultBuilder().addStatics("price:", "$0", "USD").build(), 7)
        );

        var merged = resultMerger.merge(input);

        assertIterableEquals(input, merged);
    }
}