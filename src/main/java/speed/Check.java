package speed;

/** Compares a variant's result with the baseline's. */
public final class Check {
    private Check() {
    }

    /**
     * The largest difference between the two results, divided by the biggest number of the baseline (or by 1 if
     * that is smaller). Infinite when the lengths differ or a number is NaN in one result only.
     */
    public static double difference(float[] baseline, float[] other) {
        if (baseline.length != other.length) {
            return Double.POSITIVE_INFINITY;
        }
        double biggest = 1;
        double worst = 0;
        for (int i = 0; i < baseline.length; i++) {
            if (Float.isNaN(baseline[i]) != Float.isNaN(other[i])) {
                return Double.POSITIVE_INFINITY;
            }
            if (!Float.isNaN(baseline[i])) {
                biggest = Math.max(biggest, Math.abs(baseline[i]));
                worst = Math.max(worst, Math.abs((double) baseline[i] - other[i]));
            }
        }
        return worst / biggest;
    }

    /** Runs the baseline and the variant once each and says whether the variant's result is close enough. */
    public static boolean same(Lab lab, String variant) {
        lab.run(lab.variants().get(0));
        float[] baseline = lab.result().clone();
        lab.run(variant);
        return difference(baseline, lab.result()) <= lab.tolerance();
    }
}
