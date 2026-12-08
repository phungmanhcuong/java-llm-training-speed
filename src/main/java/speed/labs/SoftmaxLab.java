package speed.labs;

import java.util.List;
import java.util.Random;
import speed.Lab;
import speed.labs.rows.FastRows;
import speed.mtj.Threads;
import speed.mtj.VectorRows;

/**
 * Softmax of every row of a (rows x n) table: the biggest number, the sum of e^(x - biggest), then each e^(x -
 * biggest) divided by the sum. Rows are shared out between the threads.
 * <ul>
 * <li>{@code mtj}: mini-torch-java 0.3.1's Tensor.softmax row path (the baseline): e^x once per number into y
 *     (expScaled with scale 1), the sum of y, then y times 1/sum in a plain loop;
 * <li>{@code twice}: max, sum of e^x, then e^x again times 1/sum (VectorRows.sumExp + expScaled): e^x twice per
 *     number. (Labelled "mtj" in batch 2 by mistake: Tensor.softmax does not do this.)
 * <li>{@code acc}: four running maxima, two e^x chains in the sum;
 * <li>{@code acc4}: four running maxima, four e^x chains in the sum;
 * <li>{@code fused}: four running maxima, e^x once per number (stored, then scaled).
 * </ul>
 */
public final class SoftmaxLab implements Lab {
    private final String name;
    private final int rows;
    private final int n;
    private float[] x;
    private float[] y;
    private int threads;

    public SoftmaxLab(String name, int rows, int n) {
        this.name = name;
        this.rows = rows;
        this.n = n;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<String> variants() {
        return List.of("mtj", "twice", "acc", "acc4", "fused");
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        Random random = new Random(7);
        x = new float[rows * n];
        y = new float[rows * n];
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) (random.nextGaussian() * 3);
        }
    }

    @Override
    public void run(String variant) {
        Threads.Range work = switch (variant) {
            case "mtj" -> (first, last) -> {
                for (int r = first; r < last; r++) {
                    int at = r * n;
                    VectorRows.expScaled(x, at, n, VectorRows.max(x, at, n), 1f, y, at);
                    float share = (float) (1.0 / VectorRows.sum(y, at, n));
                    for (int k = at; k < at + n; k++) {
                        y[k] *= share;
                    }
                }
            };
            case "twice" -> (first, last) -> {
                for (int r = first; r < last; r++) {
                    int at = r * n;
                    float top = VectorRows.max(x, at, n);
                    float scale = (float) (1.0 / VectorRows.sumExp(x, at, n, top));
                    VectorRows.expScaled(x, at, n, top, scale, y, at);
                }
            };
            case "acc", "acc4" -> {
                boolean four = variant.equals("acc4");
                yield (first, last) -> {
                    for (int r = first; r < last; r++) {
                        int at = r * n;
                        float top = FastRows.max(x, at, n);
                        double sum = four ? FastRows.sumExp4(x, at, n, top) : FastRows.sumExp2(x, at, n, top);
                        VectorRows.expScaled(x, at, n, top, (float) (1.0 / sum), y, at);
                    }
                };
            }
            case "fused" -> (first, last) -> {
                for (int r = first; r < last; r++) {
                    int at = r * n;
                    float top = FastRows.max(x, at, n);
                    double sum = FastRows.expStore(x, at, n, top, y, at);
                    FastRows.scale(y, at, n, (float) (1.0 / sum));
                }
            };
            default -> throw new IllegalArgumentException(variant);
        };
        if (threads > 1) {
            Threads.parallelFor(rows, 1, work);
        } else {
            work.run(0, rows);
        }
    }

    /** The input table (for labs that build on this one). */
    public float[] input() {
        return x;
    }

    @Override
    public float[] result() {
        return y;
    }

    @Override
    public double tolerance() {
        return 1e-6;  // shares of at most 1; the sums differ only in rounding order
    }
}
