"""Plot average runtime from a benchmark CSV.

Defaults reproduce the original behaviour: read results/benchmark_results.csv
and write graphs/lookup_comparison.png, graphs/insertion_comparison.png and
graphs/overall_performance.png.

When the CSV holds quick-benchmark rows (a "Mode" column containing QUICK) the
output is redirected to graphs/quick/ with a "quick_" prefix, so the figures
used by the report and presentation are never overwritten by a quick run. Both
places can be overridden with --outdir / --prefix.
"""

import argparse
import csv
import sys
from collections import defaultdict
from pathlib import Path

try:
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
except ImportError:
    print("Error: Matplotlib is required. Install it with: python3 -m pip install matplotlib")
    sys.exit(1)


ROOT = Path(__file__).resolve().parent.parent
CSV_PATH = ROOT / "results" / "benchmark_results.csv"
GRAPH_DIR = ROOT / "graphs"
QUICK_GRAPH_DIR = ROOT / "graphs" / "quick"

REQUIRED_COLUMNS = {"Algorithm", "CacheCapacity", "OperationCount", "Workload",
                    "Repetition", "RuntimeMilliseconds"}


def parse_arguments():
    parser = argparse.ArgumentParser(
        description="Plot benchmark CSV averages as PNG charts.")
    parser.add_argument("--csv", type=Path, default=None,
                        help="benchmark CSV to read (default: results/benchmark_results.csv)")
    parser.add_argument("--outdir", type=Path, default=None,
                        help="output folder (default: graphs/, or graphs/quick/ for quick data)")
    parser.add_argument("--prefix", default=None,
                        help="file-name prefix (default: 'quick_' for quick data, else none)")
    parser.add_argument("--label", default="",
                        help="text appended to every chart title, e.g. ' (Quick Benchmark)'")
    return parser.parse_args()


def load_rows(csv_path=None):
    path = csv_path or CSV_PATH
    if not path.exists():
        print("Error: " + str(path) + " does not exist.")
        print("Run: java -cp out Benchmark       (full run)")
        print("  or: java -cp out QuickBenchmark (quick run)")
        sys.exit(1)

    with path.open("r", newline="", encoding="utf-8") as file:
        reader = csv.DictReader(file)
        if not reader.fieldnames or not REQUIRED_COLUMNS.issubset(reader.fieldnames):
            print("Error: " + str(path) + " has an unexpected format.")
            sys.exit(1)
        return list(reader)


def average_runtime(rows, workload=None):
    grouped = defaultdict(list)
    for row in rows:
        if workload is not None and row["Workload"] != workload:
            continue
        key = (row["Algorithm"], int(row["OperationCount"]))
        grouped[key].append(float(row["RuntimeMilliseconds"]))

    result = {}
    algorithms = sorted({algorithm for algorithm, _ in grouped})
    for algorithm in algorithms:
        operation_counts = sorted(
            operation_count
            for alg, operation_count in grouped
            if alg == algorithm
        )
        runtimes = [
            sum(grouped[(algorithm, operation_count)]) /
            len(grouped[(algorithm, operation_count)])
            for operation_count in operation_counts
        ]
        result[algorithm] = (operation_counts, runtimes)
    return result


def plot_comparison(title, workload, ylabel, output_name, rows,
                    output_dir=GRAPH_DIR, prefix="", label=""):
    data = average_runtime(rows, workload)
    if not data:
        print("Error: no benchmark rows are available for " + title)
        return

    plt.figure(figsize=(9, 6))
    for algorithm in ("ListBasedLRU", "OptimizedLRU"):
        if algorithm not in data:
            continue
        operation_counts, runtimes = data[algorithm]
        plt.plot(operation_counts, runtimes, marker="o", linewidth=2,
                 label=algorithm)
    plt.title(title + label)
    plt.xlabel("Operation Count")
    plt.ylabel(ylabel)
    plt.legend()
    plt.grid(True, linestyle="--", alpha=0.6)
    plt.tight_layout()
    plt.savefig(output_dir / (prefix + output_name), dpi=160)
    plt.close()


def main():
    args = parse_arguments()
    rows = load_rows(args.csv)

    is_quick = any((row.get("Mode") or "").upper() == "QUICK" for row in rows)
    output_dir = args.outdir or (QUICK_GRAPH_DIR if is_quick else GRAPH_DIR)
    if args.prefix is not None:
        prefix = args.prefix
    else:
        prefix = "quick_" if is_quick else ""
    label = args.label
    if not label and is_quick:
        label = " - Quick Benchmark Mode"

    output_dir.mkdir(parents=True, exist_ok=True)
    if is_quick:
        print("Quick-benchmark data detected: writing to " + str(output_dir))

    plot_comparison("LRU Lookup Comparison", "LOOKUP_HEAVY",
                    "Average Runtime (ms)", "lookup_comparison.png",
                    rows, output_dir, prefix, label)
    plot_comparison("LRU Insertion Comparison", "INSERTION_HEAVY",
                    "Average Runtime (ms)", "insertion_comparison.png",
                    rows, output_dir, prefix, label)
    plot_comparison("Overall LRU Performance", None,
                    "Average Runtime (ms)", "overall_performance.png",
                    rows, output_dir, prefix, label)

    expected = [prefix + name for name in
                ("lookup_comparison.png", "insertion_comparison.png",
                 "overall_performance.png")]
    missing = [name for name in expected if not (output_dir / name).exists()]
    if missing:
        print("Error: failed to generate " + ", ".join(missing))
        sys.exit(1)
    print("Generated:")
    for name in expected:
        print("  " + str(output_dir / name))


if __name__ == "__main__":
    main()
