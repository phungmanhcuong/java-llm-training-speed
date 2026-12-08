package speed.labs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.RecursiveAction;
import speed.Lab;
import speed.mtj.Threads;

/**
 * Many short parallel loops, as in a training step with small tables: {@code loops} times, y += x over n numbers,
 * split between the threads.
 * <ul>
 * <li>{@code mtj}: mini-torch-java 0.3.1's own pool (helpers spin 0.2 ms, then park);
 * <li>{@code fj}: a ForkJoinPool of the same size, one task per piece, joined each loop.
 * </ul>
 */
public final class PoolLab implements Lab {
    private final int n;
    private final int loops;
    private float[] x;
    private float[] y;
    private int threads;
    private ForkJoinPool pool;

    public PoolLab(int n, int loops) {
        this.n = n;
        this.loops = loops;
    }

    @Override
    public String name() {
        return "pool" + n / 1000 + "k";
    }

    @Override
    public List<String> variants() {
        return List.of("mtj", "fj");
    }

    @Override
    public void setUp(int threads) {
        this.threads = threads;
        Threads.use(threads);
        if (pool != null) {
            pool.shutdown();
        }
        pool = new ForkJoinPool(threads);
        x = new float[n];
        y = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = i % 7;
        }
    }

    private void add(int start, int end) {
        for (int i = start; i < end; i++) {
            y[i] += x[i];
        }
    }

    @Override
    public void run(String variant) {
        java.util.Arrays.fill(y, 0f);
        int pieces = Math.max(1, Math.min(4 * threads, n / 1024));
        int size = (n + pieces - 1) / pieces;
        for (int loop = 0; loop < loops; loop++) {
            switch (variant) {
                case "mtj" -> Threads.parallelFor(n, size, this::add);
                case "fj" -> {
                    List<ForkJoinTask<?>> tasks = new ArrayList<>(pieces);
                    for (int p = 0; p < pieces; p++) {
                        int start = p * size;
                        int end = Math.min(n, start + size);
                        tasks.add(new RecursiveAction() {
                            @Override
                            protected void compute() {
                                add(start, end);
                            }
                        });
                    }
                    pool.invoke(new RecursiveAction() {
                        @Override
                        protected void compute() {
                            invokeAll(tasks);
                        }
                    });
                }
                default -> throw new IllegalArgumentException(variant);
            }
        }
    }

    @Override
    public float[] result() {
        return y;
    }

    @Override
    public double tolerance() {
        return 0;
    }
}
