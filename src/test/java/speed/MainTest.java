package speed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import speed.labs.MatMulLab;

class MainTest {
    /** A lab whose second variant gives a wrong answer. */
    static final class Planted implements Lab {
        private final float[] result = new float[10];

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
                result[i] = variant.equals("wrong") && i == 3 ? 99 : i;
            }
        }

        @Override
        public float[] result() {
            return result;
        }
    }

    private static Map<String, Supplier<Lab>> labs() {
        Map<String, Supplier<Lab>> all = new TreeMap<>();
        all.put("planted", Planted::new);
        all.put("small", () -> new MatMulLab("small", 8, 16, 24));
        return all;
    }

    private static String run(int expectedCode, String... args) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int code = Main.run(args, labs(), new PrintStream(bytes, true, StandardCharsets.UTF_8), 0.01, 0.01);
        assertEquals(expectedCode, code, String.join(" ", args));
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void listsTheLabs() {
        String text = run(0, "list");
        assertTrue(text.contains("planted right wrong"), text);
        assertTrue(text.startsWith("planted"), text);
    }

    @Test
    void timesARightVariant() {
        String text = run(0, "small", "k4x6rep", "1");
        assertTrue(text.startsWith("{\"lab\":\"small\",\"variant\":\"k4x6rep\",\"threads\":1,"), text);
        assertTrue(text.contains("\"runs\":["), text);
    }

    @Test
    void refusesAWrongAnswer() {
        run(3, "planted", "wrong", "1");
        run(0, "planted", "right", "1");
    }

    @Test
    void refusesABadCommandLine() {
        run(2);
        run(2, "nolab", "x", "1");
        run(2, "planted", "other", "1");
    }

    @Test
    void timingGivesFiveRuns() {
        assertEquals(Main.RUNS, Main.time(() -> { }, 0.001, 0.001).length);
    }

    @Test
    void theRealLabListHasTheMainLabs() {
        assertTrue(Main.labs().keySet().containsAll(List.of("matmul512", "softmax64x4096", "adam8m", "chain786k",
                                                            "pool65k")));
    }
}
