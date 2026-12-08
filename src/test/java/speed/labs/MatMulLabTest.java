package speed.labs;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import speed.Check;
import speed.labs.gemm.Gemm;

class MatMulLabTest {
    /** Sizes that fit no block shape, so every edge path (short rows, padded panels, two passes) runs. */
    @ParameterizedTest
    @ValueSource(ints = {1, 3})
    void everyVariantAtOddSizes(int threads) {
        MatMulLab lab = new MatMulLab("odd", 37, 300, 53);
        lab.setUp(threads);
        for (String variant : lab.variants()) {
            assertTrue(Check.same(lab, variant), variant);
        }
    }

    @Test
    void unknownNamesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Gemm.named("k9x9rep"));
        assertThrows(IllegalArgumentException.class, () -> Gemm.named("k4x6rep-fast"));
    }
}
