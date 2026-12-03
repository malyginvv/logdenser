package pro.malygin.logdenser.transformer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static pro.malygin.logdenser.transformer.Dataset.APACHE;
import static pro.malygin.logdenser.transformer.Transformers.transformer;

class TransformersTest {

    @Test
    void should_extract_and_mask_apache_content() {
        var result = transformer(APACHE).apply(
                "[Sun Dec 04 05:15:09 2005] [error] [client 222.166.160.184] Directory index forbidden by rule: /var/www/html/"
        );

        assertEquals("[client <*>] Directory index forbidden by rule: /var/www/html/", result);
    }
}
