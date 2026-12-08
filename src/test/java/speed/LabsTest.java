package speed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LabsTest {
    /** Every variant of every lab gives the baseline's result, with 1 and with 4 threads. */
    @TestFactory
    List<DynamicTest> everyVariantGivesTheBaselinesResult() {
        List<DynamicTest> tests = new ArrayList<>();
        for (Supplier<Lab> make : Labs.ALL) {
            Lab lab = make.get();
            for (String variant : lab.variants()) {
                for (int threads : new int[] {1, 4}) {
                    tests.add(DynamicTest.dynamicTest(lab.name() + " " + variant + " " + threads, () -> {
                        lab.setUp(threads);
                        assertTrue(Check.same(lab, variant));
                    }));
                }
            }
        }
        return tests;
    }

    /** The check catches a wrong result: one number changed by 1 part in 1,000. */
    @Test
    void aWrongVariantIsCaught() {
        Lab lab = new Lab() {
            private final float[] result = new float[100];

            @Override
            public String name() {
                return "planted";
            }

            @Override
            public List<String> variants() {
                return List.of("right", "wrong");
            }

            @Override
            public void setUp(int threads) {
                // nothing to make
            }

            @Override
            public void run(String variant) {
                for (int i = 0; i < result.length; i++) {
                    result[i] = i;
                }
                if (variant.equals("wrong")) {
                    result[50] *= 1.001f;
                }
            }

            @Override
            public float[] result() {
                return result;
            }
        };
        assertTrue(Check.same(lab, "right"));
        assertFalse(Check.same(lab, "wrong"));
    }

    @Test
    void differenceRules() {
        assertEquals(Double.POSITIVE_INFINITY, Check.difference(new float[2], new float[3]));
        assertEquals(Double.POSITIVE_INFINITY, Check.difference(new float[] {1}, new float[] {Float.NaN}));
        assertEquals(0.0, Check.difference(new float[] {Float.NaN}, new float[] {Float.NaN}));
        assertEquals(0.25, Check.difference(new float[] {0.5f}, new float[] {0.75f}));  // divided by 1, not by 0.5
        assertEquals(0.01, Check.difference(new float[] {100f}, new float[] {99f}), 1e-12);
    }

    @Test
    void theLabListHasUniqueNames() {
        assertEquals(Labs.ALL.size(), Main.labs().size());
    }

    @Test
    void jsonLine() {
        String line = Main.json("x", "y", 2, new double[] {0.5, 0.25});
        assertTrue(line.startsWith("{\"lab\":\"x\",\"variant\":\"y\",\"threads\":2,"), line);
        assertTrue(line.endsWith("\"runs\":[0.500000000,0.250000000]}"), line);
    }
}
