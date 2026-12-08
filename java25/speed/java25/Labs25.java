package speed.java25;

import java.util.List;
import java.util.function.Supplier;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;
import speed.Lab;
import speed.labs.SoftmaxLab;
import speed.labs.rows.FastRows;

/**
 * Labs that need Java 25 (compiled only by a Java 25 compiler, see tools/build25.sh). Main finds this class by
 * name when it is on the class path.
 */
public final class Labs25 {
    public static final List<Supplier<Lab>> ALL = List.of(
            () -> new Sleef("softmax64x4096-25", 64, 4096),
            () -> new Sleef("softmax512x576-25", 512, 576));

    private Labs25() {
    }

    /**
     * Softmax as in {@link SoftmaxLab}, plus {@code sleef}: e^x from the Vector API itself
     * ({@code lanewise(VectorOperators.EXP)}), which Java 24 and later hand to the SLEEF library on Arm. The sleef
     * variant runs on one thread only: time it with 1 thread.
     */
    static final class Sleef implements Lab {
        private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;
        private final SoftmaxLab base;
        private final int rows;
        private final int n;
        private final String name;
        private float[] x;
        private float[] y;
        private boolean lastWasBase;

        Sleef(String name, int rows, int n) {
            this.name = name;
            this.rows = rows;
            this.n = n;
            this.base = new SoftmaxLab(name, rows, n);
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public List<String> variants() {
            return List.of("fused", "sleef");
        }

        @Override
        public void setUp(int threads) {
            base.setUp(threads);
            x = base.input();
            y = new float[rows * n];
        }

        @Override
        public void run(String variant) {
            lastWasBase = variant.equals("fused");
            if (lastWasBase) {
                base.run("fused");
                return;
            }
            int lanes = SPECIES.length();
            for (int r = 0; r < rows; r++) {
                int at = r * n;
                float top = FastRows.max(x, at, n);
                int end = n - n % lanes;
                FloatVector sums = FloatVector.zero(SPECIES);
                int i = 0;
                for (; i < end; i += lanes) {
                    FloatVector e = FloatVector.fromArray(SPECIES, x, at + i).sub(top).lanewise(VectorOperators.EXP);
                    e.intoArray(y, at + i);
                    sums = sums.add(e);
                }
                double sum = 0;
                for (int lane = 0; lane < lanes; lane++) {
                    sum += sums.lane(lane);
                }
                for (; i < n; i++) {
                    float e = (float) Math.exp(x[at + i] - top);
                    y[at + i] = e;
                    sum += e;
                }
                FastRows.scale(y, at, n, (float) (1.0 / sum));
            }
        }

        @Override
        public float[] result() {
            return lastWasBase ? base.result() : y;
        }

        @Override
        public double tolerance() {
            return 1e-6;
        }
    }
}
