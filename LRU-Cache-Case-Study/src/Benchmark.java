import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class Benchmark {
    private static final int[] CAPACITIES = {100, 1000, 10000, 50000, 100000};
    private static final int[] OPERATION_COUNTS = {100000, 500000, 1000000};
    private static final int REPETITIONS = 5;
    private static final String[] WORKLOADS = {
            "LOOKUP_HEAVY",
            "BALANCED",
            "INSERTION_HEAVY",
            "REPEATED_ACCESS",
            "RANDOM_ACCESS"
    };
    private static volatile long blackHole;

    public static void main(String[] args) throws Exception {
        Files.createDirectories(Path.of("results"));
        Path csvPath = Path.of("results/benchmark_results.csv");
        java.util.Map<String, java.util.List<Long>> elapsedByKey = new java.util.HashMap<>();
        try (PrintWriter writer = new PrintWriter(
                Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8))) {
            writer.println("Algorithm,CacheCapacity,OperationCount,Workload,Repetition,"
                    + "RuntimeNanoseconds,RuntimeMilliseconds,ThroughputOpsPerSecond,"
                    + "CorrectnessStatus");

            for (int operationCount : OPERATION_COUNTS) {
                for (String workload : WORKLOADS) {
                    OperationSequence sequence = createSequence(operationCount, workload);
                    for (int capacity : CAPACITIES) {
                        String correctnessStatus = validateCorrectness(sequence, capacity)
                                ? "PASS" : "FAIL";
                        runMeasuredSet(writer, "ListBasedLRU", capacity, operationCount,
                                workload, sequence, correctnessStatus, elapsedByKey);
                        runMeasuredSet(writer, "OptimizedLRU", capacity, operationCount,
                                workload, sequence, correctnessStatus, elapsedByKey);
                        if (!"PASS".equals(correctnessStatus)) {
                            System.err.println("Correctness validation failed for "
                                    + workload + " capacity " + capacity);
                        }
                    }
                }
            }
        }
        writeSummary(elapsedByKey);
        System.out.println("Benchmark CSV written to " + csvPath);
    }

    private static void runMeasuredSet(PrintWriter writer, String algorithm,
                                       int capacity, int operationCount,
                                       String workload, OperationSequence sequence,
                                       String correctnessStatus,
                                       java.util.Map<String, java.util.List<Long>> elapsedByKey) {
        warmUp(algorithm, capacity, sequence);
        for (int repetition = 1; repetition <= REPETITIONS; repetition++) {
            LRUCache cache = createCache(algorithm, capacity);
            long start = System.nanoTime();
            long consumed = execute(cache, sequence);
            long elapsed = System.nanoTime() - start;
            double milliseconds = elapsed / 1_000_000.0;
            double throughput = elapsed == 0 ? 0 : operationCount * 1_000_000_000.0 / elapsed;
            blackHole += consumed;
            String key = algorithm + "|" + capacity + "|" + operationCount + "|" + workload;
            elapsedByKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(elapsed);
            writer.printf("%s,%d,%d,%s,%d,%d,%.3f,%.2f,%s%n",
                    algorithm, capacity, operationCount, workload, repetition,
                    elapsed, milliseconds, throughput, correctnessStatus);
        }
    }

    // Package-private so QuickBenchmark can reuse the same workload and warm-up
    // logic instead of duplicating it. The full benchmark behaviour is unchanged.
    static void warmUp(String algorithm, int capacity, OperationSequence sequence) {
        LRUCache cache = createCache(algorithm, capacity);
        OperationSequence warmUp = new OperationSequence(20000);
        Random random = new Random(1862026);
        for (int i = 0; i < warmUp.gets.length; i++) {
            warmUp.gets[i] = i % 2 == 0;
            warmUp.keys[i] = random.nextInt(Math.max(128, capacity / 10));
            warmUp.values[i] = i;
        }
        blackHole += execute(cache, warmUp);
    }

    static OperationSequence createSequence(int operationCount, String workload) {
        OperationSequence sequence = new OperationSequence(operationCount);
        Random random = new Random(1862026L * operationCount
                + workload.hashCode());
        for (int i = 0; i < operationCount; i++) {
            int getPercent;
            switch (workload) {
                case "LOOKUP_HEAVY" -> getPercent = 80;
                case "BALANCED" -> getPercent = 50;
                case "INSERTION_HEAVY" -> getPercent = 20;
                case "REPEATED_ACCESS" -> getPercent = 80;
                case "RANDOM_ACCESS" -> getPercent = 50;
                default -> getPercent = 50;
            }
            sequence.gets[i] = random.nextInt(100) < getPercent;
            if (workload.equals("REPEATED_ACCESS")) {
                sequence.keys[i] = random.nextInt(128);
            } else if (workload.equals("RANDOM_ACCESS")) {
                sequence.keys[i] = random.nextInt(1000000);
            } else {
                sequence.keys[i] = random.nextInt(200000);
            }
            sequence.values[i] = i;
        }
        return sequence;
    }

    static LRUCache createCache(String algorithm, int capacity) {
        if ("OptimizedLRU".equals(algorithm)) {
            return new OptimizedLRU(capacity);
        }
        return new ListBasedLRU(capacity);
    }

    static long execute(LRUCache cache, OperationSequence sequence) {
        long consumed = 0;
        for (int i = 0; i < sequence.gets.length; i++) {
            if (sequence.gets[i]) {
                consumed += cache.get(sequence.keys[i]);
            } else {
                cache.put(sequence.keys[i], sequence.values[i]);
            }
        }
        return consumed;
    }

    private static void writeSummary(java.util.Map<String, java.util.List<Long>> elapsedByKey)
            throws Exception {
        Path summaryPath = Path.of("results/benchmark_summary.txt");
        try (PrintWriter writer = new PrintWriter(
                Files.newBufferedWriter(summaryPath, StandardCharsets.UTF_8))) {
            writer.println("Benchmark average and median runtimes");
            writer.println("Times below are measured repetitions; no timing value should be"
                    + " interpreted as a definitive proof of performance.");
            writer.println();
            java.util.List<String> keys = new java.util.ArrayList<>(elapsedByKey.keySet());
            Collections.sort(keys);
            for (String key : keys) {
                java.util.List<Long> values = elapsedByKey.get(key);
                long sum = 0;
                for (Long value : values) sum += value;
                java.util.ArrayList<Long> sorted = new java.util.ArrayList<>(values);
                Collections.sort(sorted);
                long median;
                int middle = sorted.size() / 2;
                if (sorted.size() % 2 == 0) {
                    median = (sorted.get(middle - 1) + sorted.get(middle)) / 2;
                } else {
                    median = sorted.get(middle);
                }
                writer.printf("%s | Average=%d ns (%.3f ms) | Median=%d ns (%.3f ms)%n",
                        key, sum / values.size(), (sum / values.size()) / 1_000_000.0,
                        median, median / 1_000_000.0);
            }
        }
        System.out.println("Benchmark summary written to " + summaryPath);
    }

    static boolean validateCorrectness(OperationSequence sequence, int capacity) {
        LRUCache list = new ListBasedLRU(capacity);
        LRUCache optimized = new OptimizedLRU(capacity);
        LRUCache reference = new ReferenceLRU(capacity);
        for (int i = 0; i < sequence.gets.length; i++) {
            int listResult = 0;
            int optimizedResult = 0;
            int referenceResult = 0;
            if (sequence.gets[i]) {
                listResult = list.get(sequence.keys[i]);
                optimizedResult = optimized.get(sequence.keys[i]);
                referenceResult = reference.get(sequence.keys[i]);
            } else {
                list.put(sequence.keys[i], sequence.values[i]);
                optimized.put(sequence.keys[i], sequence.values[i]);
                reference.put(sequence.keys[i], sequence.values[i]);
            }
            if (sequence.gets[i] && !(listResult == optimizedResult
                    && optimizedResult == referenceResult)) {
                return false;
            }
            if (list.size() != optimized.size() || optimized.size() != reference.size()) {
                return false;
            }
        }
        return ((ListBasedLRU) list).validateInvariants()
                && ((OptimizedLRU) optimized).validateInvariants()
                && ((ReferenceLRU) reference).validateInvariants();
    }
}
