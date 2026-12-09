package speed.labs;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import speed.Lab;
import speed.labs.gemm.Gemm;
import speed.mtj.Threads;
import speed.mtj.VectorMatMul;

/**
 * C = A . B for float32 tables, the work that takes most of the time when a language model trains.
 * <ul>
 * <li>{@code mtj}: mini-torch-java 0.3.1's kernel (the baseline).
 * <li>{@code plain}: three plain loops in i-k-j order, for scale.
 * <li>{@code k...}: the same plan with one idea changed, see {@link Gemm#named}. {@code k4x6rep} is the baseline's
 *     plan through the shared driver, so it shows what the driver itself costs.
 * </ul>
 */
public final class MatMulLab implements Lab {
    static final List<String> VARIANTS = List.of("mtj", "plain", "k4x6rep", "k4x6bc", "k6x4rep", "k6x4bc", "k6x4bcpre",
            "k5x4bc", "k5x4bcpre", "k8x3bc", "k4x4bcpre", "k4x6rep-zero", "k4x6rep-reuse", "k4x6rep-d512", "k4x6rep-g1",
            "k4x6bc-d512", "k6x4reppre", "k4x6rep-grp4", "k4x6rep-grp8", "k4x6rep-reuse-zero", "k4x5rep", "k5x4rep", "k4x6repinc");
    private final Map<String, Gemm> made = new HashMap<>();
    private final String name;
    private final int m;
    private final int k;
    private final int n;
    private float[] a;
    private float[] b;
    private float[] c;
    private int threads;

    public MatMulLab(String name, int m, int k, int n) {
        this.name = name;
        this.m = m;
        this.k = k;
        this.n = n;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<String> variants() {
        return VARIANTS;
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        Random random = new Random(42);
        a = new float[m * k];
        b = new float[k * n];
        c = new float[m * n];
        for (int i = 0; i < a.length; i++) {
            a[i] = (float) random.nextGaussian();
        }
        for (int i = 0; i < b.length; i++) {
            b[i] = (float) random.nextGaussian();
        }
    }

    @Override
    public void run(String variant) {
        Arrays.fill(c, 0f);
        switch (variant) {
            case "mtj":
                new VectorMatMul().multiply(a, 0, false, b, 0, false, c, 0, m, k, n, threads > 1);
                break;
            case "plain":
                plain();
                break;
            default:
                made.computeIfAbsent(variant, Gemm::named).multiply(a, b, c, m, k, n, threads > 1);
        }
    }

    /** Runs a kernel by any name {@link Gemm#named} knows, also one that is not in the variant list (tests). */
    void runNamed(String name) {
        Arrays.fill(c, 0f);
        made.computeIfAbsent(name, Gemm::named).multiply(a, b, c, m, k, n, threads > 1);
    }

    private void plain() {
        for (int i = 0; i < m; i++) {
            for (int p = 0; p < k; p++) {
                float x = a[i * k + p];
                int row = i * n;
                int from = p * n;
                for (int j = 0; j < n; j++) {
                    c[row + j] += x * b[from + j];
                }
            }
        }
    }

    @Override
    public float[] result() {
        return c;
    }

    @Override
    public double tolerance() {
        return 1e-5;  // sums of k products in a different rounding order
    }
}
