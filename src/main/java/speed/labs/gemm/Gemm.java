package speed.labs.gemm;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorSpecies;
import speed.mtj.Threads;

/**
 * C = A . B (all row after row, C holding zeros), with the same plan as mini-torch-java 0.3.1 and switches for the
 * ideas under test:
 * <ul>
 * <li>{@code micro}: the kernel and so the block shape and how A is packed (see {@link Kernels});
 * <li>{@code depth}: the part of k done in one pass;
 * <li>{@code zeroFirst}: the first pass starts its sums at zero instead of reading C;
 * <li>{@code reuse}: packing buffers are kept between calls instead of made new each time;
 * <li>{@code grain}: the smallest number of panels (packing) or blocks of rows (work) one thread takes;
 * <li>{@code group}: how many blocks of rows are packed, then used, together (16 in mini-torch-java).
 * </ul>
 * Panels at the right edge are padded with zero columns and use the same kernel through a small buffer.
 */
public final class Gemm {
    private static final VectorSpecies<Float> SPECIES = Kernels.SPECIES;
    private static final int LANES = Kernels.LANES;

    private final Micro micro;
    private final int depthLimit;
    private final boolean zeroFirst;
    private final boolean reuse;
    private final int grain;
    private final int group;
    private float[][][] keptPanels = new float[0][0][];
    private final Queue<float[][]> spareRows = new ConcurrentLinkedQueue<>();  // kept A buffers (reuse)

    Gemm(Micro micro, int depth, boolean zeroFirst, boolean reuse, int grain, int group) {
        this.micro = micro;
        this.depthLimit = depth;
        this.zeroFirst = zeroFirst;
        this.reuse = reuse;
        this.grain = grain;
        this.group = group;
    }

    /** A variant by name, for example "k4x6rep", "k6x4bc-zero", "k4x6rep-d512", "k4x6rep-reuse-g1", "k4x6rep-grp4". */
    public static Gemm named(String name) {
        String[] parts = name.split("-");
        Micro micro = switch (parts[0]) {
            case "k4x6rep" -> new Kernels.K4x6Rep();
            case "k4x6bc" -> new Kernels.K4x6Bc();
            case "k6x4rep" -> new Kernels.K6x4Rep();
            case "k6x4reppre" -> new Kernels.K6x4RepPre();
            case "k6x4bc" -> new Kernels.K6x4Bc();
            case "k6x4bcpre" -> new Kernels.K6x4BcPre();
            case "k5x4bc" -> new Kernels.K5x4Bc();
            case "k5x4bcpre" -> new Kernels.K5x4BcPre();
            case "k8x3bc" -> new Kernels.K8x3Bc();
            case "k4x4bcpre" -> new Kernels.K4x4BcPre();
            case "k4x5rep" -> new Kernels.K4x5Rep();
            case "k5x4rep" -> new Kernels.K5x4Rep();
            case "k4x6repinc" -> new Kernels.K4x6RepInc();
            default -> throw new IllegalArgumentException(name);
        };
        int depth = 256;
        boolean zero = false;
        boolean reuse = false;
        int grain = 4;
        int group = 16;
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i];
            if (part.equals("zero")) {
                zero = true;
            } else if (part.equals("reuse")) {
                reuse = true;
            } else if (part.startsWith("grp")) {
                group = Integer.parseInt(part.substring(3));
            } else if (part.startsWith("d")) {
                depth = Integer.parseInt(part.substring(1));
            } else if (part.startsWith("g")) {
                grain = Integer.parseInt(part.substring(1));
            } else {
                throw new IllegalArgumentException(name);
            }
        }
        return new Gemm(micro, depth, zero, reuse, grain, group);
    }

    public void multiply(float[] a, float[] b, float[] c, int m, int k, int n, boolean parallel) {
        if (m == 0 || n == 0 || k == 0) {
            return;
        }
        int rowsPerBlock = micro.rows();
        int width = micro.vectors() * LANES;
        int aStep = micro.repeated() ? rowsPerBlock * LANES : rowsPerBlock;
        int panels = (n + width - 1) / width;
        int blocks = (m + rowsPerBlock - 1) / rowsPerBlock;
        int passes = (k + depthLimit - 1) / depthLimit;
        float[][][] packed = panels(passes, panels, width);
        Threads.Range packing = (first, last) -> {
            for (int i = first; i < last; i++) {
                int pass = i / panels;
                int p = i % panels;
                panel(b, k, n, pass * depthLimit, Math.min(depthLimit, k - pass * depthLimit), p * width, width,
                      packed[pass][p]);
            }
        };
        Threads.Range work = (first, last) -> {
            float[][] rowsOfA = rows(Math.min(group, last - first), aStep * Math.min(depthLimit, k));
            float[] buffer = new float[rowsPerBlock * width];
            for (int pass = 0; pass < passes; pass++) {
                int k0 = pass * depthLimit;
                int depth = Math.min(depthLimit, k - k0);
                boolean fresh = zeroFirst && pass == 0;
                for (int start = first; start < last; start += group) {
                    int blocksHere = Math.min(group, last - start);
                    for (int block = 0; block < blocksHere; block++) {
                        packA(a, m, k, (start + block) * rowsPerBlock, k0, depth, rowsOfA[block]);
                    }
                    for (int p = 0; p < panels; p++) {
                        int j0 = p * width;
                        int real = Math.min(width, n - j0);
                        for (int block = 0; block < blocksHere; block++) {
                            int r0 = (start + block) * rowsPerBlock;
                            int rows = Math.min(rowsPerBlock, m - r0);
                            if (rows == rowsPerBlock && real == width) {
                                micro.run(rowsOfA[block], packed[pass][p], depth, c, r0 * n + j0, n, fresh);
                            } else {
                                Arrays.fill(buffer, 0f);
                                for (int r = 0; r < rows; r++) {
                                    System.arraycopy(c, (r0 + r) * n + j0, buffer, r * width, real);
                                }
                                micro.run(rowsOfA[block], packed[pass][p], depth, buffer, 0, width, fresh);
                                for (int r = 0; r < rows; r++) {
                                    System.arraycopy(buffer, r * width, c, (r0 + r) * n + j0, real);
                                }
                            }
                        }
                    }
                }
            }
            if (reuse) {
                spareRows.offer(rowsOfA);  // the next call (or another thread) takes it again
            }
        };
        if (parallel) {
            Threads.parallelFor(passes * panels, grain, packing);
            Threads.parallelFor(blocks, grain, work);
        } else {
            packing.run(0, passes * panels);
            work.run(0, blocks);
        }
    }

    private float[][][] panels(int passes, int panels, int width) {
        int size = depthLimit * width;
        if (reuse && keptPanels.length == passes && keptPanels[0].length == panels && keptPanels[0][0].length == size) {
            return keptPanels;
        }
        float[][][] made = new float[passes][panels][size];
        if (reuse) {
            keptPanels = made;
        }
        return made;
    }

    private float[][] rows(int count, int size) {
        if (reuse) {
            float[][] kept = spareRows.poll();
            if (kept != null && kept.length >= count && kept[0].length >= size) {
                return kept;
            }
            return new float[group][size];
        }
        return new float[count][size];
    }

    /** Rows k0 to k0 + depth of B, columns j0 to j0 + width, row after row, zeros past B's last column. */
    private static void panel(float[] b, int k, int n, int k0, int depth, int j0, int width, float[] panel) {
        int real = Math.min(width, n - j0);
        for (int kk = 0; kk < depth; kk++) {
            System.arraycopy(b, (k0 + kk) * n + j0, panel, kk * width, real);
            if (real < width) {
                Arrays.fill(panel, kk * width + real, (kk + 1) * width, 0f);
            }
        }
    }

    /** One block of rows of A from row r0, columns k0 to k0 + depth, packed for the kernel (zeros past A's end). */
    private void packA(float[] a, int m, int k, int r0, int k0, int depth, float[] out) {
        int rowsPerBlock = micro.rows();
        if (micro.repeated()) {
            int step = rowsPerBlock * LANES;
            for (int r = 0; r < rowsPerBlock; r++) {  // vector stores, as mini-torch-java 0.3.1 does
                int lane = r * LANES;
                if (r0 + r >= m) {
                    for (int kk = 0; kk < depth; kk++) {
                        FloatVector.zero(SPECIES).intoArray(out, kk * step + lane);
                    }
                    continue;
                }
                int from = (r0 + r) * k + k0;
                for (int kk = 0; kk < depth; kk++) {
                    FloatVector.broadcast(SPECIES, a[from + kk]).intoArray(out, kk * step + lane);
                }
            }
        } else {
            for (int r = 0; r < rowsPerBlock; r++) {
                boolean real = r0 + r < m;
                int from = (r0 + r) * k + k0;
                for (int kk = 0; kk < depth; kk++) {
                    out[kk * rowsPerBlock + r] = real ? a[from + kk] : 0f;
                }
            }
        }
    }
}
