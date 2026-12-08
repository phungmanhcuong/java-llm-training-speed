package speed.labs;

import java.util.List;
import java.util.Random;
import speed.Lab;
import speed.mtj.Threads;

/**
 * Four elementwise steps on a table of n numbers, the way an autograd engine runs them one operation at a time:
 * t1 = x * w, t2 = t1 + b, t3 = max(t2, 0), y = t3 * t3.
 * <ul>
 * <li>{@code fresh}: each step makes a new array for its result (mini-torch-java 0.3.1 does this);
 * <li>{@code reuse}: each step writes into an array kept from the last call;
 * <li>{@code fused}: one pass does all four steps per number, no in-between arrays.
 * </ul>
 */
public final class ChainLab implements Lab {
    private final int n;
    private float[] x;
    private float[] w;
    private float[] b;
    private float[] y;
    private final float[][] kept = new float[3][];
    private int threads;

    public ChainLab(int n) {
        this.n = n;
    }

    @Override
    public String name() {
        return "chain" + n / 1000 + "k";
    }

    @Override
    public List<String> variants() {
        return List.of("fresh", "reuse", "fused");
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        Random random = new Random(5);
        x = new float[n];
        w = new float[n];
        b = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = (float) random.nextGaussian();
            w[i] = (float) random.nextGaussian();
            b[i] = (float) random.nextGaussian();
        }
        for (int i = 0; i < kept.length; i++) {
            kept[i] = new float[n];
        }
    }

    private void each(Threads.Range body) {
        if (threads > 1) {
            Threads.parallelFor(n, Threads.PIECE, body);
        } else {
            body.run(0, n);
        }
    }

    @Override
    public void run(String variant) {
        switch (variant) {
            case "fresh" -> {
                float[] t1 = new float[n];
                float[] t2 = new float[n];
                float[] t3 = new float[n];
                y = new float[n];
                steps(t1, t2, t3, y);
            }
            case "reuse" -> {
                if (y == null || y.length != n) {
                    y = new float[n];
                }
                steps(kept[0], kept[1], kept[2], y);
            }
            case "fused" -> {
                if (y == null || y.length != n) {
                    y = new float[n];
                }
                float[] out = y;
                each((start, end) -> {
                    for (int i = start; i < end; i++) {
                        float t = Math.max(x[i] * w[i] + b[i], 0f);
                        out[i] = t * t;
                    }
                });
            }
            default -> throw new IllegalArgumentException(variant);
        }
    }

    private void steps(float[] t1, float[] t2, float[] t3, float[] out) {
        each((start, end) -> {
            for (int i = start; i < end; i++) {
                t1[i] = x[i] * w[i];
            }
        });
        each((start, end) -> {
            for (int i = start; i < end; i++) {
                t2[i] = t1[i] + b[i];
            }
        });
        each((start, end) -> {
            for (int i = start; i < end; i++) {
                t3[i] = Math.max(t2[i], 0f);
            }
        });
        each((start, end) -> {
            for (int i = start; i < end; i++) {
                out[i] = t3[i] * t3[i];
            }
        });
    }

    @Override
    public float[] result() {
        return y;
    }

    @Override
    public double tolerance() {
        return 0;  // the same float operations in the same order
    }
}
