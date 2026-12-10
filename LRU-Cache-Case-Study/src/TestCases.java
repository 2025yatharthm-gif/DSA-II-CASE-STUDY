import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TestCases {
    private static int passed;
    private static int failed;
    private static final List<String> results = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        testNormalCases();
        testBoundaryCases();
        testRecencyCases();
        testStressCase();
        testRandomizedOracle();
        testInvalidInput();

        String summary = "Test summary: " + passed + " PASS, " + failed + " FAIL";
        results.add(summary);
        System.out.println();
        System.out.println(summary);
        Files.createDirectories(Path.of("results"));
        try (PrintWriter writer = new PrintWriter(
                Files.newBufferedWriter(Path.of("results/test_results.txt"), StandardCharsets.UTF_8))) {
            for (String line : results) writer.println(line);
        }
    }

    private static void testNormalCases() {
        test("Basic insertion", () -> {
            ListBasedLRU list = new ListBasedLRU(3);
            OptimizedLRU optimized = new OptimizedLRU(3);
            ReferenceLRU reference = new ReferenceLRU(3);
            for (LRUCache cache : List.of(list, optimized, reference)) {
                cache.put(1, 10);
                assertTrue(cache.size() == 1 && cache.get(1) == 10);
            }
        });

        test("Multiple records and LRU eviction", () -> {
            ListBasedLRU list = new ListBasedLRU(3);
            OptimizedLRU optimized = new OptimizedLRU(3);
            ReferenceLRU reference = new ReferenceLRU(3);
            for (LRUCache cache : List.of(list, optimized, reference)) {
                cache.put(1, 100);
                cache.put(2, 200);
                cache.put(3, 300);
                cache.put(4, 400);
                assertTrue(cache.size() == 3 && cache.get(1) == -1);
                assertTrue(cache.get(2) == 200);
            }
        });

        test("Repeated access and existing-key update", () -> {
            for (LRUCache cache : makeCaches(3)) {
                cache.put(1, 10);
                cache.put(2, 20);
                cache.put(3, 30);
                assertTrue(cache.get(1) == 10);
                cache.put(1, 11);
                cache.put(4, 40);
                assertTrue(cache.get(2) == -1);
                assertTrue(cache.get(1) == 11);
                assertTrue(cache.get(4) == 40);
            }
        });
    }

    private static void testBoundaryCases() {
        test("Capacity zero", () -> {
            for (LRUCache cache : makeCaches(0)) {
                cache.put(1, 100);
                assertTrue(cache.size() == 0 && cache.get(1) == -1);
            }
        });

        test("Capacity one", () -> {
            for (LRUCache cache : makeCaches(1)) {
                cache.put(1, 10);
                cache.put(2, 20);
                assertTrue(cache.size() == 1 && cache.get(1) == -1 && cache.get(2) == 20);
            }
        });

        test("Empty cache and repeated operations", () -> {
            for (LRUCache cache : makeCaches(2)) {
                assertTrue(cache.size() == 0);
                for (int i = 0; i < 100; i++) assertTrue(cache.get(i) == -1);
                for (int i = 0; i < 100; i++) cache.put(i, i * 10);
                assertTrue(cache.size() == 2);
            }
        });

        test("Existing-key update when cache is full", () -> {
            for (LRUCache cache : makeCaches(2)) {
                cache.put(1, 1);
                cache.put(2, 2);
                cache.put(1, 100);
                assertTrue(cache.size() == 2 && cache.get(1) == 100);
                cache.put(3, 3);
                assertTrue(cache.get(2) == -1);
            }
        });
    }

    private static void testRecencyCases() {
        test("Oldest, newest, and oldest-access eviction", () -> {
            LRUCache list = new ListBasedLRU(3);
            LRUCache optimized = new OptimizedLRU(3);
            LRUCache reference = new ReferenceLRU(3);
            for (LRUCache cache : List.of(list, optimized, reference)) {
                cache.put(10, 10);
                cache.put(20, 20);
                cache.put(30, 30);
                assertTrue(cache.get(10) == 10);
                cache.put(40, 40);
                assertTrue(cache.get(20) == -1);
                assertTrue(cache.get(30) == 30);
            }

            List<Integer> listOrder = ((ListBasedLRU) list).getRecencyOrder();
            List<Integer> optimizedOrder = ((OptimizedLRU) optimized).getRecencyOrder();
            List<Integer> referenceOrder = ((ReferenceLRU) reference).getRecencyOrder();
            assertTrue(listOrder.equals(optimizedOrder));
            assertTrue(optimizedOrder.equals(referenceOrder));
        });
    }

    private static void testStressCase() {
        test("100,000 mixed stress operations", () -> {
            Random random = new Random(186);
            LRUCache[] caches = {
                    new ListBasedLRU(100),
                    new OptimizedLRU(100),
                    new ReferenceLRU(100)
            };
            for (int i = 0; i < 100000; i++) {
                int key = random.nextInt(500);
                if (random.nextBoolean()) {
                    int value = i * 7;
                    for (LRUCache cache : caches) cache.put(key, value);
                } else {
                    int a = caches[0].get(key);
                    int b = caches[1].get(key);
                    int c = caches[2].get(key);
                    assertTrue(a == b && b == c);
                }
            }
            assertTrue(caches[0].size() == caches[1].size());
            assertTrue(caches[1].size() == caches[2].size());
        });
    }

    private static void testRandomizedOracle() {
        test("Fixed-seed randomized oracle validation", () -> {
            Random random = new Random(20251225);
            LRUCache list = new ListBasedLRU(64);
            LRUCache optimized = new OptimizedLRU(64);
            LRUCache reference = new ReferenceLRU(64);

            for (int i = 0; i < 10000; i++) {
                int key = random.nextInt(100);
                if (random.nextInt(100) < 55) {
                    int value = random.nextInt(100000);
                    list.put(key, value);
                    optimized.put(key, value);
                    reference.put(key, value);
                } else {
                    int a = list.get(key);
                    int b = optimized.get(key);
                    int c = reference.get(key);
                    assertTrue(a == b && b == c);
                }
                assertTrue(list.size() == optimized.size());
                assertTrue(optimized.size() == reference.size());
            }

            assertTrue(((ListBasedLRU) list).validateInvariants());
            assertTrue(((OptimizedLRU) optimized).validateInvariants());
            assertTrue(((ReferenceLRU) reference).validateInvariants());
            assertTrue(((ListBasedLRU) list).getRecencyOrder().equals(
                    ((OptimizedLRU) optimized).getRecencyOrder()));
            assertTrue(((OptimizedLRU) optimized).getRecencyOrder().equals(
                    ((ReferenceLRU) reference).getRecencyOrder()));
        });
    }

    private static void testInvalidInput() {
        test("Negative capacity throws IllegalArgumentException", () -> {
            for (String implementation : List.of("list", "optimized", "reference")) {
                try {
                    if (implementation.equals("list")) new ListBasedLRU(-1);
                    if (implementation.equals("optimized")) new OptimizedLRU(-1);
                    if (implementation.equals("reference")) new ReferenceLRU(-1);
                    throw new AssertionError("Expected IllegalArgumentException");
                } catch (IllegalArgumentException expected) {
                    // Expected.
                }
            }
        });
    }

    private static List<LRUCache> makeCaches(int capacity) {
        return List.of(
                new ListBasedLRU(capacity),
                new OptimizedLRU(capacity),
                new ReferenceLRU(capacity));
    }

    private static void test(String name, Runnable test) {
        try {
            test.run();
            passed++;
            String line = "PASS: " + name;
            results.add(line);
            System.out.println(line);
        } catch (Throwable error) {
            failed++;
            String line = "FAIL: " + name + " -- " + error;
            results.add(line);
            System.out.println(line);
        }
    }

    private static void assertTrue(boolean condition) {
        if (!condition) throw new AssertionError("Assertion failed");
    }
}
