package speed;

import java.util.List;

/**
 * One idea to measure. A lab has a baseline (the way mini-torch-java does it today) and one or more variants
 * (the idea). Every variant must give the baseline's result before it is timed: a faster wrong answer counts as
 * nothing.
 */
public interface Lab {
    /** Short name, used on the command line and in the results file. */
    String name();

    /** The ways to do the work; the first one is the baseline. */
    List<String> variants();

    /** Makes the inputs. The same seed always gives the same inputs. */
    void setUp(int threads);

    /** Does the work once, the given way. */
    void run(String variant);

    /** The result of the last run, to compare with the baseline's. */
    float[] result();

    /** How far a variant's result may be from the baseline's (largest difference allowed, relative to the biggest number). */
    default double tolerance() {
        return 1e-5;
    }
}
