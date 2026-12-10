# Viva Demonstration Guide

Everything below is for demonstrating the LRU Cache case study. All commands are
run from the project folder:

```bash
cd "DSA-II CASE STUDY/LRU-Cache-Case-Study"
```

> **Important:** always run the commands from this folder. The Java programs
> write to `results/...` using relative paths, so running them from the parent
> folder silently creates a separate `results/` folder there.

Requirements: JDK 17 or newer (`javac -version`), Python 3 with Matplotlib only
for the graph scripts (`python3 -c "import matplotlib"`).

---

## 1. Compile

```bash
mkdir -p out
javac -d out src/*.java
```

This compiles every class, including the two demonstration programs added for
the viva (`LRUDemo`, `QuickBenchmark`).

## 2. Run the 11 tests

```bash
java -cp out TestCases
```

Expected final line: `Test summary: 11 PASS, 0 FAIL`. The full report is
rewritten to `results/test_results.txt`.

## 3. Run the interactive demonstration

```bash
java -cp out LRUDemo
```

On start-up it asks for:

1. the implementation — `1` HashMap + Doubly Linked List, `2` List-Based,
   `3` compare both side by side;
2. the cache capacity (`3` is a good choice for a demo).

The menu stays available by typing `?` at any time.

| Key | Action |
|---|---|
| `1` | `put(key, value)` – insert or update, entry becomes MRU |
| `2` | `get(key)` – read and mark as most recently used |
| `3` | `peek(key)` – read **without** changing recency |
| `4` | display the cache MRU → LRU |
| `5` | fill sample data (forces an eviction) |
| `6` | clear cache |
| `7` | change capacity (resets the cache) |
| `8` | switch implementation (resets the cache) |
| `9` | statistics: hits, misses, hit ratio, evictions |
| `0` | exit |

The display always shows the order the examiners need:

```text
  | capacity 3   size 3
  | contents: MRU -> [10=100] | [30=300] | [20=200] <- LRU
  | next eviction: key 20
  | hits 1   misses 0   evictions 0
```

### Scripted walkthrough: insertion, access, eviction

Select `1` (HashMap + DLL) and capacity `3`, then type these lines:

| Type | Meaning | Result on screen |
|---|---|---|
| `1`, `10`, `100` | `put(10, 100)` | `key 10 inserted at MRU` |
| `1`, `20`, `200` | `put(20, 200)` | order `[20] [10]` |
| `1`, `30`, `300` | `put(30, 300)` | order `[30] [20] [10]`, cache full |
| `2`, `10` | `get(10)` | `HIT, value = 100 (now MRU)`, order `[10] [30] [20]` |
| `1`, `40`, `400` | `put(40, 400)` | `cache was full -> evicted LRU key 20` |
| `3`, `20` | `peek(20)` | `not present` (proves the eviction) |
| `9` | statistics | 2 get calls, 1 hit, 1 miss, 2 evictions |

Because `get(10)` refreshed key 10, key **20** – not 30 – became the LRU and was
evicted. That single step is the clearest proof that the policy works.

Switch to capacity `0` (option `7`, then `0`) to show the documented edge case:
`put` stores nothing and the cache stays empty.

Tip: choose `3` (compare both) and repeat the same inputs. Both implementations
produce identical order, sizes and evictions, because they implement the same
`LRUCache` contract.

## 4. Run the quick benchmark

```bash
java -cp out QuickBenchmark
```

Takes a few seconds (about 5 s on this machine). It uses the same workload
generator, warm-up and correctness checks as the full benchmark, only with
smaller settings: capacities `100, 1000, 5000`, operation counts `20,000` and
`50,000`, three workloads, three repetitions per setting.

Outputs:

- `results/benchmark_results.csv` – every measured repetition, with
  `CorrectnessStatus` and a final `Mode` column set to `QUICK`.
- `results/quick_benchmark_summary.txt` – averages and medians, with an explicit
  banner stating that this is a reduced quick run.

The full benchmark's `results/benchmark_summary.txt` (the data used in the
report) is **never** modified. If a non-empty `benchmark_results.csv` already
exists, it is copied to `results/benchmark_results_backup_<timestamp>.csv`
before the new run.

> The **full** benchmark (`java -cp out Benchmark`) takes about 1–1.5 hours and
> overwrites the full-run summary, so do not run it before a viva.

## 5. Generate the graphs

Quick-run graphs (read the CSV produced above):

```bash
python3 scripts/generate_graphs.py
```

Because the CSV contains quick-mode rows, the script automatically writes to
`graphs/quick/` with a `quick_` prefix, leaving the report figures untouched:

- `graphs/quick/quick_lookup_comparison.png`
- `graphs/quick/quick_insertion_comparison.png`
- `graphs/quick/quick_overall_performance.png`

Capacity graph from the completed full benchmark summary (the one used in the
report):

```bash
python3 scripts/generate_capacity_graph.py
# writes graphs/capacity_scaling.png
```

Capacity graph from the quick summary (written separately):

```bash
python3 scripts/generate_capacity_graph.py \
    --summary results/quick_benchmark_summary.txt \
    --outdir graphs/quick --prefix quick_ \
    --operations 50000 --label " (Quick Benchmark)"
# writes graphs/quick/quick_capacity_scaling.png
```

## 6. Where everything is stored

| Path | Contents |
|---|---|
| `src/*.java` | all source files |
| `out/` | compiled `.class` files |
| `results/test_results.txt` | output of the 11 tests |
| `results/benchmark_results.csv` | quick-mode measured repetitions (`Mode=QUICK`) |
| `results/quick_benchmark_summary.txt` | quick-mode averages/medians |
| `results/benchmark_summary.txt` | completed full benchmark (report data, read-only) |
| `graphs/*.png` | figures used by the report and presentation |
| `graphs/quick/*.png` | figures generated from quick-mode data |
| `scripts/generate_graphs.py` | plots operation-count graphs from a CSV |
| `scripts/generate_capacity_graph.py` | plots runtime versus capacity from a summary |

## 7. Suggested 5-minute demonstration

| Time | Step |
|---|---|
| 0:00–0:40 | State the problem: fixed-capacity cache, evict the least recently used entry. Show `src/` and name the two designs behind `LRUCache`. |
| 0:40–1:15 | Compile, then run `TestCases` and point at `11 PASS, 0 FAIL`. Mention the differential test against `ReferenceLRU`. |
| 1:15–3:00 | Run `LRUDemo` with capacity 3 (compare mode). Insert 10, 20, 30; `get(10)`; insert 40 and point at `evicted LRU key 20`. Use `peek` to show a miss and explain `peek` does not change recency. |
| 3:00–4:00 | Run `QuickBenchmark` (seconds). Open `results/benchmark_results.csv` to show real measured rows and `PASS` correctness, then show `graphs/quick/quick_lookup_comparison.png`. |
| 4:00–5:00 | Explain the complexity table: GET/PUT `O(n)` versus `O(1)` average; why the map removes the scan; why the list version is still useful for teaching and tiny capacities. |

## 8. Troubleshooting

- **`ClassNotFoundException`** – compile first, and run with `-cp out` from the
  project folder.
- **`results` written to the wrong place** – you ran the program from the parent
  folder; `cd` into `LRU-Cache-Case-Study` first.
- **Graph script says the CSV does not exist or is empty** – run
  `java -cp out QuickBenchmark` first.
- **`-1` returned by `get`** – the project reserves `-1` as the miss marker
  (documented assumption). `peek` and the menu report presence separately.
- **Capacity 0** – nothing is stored by design; the demo says so explicitly.

## 9. Files added for the viva

| File | Purpose |
|---|---|
| `src/LRUDemo.java` | menu-driven demonstration of both caches |
| `src/QuickBenchmark.java` | short benchmark producing genuine measurements |
| `README_DEMO.md` | this guide |

Existing files were only touched in two minimal, behaviour-preserving ways:
`ListBasedLRU` and `OptimizedLRU` gained a read-only `peek` method (no change to
`get`/`put`), and five helper methods in `Benchmark` changed from `private` to
package-private so `QuickBenchmark` can reuse them instead of duplicating the
workload logic. Tests, `benchmark_summary.txt`, the report and the presentation
are unchanged.
