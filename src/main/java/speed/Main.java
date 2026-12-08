package speed;

import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Times one lab variant and prints one line of JSON.
 * <pre>
 *   java --add-modules jdk.incubator.vector -cp target/classes speed.Main LAB VARIANT THREADS
 *   java ... speed.Main list
 * </pre>
 * Before timing, the variant's result is compared with the baseline's; if it differs, nothing is timed and the
 * program ends with code 3. Timing: 3 seconds of warm-up (the JIT compiles hot code while it runs), then 5 runs of
 * at least 1 second each; a run's number is seconds per pass.
 */
public final class Main {
    static final int RUNS = 5;

    private Main() {
    }

    /** Every lab by name. */
    public static Map<String, Supplier<Lab>> labs() {
        Map<String, Supplier<Lab>> all = new TreeMap<>();
        for (Supplier<Lab> make : Labs.ALL) {
            all.put(make.get().name(), make);
        }
        for (Supplier<Lab> make : java25Labs()) {
            all.put(make.get().name(), make);
        }
        return all;
    }

    /** The labs that need Java 25, when they were compiled and are on the class path (tools/build25.sh). */
    @SuppressWarnings("unchecked")
    static List<Supplier<Lab>> java25Labs() {
        try {
            return (List<Supplier<Lab>>) Class.forName("speed.java25.Labs25").getField("ALL").get(null);
        } catch (ReflectiveOperationException absent) {
            return List.of();
        }
    }

    public static void main(String[] args) {
        int code = run(args, labs(), System.out, 3.0, 1.0);
        if (code != 0) {
            System.exit(code);
        }
    }

    /**
     * Does what main does, with the labs, the output and the timing given: warm-up and run lengths in seconds.
     * Returns the exit code: 0 done, 2 wrong command line, 3 the variant's answer differs from the baseline's.
     */
    static int run(String[] args, Map<String, Supplier<Lab>> all, PrintStream out, double warmSeconds,
                   double runSeconds) {
        if (args.length == 1 && args[0].equals("list")) {
            all.forEach((name, make) -> out.println(name + " " + String.join(" ", make.get().variants())));
            return 0;
        }
        if (args.length != 3 || !all.containsKey(args[0])) {
            System.err.println("usage: speed.Main LAB VARIANT THREADS   (labs: " + all.keySet() + ")");
            return 2;
        }
        Lab lab = all.get(args[0]).get();
        String variant = args[1];
        if (!lab.variants().contains(variant)) {
            System.err.println("unknown variant " + variant + "; " + lab.name() + " has " + lab.variants());
            return 2;
        }
        int threads = Integer.parseInt(args[2]);
        lab.setUp(threads);
        if (!Check.same(lab, variant)) {
            System.err.println("WRONG RESULT: " + lab.name() + " " + variant + " differs from the baseline");
            return 3;
        }
        out.println(json(lab.name(), variant, threads, time(() -> lab.run(variant), warmSeconds, runSeconds)));
        return 0;
    }

    /** Seconds per pass of each run, after the warm-up. */
    static double[] time(Runnable work, double warmSeconds, double runSeconds) {
        long warmUntil = System.nanoTime() + (long) (warmSeconds * 1e9);
        long runNanos = (long) (runSeconds * 1e9);
        int warm = 0;
        do {
            work.run();
            warm++;
        } while (System.nanoTime() < warmUntil || warm < 3);
        double[] runs = new double[RUNS];
        for (int run = 0; run < RUNS; run++) {
            long start = System.nanoTime();
            int passes = 0;
            do {
                work.run();
                passes++;
            } while (System.nanoTime() - start < runNanos);
            runs[run] = (System.nanoTime() - start) / 1e9 / passes;
        }
        return runs;
    }

    static String json(String lab, String variant, int threads, double[] runs) {
        StringBuilder text = new StringBuilder();
        for (double run : runs) {
            text.append(text.length() == 0 ? "" : ",").append(String.format(Locale.ROOT, "%.9f", run));
        }
        String flags = String.join(" ", ManagementFactory.getRuntimeMXBean().getInputArguments())
                .replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"lab\":\"" + lab + "\",\"variant\":\"" + variant + "\",\"threads\":" + threads
               + ",\"java\":\"" + System.getProperty("java.version") + "\",\"flags\":\"" + flags
               + "\",\"runs\":[" + text + "]}";
    }
}
