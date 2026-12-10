# LRU Cache Case Study

## Project Overview
This project implements and compares two Least Recently Used (LRU) cache designs in Java:

1. **List-Based LRU**: `ArrayList<Record>` stores records in MRU-to-LRU order.
2. **HashMap + Custom Doubly Linked List**: a `HashMap<Integer, Node>` provides key lookup and a hand-built doubly linked list provides O(1) recency updates.

The project includes automated tests, a reference implementation, a reproducible benchmark, and Matplotlib graphs.

## Problem Definition
An LRU cache has a fixed capacity and removes the least recently used key when it must insert a new key beyond its capacity. `get(key)` returns the cached value and makes it most recently used; a missing key returns `-1`. `put(key, value)` inserts or updates a key and changes that key's recency.

## Real-World Scenario
LRU caches are used in operating systems, database buffer pools, web caches, and application memoization. For example, a browser can retain frequently visited page resources while evicting old resources when memory is full.

## Input and Output
- Java API: `get(int key)`, `put(int key, int value)`, `size()`, `getCapacity()`.
- Missing `get` keys return `-1`.
- Negative capacity throws `IllegalArgumentException`.
- Capacity zero disables storage.
- Test output is written to `results/test_results.txt`.
- Benchmark output is written to `results/benchmark_results.csv`.

## Assumptions and Constraints
- Keys and values are Java integers.
- Capacity is non-negative.
- Failed get operations do not alter recency.
- The independent reference implementation uses `LinkedHashMap` access order for oracle checking.
- Core code uses only standard Java libraries.

## Data Structures
The baseline uses `ArrayList<Record>`. The optimized implementation uses:
- `HashMap<Integer, Node>` for average O(1) lookup.
- Sentinelled doubly linked list nodes for recency.
- The head side is most recently used; the tail side is least recently used.

## List-Based Algorithm
The list stores MRU at index zero and LRU at the last index.
- GET scans the list, removes a match, and inserts it at the front.
- PUT scans for an existing key, replaces it, and moves it to the front.
- For a new key, the record is inserted at the front. If the capacity is exceeded, the last record is removed.

## Optimized Algorithm
- GET performs a HashMap lookup. A hit moves the node to the front.
- PUT updates or creates a node. A new node is placed at the front and inserted in the map.
- When size exceeds capacity, `removeLRU()` removes the tail predecessor and deletes its key from the map.

## Pseudocode

### List-Based
```text
GET(key):
  scan records from front to back
  if key found:
    remove record
    insert record at front
    return value
  return -1

PUT(key, value):
  if capacity == 0: return
  scan for key
  if found: remove old record
  insert new record at front
  if size > capacity: remove last record
```

### HashMap + Doubly Linked List
```text
GET(key):
  node = map.get(key)
  if node is null: return -1
  move node to front
  return node.value

PUT(key, value):
  if capacity == 0: return
  if key exists:
    update value
    move node to front
  else:
    create node
    add node to front
    map.put(key, node)
  if map.size() > capacity:
    lru = remove tail predecessor
    map.remove(lru.key)
```

## Correctness Invariants
1. A key appears once in the cache.
2. The HashMap size equals the linked-list data-node count.
3. DLL order is MRU to LRU.
4. Size never exceeds capacity.
5. Successful GET moves the key to the front.
6. Updating a key changes its value and moves it to the front.
7. Failed GET leaves recency unchanged.

## Complexity Comparison

| Operation | List-Based | HashMap + DLL |
|---|---|---|
| GET | O(n) | O(1) average |
| PUT | O(n) | O(1) average |
| EVICTION | O(1) | O(1) |
| SPACE | O(C) | O(C) |

The optimized implementation is expected to perform better as capacity increases because it avoids scanning the cache. It may perform poorly relative to a simpler structure in memory-constrained environments or workloads dominated by a very tiny working set, where HashMap and node allocation overhead can outweigh lookup savings.

## Project Structure
```text
LRU-Cache-Case-Study/
├── src/
├── results/
├── graphs/
├── scripts/
├── README.md
└── .gitignore
```

## Compilation
Run from the project root:
```bash
mkdir -p out
javac -d out src/*.java
```

## Execution
Run automated tests:
```bash
java -cp out TestCases
```

Run benchmarks:
```bash
java -cp out Benchmark
```

Generate graphs:
```bash
python3 scripts/generate_graphs.py
```

## Viva Demonstration
`README_DEMO.md` describes a menu-driven console demonstration (`java -cp out LRUDemo`),
a quick benchmark mode (`java -cp out QuickBenchmark`) and a five-minute
demonstration sequence. The viva programs reuse the existing cache classes and
benchmark helpers; `results/benchmark_summary.txt` is read-only for them.

## Testing
Tests cover normal, boundary, recency, stress, invalid-input, and fixed-seed randomized oracle cases. `TestCases` prints PASS/FAIL lines and exports the complete report to `results/test_results.txt`. No failed assertion is silently ignored.

## Benchmarking
The benchmark tests capacities `100`, `1000`, `10000`, `50000`, and `100000`; operation counts `100000`, `500000`, and `1000000`; five workload types; and five repetitions.

Operation sequences are pre-generated and reused for both algorithms. The JVM is warmed before each measured setting. Runtime uses `System.nanoTime()`, throughput is reported, and correctness is validated outside the timing loop.

Average and median values are summarized in `results/benchmark_summary.txt`. Raw measured repetitions are in `results/benchmark_results.csv`.

Benchmark timing is affected by JVM warm-up, garbage collection, CPU scheduling, and system load. A noisy timing result does not prove that one implementation is always faster.

## Graph Generation
`scripts/generate_graphs.py` reads only `results/benchmark_results.csv`. It generates:
- `graphs/lookup_comparison.png`
- `graphs/insertion_comparison.png`
- `graphs/overall_performance.png`

It exits with an informative error if the CSV is missing or invalid.

`scripts/generate_capacity_graph.py` reads the averaged runtimes in
`results/benchmark_summary.txt` and generates `graphs/capacity_scaling.png`
(average runtime versus cache capacity for the balanced workload at 1,000,000
operations). Run it after the benchmark with:
```bash
python3 scripts/generate_capacity_graph.py
```

## Known Limitations
- HashMap lookup and LinkedList operations have average rather than worst-case O(1) guarantees.
- Java virtual-machine heap measurements are not exact cache memory measurements.
- Benchmark output depends on the host CPU and runtime environment.
- Integer overflow is possible for benchmark operation counters or throughput calculations on extremely large runs.
