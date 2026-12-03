package pro.malygin.logdenser.merger;

import pro.malygin.logdenser.result.FullResult;
import pro.malygin.logdenser.result.MultipleOptions;
import pro.malygin.logdenser.result.ResultPart;
import pro.malygin.logdenser.result.SameResults;
import pro.malygin.logdenser.result.StaticPart;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;

/**
 * Merges multiple condensed results saving all available options.
 * Results are merged only if they have the same number of parts, equal static parts at the same positions
 * and options at the same positions.
 * <p>
 * Example: given the following list of results:
 * <pre>
 * "Lorem &lt;ipsum|ipsu|ipsumm&gt; {3}"
 * "Lorem &lt;ip|ipsum&gt; {2}"
 * "Lorem sit {4}"
 * </pre>
 * will be merged to
 * <pre>
 * "Lorem &lt;ipsum|ipsu|ipsumm|ip&gt; {5}"
 * "Lorem sit {4}"
 * </pre>
 */
public class ResultMerger {

    private static final MultipleOptions ANY_OPTIONS = new MultipleOptions(List.of());

    /**
     * Merges multiple condensed results.
     *
     * @param sameResults Input results, may or may not contain unique result templates.
     * @return Merged results.
     */
    public @NotNull List<@NotNull SameResults> merge(@NotNull Collection<@NotNull SameResults> sameResults) {
        Map<FullResult, List<SameResults>> groups = new LinkedHashMap<>();
        for (SameResults sameResult : sameResults) {
            groups.computeIfAbsent(mergeKey(sameResult.fullResult()), key -> new ArrayList<>()).add(sameResult);
        }

        List<SameResults> list = new ArrayList<>();
        for (List<SameResults> results : groups.values()) {
            var first = results.get(0);
            var multipleOptions = multipleOptions(first);
            int totalCount = first.count();
            for (int i = 1; i < results.size(); i++) {
                addOptions(results.get(i), multipleOptions);
                totalCount += results.get(i).count();
            }
            list.add(new SameResults(fromOptions(first.fullResult(), multipleOptions), totalCount));
        }
        return list;
    }

    /**
     * Builds the key that decides which results are merged: the result with every options position replaced by
     * the same marker. Keys of two results are equal only if the results have the same number of parts,
     * equal static parts at the same positions and options at the same positions.
     */
    private FullResult mergeKey(FullResult fullResult) {
        return new FullResult(fullResult.parts().stream()
                .map(part -> part instanceof StaticPart ? part : ANY_OPTIONS)
                .toList());
    }

    private Map<Integer, Collection<String>> multipleOptions(SameResults sameResults) {
        Map<Integer, Collection<String>> result = new HashMap<>();
        List<? extends ResultPart> parts = sameResults.fullResult().parts();
        for (int i = 0; i < parts.size(); i++) {
            ResultPart part = parts.get(i);
            if (part instanceof MultipleOptions multipleOptions) {
                result.put(i, new LinkedHashSet<>(multipleOptions.options()));
            }
        }
        return result;
    }

    private void addOptions(SameResults sameResults, Map<Integer, Collection<String>> options) {
        List<? extends ResultPart> parts = sameResults.fullResult().parts();
        for (int i = 0; i < parts.size(); i++) {
            ResultPart part = parts.get(i);
            if (part instanceof MultipleOptions multipleOptions) {
                options.computeIfPresent(i, (index, existingOptions) -> {
                    existingOptions.addAll(multipleOptions.options());
                    return existingOptions;
                });
            }
        }
    }

    private FullResult fromOptions(FullResult staticSource, Map<Integer, Collection<String>> options) {
        List<? extends ResultPart> parts = staticSource.parts();
        List<ResultPart> result = new ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++) {
            ResultPart part = parts.get(i);
            if (part instanceof StaticPart staticPart) {
                result.add(staticPart);
            } else {
                result.add(new MultipleOptions(new ArrayList<>(options.getOrDefault(i, emptyList()))));
            }
        }
        return new FullResult(result);
    }
}
