package speed.labs;

import java.util.List;
import java.util.Random;
import speed.Lab;
import speed.mtj.Threads;
import speed.mtj.VectorMatMul;

/**
 * Several Linear layers that read the same input, as in one SmolLM2 layer: X (rows x in) times each weight table W
 * (out x in, read transposed, as Linear does), giving one output per table.
 * <ul>
 * <li>{@code separate}: one product per weight table (what the model does today);
 * <li>{@code fused}: the weight tables stacked into one, one wide product, then the output split back into one
 *     table per weight (the split copy is part of the timed work: the model needs the parts apart).
 * </ul>
 * Both use mini-torch-java 0.3.1's kernel. The result is the outputs laid side by side, row by row.
 */
public final class FuseLab implements Lab {
    private final String name;
    private final int rows;
    private final int in;
    private final int[] outs;
    private final int total;
    private float[] x;
    private float[][] weights;
    private float[] stacked;
    private float[][] outputs;
    private float[] wide;
    private float[] result;
    private int threads;

    public FuseLab(String name, int rows, int in, int... outs) {
        this.name = name;
        this.rows = rows;
        this.in = in;
        this.outs = outs.clone();
        int sum = 0;
        for (int out : outs) {
            sum += out;
        }
        this.total = sum;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<String> variants() {
        return List.of("separate", "fused");
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        Random random = new Random(11);
        x = new float[rows * in];
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) random.nextGaussian();
        }
        weights = new float[outs.length][];
        outputs = new float[outs.length][];
        stacked = new float[total * in];
        int at = 0;
        for (int t = 0; t < outs.length; t++) {
            weights[t] = new float[outs[t] * in];
            for (int i = 0; i < weights[t].length; i++) {
                weights[t][i] = (float) (random.nextGaussian() * 0.05);
            }
            System.arraycopy(weights[t], 0, stacked, at, weights[t].length);  // (out x in) tables one under another
            at += weights[t].length;
            outputs[t] = new float[rows * outs[t]];
        }
        wide = new float[rows * total];
        result = new float[rows * total];
    }

    @Override
    public void run(String variant) {
        VectorMatMul kernel = new VectorMatMul();
        boolean parallel = threads > 1;
        switch (variant) {
            case "separate" -> {
                for (int t = 0; t < outs.length; t++) {
                    float[] y = new float[rows * outs[t]];  // a new zeroed target, as Matrix.times makes one
                    kernel.multiply(x, 0, false, weights[t], 0, true, y, 0, rows, in, outs[t], parallel);
                    outputs[t] = y;
                }
            }
            case "fused" -> {
                wide = new float[rows * total];
                kernel.multiply(x, 0, false, stacked, 0, true, wide, 0, rows, in, total, parallel);
                int from = 0;
                for (int t = 0; t < outs.length; t++) {
                    float[] y = new float[rows * outs[t]];
                    for (int r = 0; r < rows; r++) {
                        System.arraycopy(wide, r * total + from, y, r * outs[t], outs[t]);
                    }
                    outputs[t] = y;
                    from += outs[t];
                }
            }
            default -> throw new IllegalArgumentException(variant);
        }
    }

    @Override
    public float[] result() {
        int from = 0;
        for (int t = 0; t < outs.length; t++) {
            for (int r = 0; r < rows; r++) {
                System.arraycopy(outputs[t], r * outs[t], result, r * total + from, outs[t]);
            }
            from += outs[t];
        }
        return result;
    }

    @Override
    public double tolerance() {
        return 1e-6;  // the same sums in the same order: each output number is one row of X times one row of W
    }
}
