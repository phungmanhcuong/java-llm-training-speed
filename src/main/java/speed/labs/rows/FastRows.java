package speed.labs.rows;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

/**
 * Row loops with the ideas under test. Same e^x as mini-torch-java 0.3.1 (Cephes polynomial), same results up to
 * the rounding of the sums.
 * <ul>
 * <li>{@link #max}: four running maxima and a loop end computed once, before the loop;
 * <li>{@link #sumExp2} / {@link #sumExp4}: two or four independent e^x chains per step;
 * <li>{@link #expStore}: e^x written out and summed in one pass, so softmax needs e^x once per number, not twice;
 * <li>{@link #total}: the lanes added with {@code lane(i)}, without a scratch array.
 * </ul>
 */
public final class FastRows {
    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;
    private static final int LANES = SPECIES.length();
    private static final float LOG2_E = 1.44269504088896341f;
    private static final float ROUNDER = 12582912f;
    private static final int ROUNDER_BITS = Float.floatToRawIntBits(ROUNDER);
    private static final float LN2_HIGH = 0.693359375f;
    private static final float LN2_LOW = -2.12194440e-4f;
    private static final float SMALLEST = -87.33654f;

    private FastRows() {
    }

    static FloatVector exp(FloatVector x) {
        FloatVector shifted = x.fma(FloatVector.broadcast(SPECIES, LOG2_E), FloatVector.broadcast(SPECIES, ROUNDER));
        FloatVector n = shifted.sub(ROUNDER);
        FloatVector r = n.fma(FloatVector.broadcast(SPECIES, -LN2_HIGH), x);
        r = n.fma(FloatVector.broadcast(SPECIES, -LN2_LOW), r);
        FloatVector p = FloatVector.broadcast(SPECIES, 1.9875691500e-4f);
        p = p.fma(r, FloatVector.broadcast(SPECIES, 1.3981999507e-3f));
        p = p.fma(r, FloatVector.broadcast(SPECIES, 8.3334519073e-3f));
        p = p.fma(r, FloatVector.broadcast(SPECIES, 4.1665795894e-2f));
        p = p.fma(r, FloatVector.broadcast(SPECIES, 1.6666665459e-1f));
        p = p.fma(r, FloatVector.broadcast(SPECIES, 5.0000001201e-1f));
        FloatVector eToR = p.fma(r.mul(r), r.add(1f));
        IntVector exponent = shifted.reinterpretAsInts().sub(ROUNDER_BITS).add(127).lanewise(VectorOperators.LSHL, 23);
        FloatVector result = eToR.mul(exponent.reinterpretAsFloats());
        return result.blend(0f, x.compare(VectorOperators.LT, SMALLEST));
    }

    /** The sum of the lanes, in double. */
    static double total(FloatVector sums) {
        double sum = 0;
        for (int lane = 0; lane < LANES; lane++) {
            sum += sums.lane(lane);
        }
        return sum;
    }

    public static float max(float[] x, int at, int n) {
        int step = 4 * LANES;
        int end = n - n % step;
        float top = Float.NEGATIVE_INFINITY;
        int i = 0;
        if (end > 0) {
            FloatVector t0 = FloatVector.fromArray(SPECIES, x, at);
            FloatVector t1 = FloatVector.fromArray(SPECIES, x, at + LANES);
            FloatVector t2 = FloatVector.fromArray(SPECIES, x, at + 2 * LANES);
            FloatVector t3 = FloatVector.fromArray(SPECIES, x, at + 3 * LANES);
            for (i = step; i < end; i += step) {
                t0 = t0.max(FloatVector.fromArray(SPECIES, x, at + i));
                t1 = t1.max(FloatVector.fromArray(SPECIES, x, at + i + LANES));
                t2 = t2.max(FloatVector.fromArray(SPECIES, x, at + i + 2 * LANES));
                t3 = t3.max(FloatVector.fromArray(SPECIES, x, at + i + 3 * LANES));
            }
            FloatVector tops = t0.max(t1).max(t2.max(t3));
            for (int lane = 0; lane < LANES; lane++) {
                top = Math.max(top, tops.lane(lane));
            }
        }
        for (; i < n; i++) {
            top = Math.max(top, x[at + i]);
        }
        return top;
    }

    public static double sumExp2(float[] x, int at, int n, float shift) {
        int step = 2 * LANES;
        int end = n - n % step;
        FloatVector s0 = FloatVector.zero(SPECIES);
        FloatVector s1 = FloatVector.zero(SPECIES);
        int i = 0;
        for (; i < end; i += step) {
            s0 = s0.add(exp(FloatVector.fromArray(SPECIES, x, at + i).sub(shift)));
            s1 = s1.add(exp(FloatVector.fromArray(SPECIES, x, at + i + LANES).sub(shift)));
        }
        double sum = total(s0.add(s1));
        for (; i < n; i++) {
            sum += Math.exp(x[at + i] - shift);
        }
        return sum;
    }

    public static double sumExp4(float[] x, int at, int n, float shift) {
        int step = 4 * LANES;
        int end = n - n % step;
        FloatVector s0 = FloatVector.zero(SPECIES);
        FloatVector s1 = FloatVector.zero(SPECIES);
        FloatVector s2 = FloatVector.zero(SPECIES);
        FloatVector s3 = FloatVector.zero(SPECIES);
        int i = 0;
        for (; i < end; i += step) {
            s0 = s0.add(exp(FloatVector.fromArray(SPECIES, x, at + i).sub(shift)));
            s1 = s1.add(exp(FloatVector.fromArray(SPECIES, x, at + i + LANES).sub(shift)));
            s2 = s2.add(exp(FloatVector.fromArray(SPECIES, x, at + i + 2 * LANES).sub(shift)));
            s3 = s3.add(exp(FloatVector.fromArray(SPECIES, x, at + i + 3 * LANES).sub(shift)));
        }
        double sum = total(s0.add(s1).add(s2.add(s3)));
        for (; i < n; i++) {
            sum += Math.exp(x[at + i] - shift);
        }
        return sum;
    }

    /** y = e^(x - shift), and returns the sum of y. */
    public static double expStore(float[] x, int at, int n, float shift, float[] y, int yAt) {
        int end = n - n % LANES;
        FloatVector sums = FloatVector.zero(SPECIES);
        int i = 0;
        for (; i < end; i += LANES) {
            FloatVector e = exp(FloatVector.fromArray(SPECIES, x, at + i).sub(shift));
            e.intoArray(y, yAt + i);
            sums = sums.add(e);
        }
        double sum = total(sums);
        for (; i < n; i++) {
            float e = (float) Math.exp(x[at + i] - shift);
            y[yAt + i] = e;
            sum += e;
        }
        return sum;
    }

    /** y = y * scale. */
    public static void scale(float[] y, int at, int n, float scale) {
        int end = n - n % LANES;
        int i = 0;
        for (; i < end; i += LANES) {
            FloatVector.fromArray(SPECIES, y, at + i).mul(scale).intoArray(y, at + i);
        }
        for (; i < n; i++) {
            y[at + i] *= scale;
        }
    }
}
