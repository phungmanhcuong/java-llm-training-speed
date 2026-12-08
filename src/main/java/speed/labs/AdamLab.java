package speed.labs;

import java.util.List;
import java.util.Random;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorSpecies;
import speed.Lab;
import speed.mtj.Threads;

/**
 * One AdamW step over n weights (step 10, weight decay 0.01). Reads the weights and the two running means from
 * one set of arrays and writes the new ones to another, so every run starts from the same numbers; the memory
 * traffic is the same as an update in place (4 arrays read, 3 written).
 * <ul>
 * <li>{@code mtj}: mini-torch-java 0.3.1's loop: double math, the decay test inside the loop;
 * <li>{@code float}: float math, constants and the decay test taken out of the loop;
 * <li>{@code vector}: the float loop written with the Vector API.
 * </ul>
 */
public final class AdamLab implements Lab {
    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;
    private static final double LR = 1e-3;
    private static final double BETA1 = 0.9;
    private static final double BETA2 = 0.999;
    private static final double EPS = 1e-8;
    private static final double DECAY = 0.01;
    private static final int STEP = 10;
    private final int n;
    private float[] w0;
    private float[] g;
    private float[] m0;
    private float[] v0;
    private float[] w;
    private float[] m;
    private float[] v;
    private int threads;

    public AdamLab(int n) {
        this.n = n;
    }

    @Override
    public String name() {
        return "adam" + n / 1_000_000 + "m";
    }

    @Override
    public List<String> variants() {
        return List.of("mtj", "float", "vector");
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        Random random = new Random(3);
        w0 = new float[n];
        g = new float[n];
        m0 = new float[n];
        v0 = new float[n];
        w = new float[n];
        m = new float[n];
        v = new float[n];
        for (int i = 0; i < n; i++) {
            w0[i] = (float) (random.nextGaussian() * 0.05);
            g[i] = (float) (random.nextGaussian() * 0.01);
            m0[i] = (float) (random.nextGaussian() * 0.001);
            v0[i] = (float) (Math.abs(random.nextGaussian()) * 1e-5);
        }
    }

    @Override
    public void run(String variant) {
        double stepSize = LR / (1.0 - Math.pow(BETA1, STEP));
        double vScale = Math.sqrt(1.0 - Math.pow(BETA2, STEP));
        Threads.Range work = switch (variant) {
            case "mtj" -> (start, end) -> mtj(start, end, stepSize, vScale);
            case "float" -> (start, end) -> plainFloat(start, end, stepSize, vScale);
            case "vector" -> (start, end) -> vector(start, end, stepSize, vScale);
            default -> throw new IllegalArgumentException(variant);
        };
        if (threads > 1) {
            Threads.parallelFor(n, Threads.PIECE, work);
        } else {
            work.run(0, n);
        }
    }

    private boolean decoupled() {
        return true;
    }

    private void mtj(int start, int end, double stepSize, double vScale) {
        for (int i = start; i < end; i++) {
            double weight = w0[i];
            double slope = g[i];
            if (DECAY != 0.0) {
                if (decoupled()) {
                    weight *= 1.0 - LR * DECAY;
                } else {
                    slope += DECAY * weight;
                }
            }
            m[i] = (float) (BETA1 * m0[i] + (1.0 - BETA1) * slope);
            v[i] = (float) (BETA2 * v0[i] + (1.0 - BETA2) * slope * slope);
            w[i] = (float) (weight - stepSize * m[i] / (Math.sqrt(v[i]) / vScale + EPS));
        }
    }

    private void plainFloat(int start, int end, double stepSize, double vScale) {
        float keep = (float) (1.0 - LR * DECAY);
        float b1 = (float) BETA1;
        float c1 = (float) (1.0 - BETA1);
        float b2 = (float) BETA2;
        float c2 = (float) (1.0 - BETA2);
        float size = (float) (stepSize * vScale);  // step * m / (sqrt(v) / s + eps) = step * s * m / (sqrt(v) + eps * s)
        float eps = (float) (EPS * vScale);
        for (int i = start; i < end; i++) {
            float slope = g[i];
            float mean = b1 * m0[i] + c1 * slope;
            float square = b2 * v0[i] + c2 * slope * slope;
            m[i] = mean;
            v[i] = square;
            w[i] = w0[i] * keep - size * mean / ((float) Math.sqrt(square) + eps);
        }
    }

    private void vector(int start, int end, double stepSize, double vScale) {
        float keep = (float) (1.0 - LR * DECAY);
        float b1 = (float) BETA1;
        float c1 = (float) (1.0 - BETA1);
        float b2 = (float) BETA2;
        float c2 = (float) (1.0 - BETA2);
        float size = (float) (stepSize * vScale);
        float eps = (float) (EPS * vScale);
        int lanes = SPECIES.length();
        int last = start + (end - start) / lanes * lanes;
        int i = start;
        for (; i < last; i += lanes) {
            FloatVector slope = FloatVector.fromArray(SPECIES, g, i);
            FloatVector mean = FloatVector.fromArray(SPECIES, m0, i).mul(b1).add(slope.mul(c1));
            FloatVector square = FloatVector.fromArray(SPECIES, v0, i).mul(b2).add(slope.mul(slope).mul(c2));
            mean.intoArray(m, i);
            square.intoArray(v, i);
            FloatVector.fromArray(SPECIES, w0, i).mul(keep).sub(mean.mul(size).div(square.sqrt().add(eps)))
                    .intoArray(w, i);
        }
        for (; i < end; i++) {
            float slope = g[i];
            float mean = b1 * m0[i] + c1 * slope;
            float square = b2 * v0[i] + c2 * slope * slope;
            m[i] = mean;
            v[i] = square;
            w[i] = w0[i] * keep - size * mean / ((float) Math.sqrt(square) + eps);
        }
    }

    @Override
    public float[] result() {
        return w;
    }

    @Override
    public double tolerance() {
        return 1e-6;  // float against double rounding, on weights of about 0.05
    }
}
