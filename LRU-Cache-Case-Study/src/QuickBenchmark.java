import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Quick benchmark mode for demonstrations.
 *
 * It reuses Benchmark's workload generation, warm-up, cache construction and
 * correctness validation, so the measurement logic is identical to the full
 * benchmark - only the settings are smaller, which keeps a run under a minute.
 *
 * Output:
 *   results/benchmark_results.csv        genuine measured repetitions (Mode=QUICK)
 *   results/quick_benchmark_summary.txt  averages and medians
 *
 * The full benchmark's results are never modified: benchmark_summary.txt is
 * only read by the other tools, and any pre-existing non-empty CSV is copied
 * to a timestamped backup before this run starts.
 */
public class QuickBenchmark {

    private static final int[] CAPACITIES = {100, 1000, 5000};
    private static final int[] OPERATION_COUNTS = {20_000, 50_000};
    private static final int REPETITIONS = 3;
    private static final String[] WORKLOADS = {"LOOKUP_HEAVY", "BALANCED", "INSERTION_HEAVY"};
    private static final String[] ALGORITHMS = {"ListBasedLRU", "OptimizedLRU"};

    private static volatile long blackHole;

    public static void main(String[] args) throws Exception {
        Files.createDirectories(Path.of("results"));
        Path csvPath = Path.of("results/benchmark_results.csv");
        backUpExistingCsv(csvPath);

        System.out.println("QUICK BENCHMARK MODE (reduced settings)");
        System.out.println("  capacities  : " + java.util.Arrays.toString(CAPACITIES));
        System.out.println("  operations  : " + java.util.Arrays.toString(OPERATION_COUNTS));
        System.out.println("  workloads   : " + java.util.Arrays.toString(WORKLOADS));
        System.out.println("  repetitions : " + REPETITIONS + " (plus a 20,000-operation warm-up)");
        System.out.println("  full benchmark data is not touched.");
        System.out.println();

        Map<String, List<Long>> elapsedByKey = new TreeMap<>();
        int measuredRows = 0;
        long startedAt = System.nanoTime();

        try (PrintWriter writer = new PrintWriter(
                Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8))) {
            writer.println("Algorithm,CacheCapacity,OperationCount,Workload,Repetition,"
                    + "RuntimeNanoseconds,RuntimeMilliseconds,ThroughputOpsPerSecond,"
                    + "CorrectnessStatus,Mode");

            for (int operationCount : OPERATION_COUNTS) {
                for (String workload : WORKLOADS) {
                    OperationSequence sequence =
                            Benchmark.createSequence(operationCount, workload);
                    for (int capacity : CAPACITIES) {
                        String correctness = Benchmark.validateCorrectness(sequence, capacity)
                                ? "PASS" : "FAIL";
                        if (!"PASS".equals(correctness)) {
                            System.err.println("Correctness validation failed for "
                                    + workload + " capacity " + capacity);
                        }
                        for (String algorithm : ALGORITHMS) {
                            measuredRows += runMeasuredSet(writer, algorithm, capacity,
                                    operationCount, workload, sequence, correctness,
                                    elapsedByKey);
                        }
                        System.out.println("  measured: " + operationCount + " ops, "
                                + workload + ", capacity " + capacity);
                    }
                }
            }
        }

        double elapsedSeconds = (System.nanoTime() - startedAt) / 1_000_000_000.0;
        writeSummary(elapsedByKey);
        System.out.println();
        System.out.println("Measured rows written : " + measuredRows);
        System.out.println("Total quick-run time  : " + String.format("%.1f s", elapsedSeconds));
        System.out.println("CSV                   : " + csvPath);
        System.out.println("Summary               : results/quick_benchmark_summary.txt");
        System.out.println("(blackHole=" + blackHole + " keeps measured results observable)");
    }

    private static int runMeasuredSet(PrintWriter writer, String algorithm, int capacity,
                                      int operationCount, String workload,
                                      OperationSequence sequence, String correctnessStatus,
                                      Map<String, List<Long>> elapsedByKey) {
        Benchmark.warmUp(algorithm, capacity, sequence);
        int rows = 0;
        for (int repetition = 1; repetition <= REPETITIONS; repetition++) {
            LRUCache cache = Benchmark.createCache(algorithm, capacity);
            long start = System.nanoTime();
            long consumed = Benchmark.execute(cache, sequence);
            long elapsed = System.nanoTime() - start;
            blackHole += consumed;

            double milliseconds = elapsed / 1_000_000.0;
            double throughput = elapsed == 0
                    ? 0
                    : operationCount * 1_000_000_000.0 / elapsed;

            String key = algorithm + "|" + capacity + "|" + operationCount + "|" + workload;
            elapsedByKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(elapsed);

            writer.printf("%s,%d,%d,%s,%d,%d,%.3f,%.2f,%s,QUICK%n",
                    algorithm, capacity, operationCount, workload, repetition,
                    elapsed, milliseconds, throughput, correctnessStatus);
            rows++;
        }
        return rows;
    }

    private static void writeSummary(Map<String, List<Long>> elapsedByKey) throws Exception {
        Path summaryPath = Path.of("results/quick_benchmark_summary.txt");
        try (PrintWriter writer = new PrintWriter(
                Files.newBufferedWriter(summaryPath, StandardCharsets.UTF_8))) {
            writer.println("QUICK BENCHMARK SUMMARY (reduced settings, not a full run)");
            writer.println("Generated: " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            writer.println("Every value below was measured by this run of QuickBenchmark.");
            writer.println("The full benchmark results live in results/benchmark_summary.txt"
                    + " and were not modified.");
            writer.println("Settings: capacities=" + java.util.Arrays.toString(CAPACITIES)
                    + " operations=" + java.util.Arrays.toString(OPERATION_COUNTS)
                    + " workloads=" + java.util.Arrays.toString(WORKLOADS)
                    + " repetitions=" + REPETITIONS + " warmUp=20000 ops");
            writer.println();

            for (String key : elapsedByKey.keySet()) {
                List<Long> values = elapsedByKey.get(key);
                long sum = 0;
                for (Long value : values) {
                    sum += value;
                }
                List<Long> sorted = new ArrayList<>(values);
                Collections.sort(sorted);
                long median;
                int middle = sorted.size() / 2;
                if (sorted.size() % 2 == 0) {
                    median = (sorted.get(middle - 1) + sorted.get(middle)) / 2;
                } else {
                    median = sorted.get(middle);
                }
                long average = sum / values.size();
                writer.printf("%s | Average=%d ns (%.3f ms) | Median=%d ns (%.3f ms)%n",
                        key, average, average / 1_000_000.0,
                        median, median / 1_000_000.0);
            }
        }
    }

    /**
     * Preserves any existing measurements before the CSV is replaced. The
     * repository currently ships an empty CSV, in which case there is nothing
     * to preserve.
     */
    private static void backUpExistingCsv(Path csvPath) throws Exception {
        if (!Files.exists(csvPath)) {
            return;
        }
        if (Files.size(csvPath) == 0) {
            System.out.println("Note: results/benchmark_results.csv is empty;"
                    + " it will be filled with quick-mode measurements.");
            return;
        }
        String stamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path backup = csvPath.resolveSibling("benchmark_results_backup_" + stamp + ".csv");
        Files.copy(csvPath, backup);
        System.out.println("Existing CSV preserved as " + backup);
    }
}
