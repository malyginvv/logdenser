package pro.malygin.logdenser.transformer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaskingTransformerTest {

    @Test
    void should_mask_all_matches() {
        var transformer = new MaskingTransformer("(\\d+\\.){3}\\d+");

        var result = transformer.apply("[client 222.166.160.184] forwarded to 10.0.0.1 by 1.2.3");

        assertEquals("[client <*>] forwarded to <*> by 1.2.3", result);
    }

    @Test
    void should_apply_expressions_in_order() {
        var transformer = new MaskingTransformer("blk_-?\\d+", "\\d+");

        var result = transformer.apply("Deleting block blk_-1608999687919862906 file 12");

        assertEquals("Deleting block <*> file <*>", result);
    }

    @Test
    void should_keep_string_without_expressions() {
        var transformer = new MaskingTransformer();

        assertEquals("mod_jk child init 1 -2", transformer.apply("mod_jk child init 1 -2"));
    }
}
