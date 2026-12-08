package speed.labs.gemm;

/**
 * A small kernel: adds A (rows() rows) . B (vectors() vectors of columns) to a block of C, over {@code depth} steps.
 * A is packed for this kernel (repeated or compact, see {@link #repeated()}), B is one packed panel read from 0.
 */
interface Micro {
    int rows();

    int vectors();

    /** True: each number of A is stored repeated into a full vector. False: stored once, broadcast in the loop. */
    boolean repeated();

    /** fresh: the sums start at zero (C's numbers there are not read). */
    void run(float[] a, float[] b, int depth, float[] c, int c0, int stride, boolean fresh);
}
