import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Measures the complete word-frequency report on the same book in isolated JVMs. */
public final class Benchmark {
    private static final Path BOOK = Path.of("src", "txt", "harry.txt");
    private static final List<String> VERSIONS = List.of("v1", "v2", "v3", "v4");
    private static final int FORKS = 5;

    private Benchmark() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("sample")) {
            sample(args[1]);
            return;
        }
        if (!report("v3").equals(report("v4")) || !report("v2").equals(report("v4"))) {
            throw new IllegalStateException("Different top-30 reports for v2, v3 or v4");
        }
        System.out.printf(Locale.ROOT, "Java %s | %s %s | %d logical CPUs%n",
                System.getProperty("java.runtime.version"), System.getProperty("os.name"),
                System.getProperty("os.arch"), Runtime.getRuntime().availableProcessors());
        System.out.println("Input: " + BOOK + " | top 30 | matching reports for v2, v3 and v4");
        System.out.println("Each JVM: -Xms256m -Xmx256m -XX:+UseSerialGC");
        System.out.println("v1: 5 warm-up + 10 timed runs; v2-v4: 75 warm-up + 150 timed runs");
        System.out.println("fork | version | first run (ms) | warm median (ms)");
        double[][] cold = new double[VERSIONS.size()][FORKS];
        double[][] warm = new double[VERSIONS.size()][FORKS];
        for (int fork = 0; fork < FORKS; fork++) {
            for (int step = 0; step < VERSIONS.size(); step++) {
                int index = (fork + step) % VERSIONS.size();
                String version = VERSIONS.get(index);
                Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-Xms256m", "-Xmx256m", "-XX:+UseSerialGC", "-cp", System.getProperty("java.class.path"),
                        "Benchmark", "sample", version).redirectErrorStream(true).start();
                String output = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                if (child.waitFor() != 0) {
                    throw new IllegalStateException(version + " failed: " + output);
                }
                String[] nanos = output.split(" ");
                cold[index][fork] = Long.parseLong(nanos[0]) / 1e6;
                warm[index][fork] = Double.parseDouble(nanos[1]) / 1e6;
                System.out.printf(Locale.ROOT, "%d | %s | %.3f | %.3f%n",
                        fork + 1, version, cold[index][fork], warm[index][fork]);
            }
        }
        System.out.println("version | median first run (ms) | median of warm medians (ms)");
        for (int i = 0; i < VERSIONS.size(); i++) {
            System.out.printf(Locale.ROOT, "%s | %.3f | %.3f%n", VERSIONS.get(i), median(cold[i]), median(warm[i]));
        }
    }

    private static void run(String version, PrintStream out) throws IOException {
        String[] args = {BOOK.toString()};
        int status = switch (version) {
            case "v1" -> {
                v1.OriginalMain.run(BOOK, out);
                yield 0;
            }
            case "v2" -> v2.Main.run(args, out, System.err);
            case "v3" -> v3.Main.run(args, out, System.err);
            case "v4" -> Main.run(args, out, System.err);
            default -> throw new IllegalArgumentException("Unknown version " + version);
        };
        if (status != 0) {
            throw new IllegalStateException(version + " exited with " + status);
        }
    }

    private static void sample(String version) throws IOException {
        boolean slow = version.equals("v1");
        double[] nanos = new double[slow ? 10 : 150];
        try (PrintStream out = new PrintStream(OutputStream.nullOutputStream())) {
            long first = measure(version, out);
            for (int i = 0; i < (slow ? 5 : 75); i++) {
                run(version, out);
            }
            for (int i = 0; i < nanos.length; i++) {
                nanos[i] = measure(version, out);
            }
            System.out.println(first + " " + median(nanos));
        }
    }

    private static long measure(String version, PrintStream out) throws IOException {
        long start = System.nanoTime();
        run(version, out);
        return System.nanoTime() - start;
    }

    private static double median(double[] values) {
        Arrays.sort(values);
        int middle = values.length / 2;
        return values.length % 2 == 1 ? values[middle] : (values[middle - 1] + values[middle]) / 2;
    }

    /** Ignore the final elapsed-time line when checking the report. */
    private static String report(String version) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            run(version, out);
        }
        String text = bytes.toString(StandardCharsets.UTF_8).stripTrailing();
        return text.substring(0, text.lastIndexOf('\n'));
    }
}
