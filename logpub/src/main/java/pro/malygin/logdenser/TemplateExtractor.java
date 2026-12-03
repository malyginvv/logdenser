package pro.malygin.logdenser;

import pro.malygin.logdenser.condenser.CondensingMatcher;
import pro.malygin.logdenser.condenser.LogCondenser;
import pro.malygin.logdenser.condenser.SameLengthTokenCondenser;
import pro.malygin.logdenser.distance.HammingDistanceCalculator;
import pro.malygin.logdenser.input.FileInputProcessor;
import pro.malygin.logdenser.processor.LineProcessor;
import pro.malygin.logdenser.result.SameResults;
import pro.malygin.logdenser.tokenizer.SingleLevelTokenizer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static pro.malygin.logdenser.transformer.Dataset.APACHE;
import static pro.malygin.logdenser.transformer.Transformers.transformer;

public class TemplateExtractor {

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Usage: TemplateExtractor <log file> <templates csv>");
            System.err.println("Example: TemplateExtractor loghub-2.0/full_dataset/Apache/Apache_full.log Apache_full.log_templates.csv");
            System.exit(1);
        }
        var transformer = transformer(APACHE);

        CondensingMatcher condensingMatcher = (left, right, editDistance) -> {
            int maxDistance;
            if (left.size() < 4) {
                maxDistance = 1;
            } else if (left.size() < 7) {
                maxDistance = 2;
            } else if (left.size() < 11) {
                maxDistance = 3;
            } else {
                maxDistance = 4;
            }
            return editDistance.distance() <= maxDistance;
        };
        var fileLogCondenser = new LogCondenser<File>(
                new FileInputProcessor(),
                s -> true,
                new LineProcessor(transformer, new SingleLevelTokenizer(Map.of('[', ']', '(', ')', '{', '}'))),
                new SameLengthTokenCondenser(new HammingDistanceCalculator(), condensingMatcher)
        );

        var sameResults = fileLogCondenser.condense(new File(args[0]));
        writeTemplates(sameResults, args[1]);
    }

    private static void writeTemplates(List<SameResults> sameResults, String fileName) {
        try (var printStream = new PrintStream(new FileOutputStream(fileName))) {
            printStream.println("EventId,EventTemplate,Occurrences");
            for (int i = 0; i < sameResults.size(); i++) {
                var results = sameResults.get(i);
                var id = "E" + (i + 1);
                var template = results.fullResult().parts().stream()
                        .map(resultPart -> resultPart.isStatic() ? resultPart.toString() : "<*>")
                        .collect(Collectors.joining(" "));
                var occurrences = results.count();
                printStream.println(id + ',' + template + ',' + occurrences);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
