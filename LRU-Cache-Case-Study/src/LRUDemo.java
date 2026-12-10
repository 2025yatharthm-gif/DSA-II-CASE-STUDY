import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu-driven demonstration of the two LRU cache implementations.
 *
 * It only uses the existing cache classes (OptimizedLRU, ListBasedLRU) and
 * their public methods: get, put, size, getCapacity, peek and getRecencyOrder.
 * No cache algorithm is reimplemented here - the demonstration merely drives
 * the existing code and prints what it does, so examiners can watch recency
 * order change and see exactly which key is evicted.
 */
public class LRUDemo {

    private static final BufferedReader INPUT =
            new BufferedReader(new InputStreamReader(System.in));
    private static final int DEFAULT_CAPACITY = 3;

    private final List<Session> sessions = new ArrayList<>();
    private int capacity = DEFAULT_CAPACITY;
    private String mode = "OPTIMIZED";

    public static void main(String[] args) throws IOException {
        new LRUDemo().run();
    }

    private void run() throws IOException {
        printBanner();
        chooseMode();
        askCapacity();
        rebuild();

        boolean running = true;
        printMenu();
        while (running) {
            String choice = readLine("Choice (0-9, ? = menu): ");
            if (choice == null) {
                break;
            }
            switch (choice.trim()) {
                case "1" -> putEntry();
                case "2" -> getEntry();
                case "3" -> peekEntry();
                case "4" -> displayAll();
                case "5" -> fillSampleData();
                case "6" -> clearCaches();
                case "7" -> changeCapacity();
                case "8" -> changeImplementation();
                case "9" -> showStatistics();
                case "?" -> printMenu();
                case "0" -> running = false;
                default -> System.out.println("  Please enter a number from 0 to 9 (or ? for the menu).");
            }
        }
        System.out.println();
        System.out.println("Demonstration ended.");
    }

    // ------------------------------------------------------------------ setup

    private void printBanner() {
        System.out.println();
        System.out.println("==========================================================");
        System.out.println("   LRU CACHE DEMONSTRATION  -  Case Study No. 186");
        System.out.println("   Least Recently Used replacement, two implementations");
        System.out.println("==========================================================");
    }

    private void chooseMode() throws IOException {
        System.out.println();
        System.out.println("Select the implementation to demonstrate:");
        System.out.println("  1) HashMap + Doubly Linked List   (OptimizedLRU)");
        System.out.println("  2) List-Based ArrayList           (ListBasedLRU)");
        System.out.println("  3) Compare both side by side");
        while (true) {
            String choice = readLine("Choice [1]: ");
            if (choice == null) {
                mode = "OPTIMIZED";
                return;
            }
            switch (choice.trim()) {
                case "", "1" -> {
                    mode = "OPTIMIZED";
                    return;
                }
                case "2" -> {
                    mode = "LIST";
                    return;
                }
                case "3" -> {
                    mode = "COMPARE";
                    return;
                }
                default -> System.out.println("  Enter 1, 2 or 3.");
            }
        }
    }

    private void askCapacity() throws IOException {
        while (true) {
            String line = readLine("Cache capacity [" + DEFAULT_CAPACITY + "]: ");
            if (line == null) {
                return;
            }
            line = line.trim();
            if (line.isEmpty()) {
                capacity = DEFAULT_CAPACITY;
                return;
            }
            try {
                int value = Integer.parseInt(line);
                if (value < 0) {
                    System.out.println("  Capacity cannot be negative.");
                    continue;
                }
                capacity = value;
                return;
            } catch (NumberFormatException error) {
                System.out.println("  '" + line + "' is not a whole number.");
            }
        }
    }

    /** Creates fresh caches for the selected mode and capacity. */
    private void rebuild() {
        sessions.clear();
        if (mode.equals("COMPARE")) {
            sessions.add(new Session("HashMap + Doubly Linked List (OptimizedLRU)",
                    new OptimizedLRU(capacity)));
            sessions.add(new Session("List-Based ArrayList (ListBasedLRU)",
                    new ListBasedLRU(capacity)));
        } else if (mode.equals("LIST")) {
            sessions.add(new Session("List-Based ArrayList (ListBasedLRU)",
                    new ListBasedLRU(capacity)));
        } else {
            sessions.add(new Session("HashMap + Doubly Linked List (OptimizedLRU)",
                    new OptimizedLRU(capacity)));
        }
        System.out.println();
        System.out.println("Ready: capacity " + capacity
                + (capacity == 0 ? " (capacity 0 stores nothing)" : ""));
    }

    // ------------------------------------------------------------------ menu

    private void printMenu() {
        System.out.println();
        System.out.println("----------------------------------------------------------");
        System.out.println(" 1) put(key, value)        insert or update (becomes MRU)");
        System.out.println(" 2) get(key)               read and mark as most recently used");
        System.out.println(" 3) peek(key)              read WITHOUT changing recency");
        System.out.println(" 4) display cache          show MRU -> LRU order");
        System.out.println(" 5) fill sample data       forces at least one eviction");
        System.out.println(" 6) clear cache");
        System.out.println(" 7) change capacity        (resets the cache)");
        System.out.println(" 8) switch implementation  (resets the cache)");
        System.out.println(" 9) show statistics        hits, misses, evictions");
        System.out.println(" 0) exit");
        System.out.println("----------------------------------------------------------");
    }

    // ------------------------------------------------------------- operations

    private void putEntry() throws IOException {
        Integer key = readInteger("Key to insert: ");
        if (key == null) {
            return;
        }
        Integer value = readInteger("Value: ");
        if (value == null) {
            return;
        }
        for (Session session : sessions) {
            boolean existed = containsKey(session.cache, key);
            Integer expectedVictim = null;
            if (!existed && session.cache.getCapacity() > 0
                    && session.cache.size() == session.cache.getCapacity()) {
                List<Integer> order = recencyOrder(session.cache);
                if (!order.isEmpty()) {
                    expectedVictim = order.get(order.size() - 1);
                }
            }

            session.cache.put(key, value);

            System.out.println();
            System.out.println("  " + session.title);
            if (session.cache.getCapacity() == 0) {
                System.out.println("    capacity is 0, so nothing is stored");
            } else if (existed) {
                System.out.println("    key " + key + " already present -> value updated,"
                        + " moved to MRU");
            } else {
                System.out.println("    key " + key + " inserted at MRU");
            }
            if (expectedVictim != null && !containsKey(session.cache, expectedVictim)) {
                session.evictions++;
                System.out.println("    cache was full -> evicted LRU key " + expectedVictim);
            }
        }
        displayAll();
    }

    private void getEntry() throws IOException {
        Integer key = readInteger("Key to access: ");
        if (key == null) {
            return;
        }
        for (Session session : sessions) {
            boolean present = containsKey(session.cache, key);
            int value = session.cache.get(key);
            System.out.println();
            System.out.println("  " + session.title);
            if (present) {
                session.hits++;
                System.out.println("    GET " + key + " -> HIT, value = " + value
                        + " (now MRU)");
            } else {
                session.misses++;
                System.out.println("    GET " + key + " -> MISS, key not in cache");
            }
        }
        displayAll();
    }

    private void peekEntry() throws IOException {
        Integer key = readInteger("Key to inspect: ");
        if (key == null) {
            return;
        }
        for (Session session : sessions) {
            boolean present = containsKey(session.cache, key);
            int value = peekValue(session.cache, key);
            System.out.println();
            System.out.println("  " + session.title);
            if (present) {
                System.out.println("    PEEK " + key + " -> value = " + value
                        + " (recency order unchanged)");
            } else {
                System.out.println("    PEEK " + key + " -> not present");
            }
        }
        displayAll();
    }

    private void fillSampleData() {
        if (capacity == 0) {
            System.out.println();
            System.out.println("  Capacity is 0, so there is nothing to fill.");
            return;
        }
        int count = Math.min(capacity + 1, 10);
        System.out.println();
        System.out.println("  Inserting " + count + " sample entries (key i, value i*10)"
                + " into a cache of capacity " + capacity + " ...");
        for (int key = 1; key <= count; key++) {
            for (Session session : sessions) {
                boolean existed = containsKey(session.cache, key);
                Integer expectedVictim = null;
                if (!existed && session.cache.size() == session.cache.getCapacity()) {
                    List<Integer> order = recencyOrder(session.cache);
                    if (!order.isEmpty()) {
                        expectedVictim = order.get(order.size() - 1);
                    }
                }
                session.cache.put(key, key * 10);
                if (expectedVictim != null && !containsKey(session.cache, expectedVictim)) {
                    session.evictions++;
                    System.out.println("    put(" + key + ", " + (key * 10) + ") -> evicted key "
                            + expectedVictim + "  ["
                            + shortTitle(session) + "]");
                }
            }
        }
        displayAll();
    }

    private void clearCaches() {
        rebuild();
        System.out.println("  All caches cleared.");
        displayAll();
    }

    private void changeCapacity() throws IOException {
        Integer value = readInteger("New capacity: ");
        if (value == null) {
            return;
        }
        if (value < 0) {
            System.out.println("  Capacity cannot be negative.");
            return;
        }
        capacity = value;
        rebuild();
        displayAll();
    }

    private void changeImplementation() throws IOException {
        chooseMode();
        rebuild();
        displayAll();
    }

    // --------------------------------------------------------------- reporting

    private void displayAll() {
        for (Session session : sessions) {
            printDisplay(session);
        }
    }

    private void printDisplay(Session session) {
        LRUCache cache = session.cache;
        List<Integer> order = recencyOrder(cache);

        System.out.println();
        System.out.println("  +----------------------------------------------------");
        System.out.println("  | " + session.title);
        System.out.println("  | capacity " + cache.getCapacity() + "   size " + cache.size());
        if (order.isEmpty()) {
            System.out.println("  | contents: (empty)");
        } else {
            StringBuilder line = new StringBuilder("  | contents: MRU -> ");
            for (int i = 0; i < order.size(); i++) {
                int key = order.get(i);
                line.append("[").append(key).append("=")
                        .append(peekValue(cache, key)).append("]");
                if (i < order.size() - 1) {
                    line.append(" | ");
                }
            }
            line.append(" <- LRU");
            System.out.println(line);
            System.out.println("  | next eviction: key " + order.get(order.size() - 1));
        }
        System.out.println("  | hits " + session.hits + "   misses " + session.misses
                + "   evictions " + session.evictions);
        System.out.println("  +----------------------------------------------------");
    }

    private void showStatistics() {
        System.out.println();
        for (Session session : sessions) {
            long lookups = session.hits + session.misses;
            String ratio = lookups == 0
                    ? "n/a"
                    : String.format("%.1f%%", 100.0 * session.hits / lookups);
            System.out.println("  " + session.title);
            System.out.println("    get calls   : " + lookups);
            System.out.println("    hits        : " + session.hits);
            System.out.println("    misses      : " + session.misses);
            System.out.println("    hit ratio   : " + ratio);
            System.out.println("    evictions   : " + session.evictions);
            System.out.println("    final size  : " + session.cache.size()
                    + " / " + session.cache.getCapacity());
        }
    }

    // ----------------------------------------------------------------- helpers

    /**
     * Recency order is MRU-first. Both implementations expose it, so the
     * demonstration reads it instead of duplicating any ordering logic.
     */
    private static List<Integer> recencyOrder(LRUCache cache) {
        if (cache instanceof OptimizedLRU optimized) {
            return optimized.getRecencyOrder();
        }
        if (cache instanceof ListBasedLRU list) {
            return list.getRecencyOrder();
        }
        return List.of();
    }

    private static int peekValue(LRUCache cache, int key) {
        if (cache instanceof OptimizedLRU optimized) {
            return optimized.peek(key);
        }
        if (cache instanceof ListBasedLRU list) {
            return list.peek(key);
        }
        return -1;
    }

    /**
     * Presence check that does not disturb recency. Used so the demonstration
     * can report hit/miss correctly even though -1 is also a legal value.
     */
    private static boolean containsKey(LRUCache cache, int key) {
        return recencyOrder(cache).contains(key);
    }

    private static String shortTitle(Session session) {
        return session.cache instanceof OptimizedLRU ? "optimized" : "list";
    }

    private static String readLine(String prompt) throws IOException {
        System.out.print(prompt);
        System.out.flush();
        return INPUT.readLine();
    }

    private static Integer readInteger(String prompt) throws IOException {
        String line = readLine(prompt);
        if (line == null) {
            return null;
        }
        line = line.trim();
        if (line.isEmpty()) {
            System.out.println("  No value entered.");
            return null;
        }
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException error) {
            System.out.println("  '" + line + "' is not a whole number.");
            return null;
        }
    }

    /** One cache under demonstration, with the counters shown in the menu. */
    private static final class Session {
        final String title;
        final LRUCache cache;
        long hits;
        long misses;
        long evictions;

        Session(String title, LRUCache cache) {
            this.title = title;
            this.cache = cache;
        }
    }
}
