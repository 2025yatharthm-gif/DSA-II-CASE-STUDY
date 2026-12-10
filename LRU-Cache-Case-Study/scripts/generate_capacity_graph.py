"""Plot average runtime against cache capacity from a benchmark summary file.

By default this reads results/benchmark_summary.txt (the completed full
benchmark) and writes graphs/capacity_scaling.png, which is the figure used in
the report. The full summary file itself is only read, never modified.

Options allow the same chart to be produced from quick-mode data without
overwriting the full-run figure, for example:

    python3 scripts/generate_capacity_graph.py \
        --summary results/quick_benchmark_summary.txt \
        --outdir graphs/quick --prefix quick_ --operations 50000 \
        --label " (Quick Benchmark)"
"""

import argparse
import re
import sys
from pathlib import Path

try:
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
except ImportError:
    print("Error: Matplotlib is required. Install it with: python3 -m pip install matplotlib")
    sys.exit(1)


ROOT = Path(__file__).resolve().parent.parent
SUMMARY_PATH = ROOT / "results" / "benchmark_summary.txt"
GRAPH_DIR = ROOT / "graphs"
OUTPUT_NAME = "capacity_scaling.png"

LINE = re.compile(
    r"(\w+)\|(\d+)\|(\d+)\|(\w+)\s*\|\s*Average=(\d+) ns"
)


def parse_arguments():
    parser = argparse.ArgumentParser(
        description="Plot average runtime versus cache capacity from a summary file.")
    parser.add_argument("--summary", type=Path, default=None,
                        help="summary file to read (default: results/benchmark_summary.txt)")
    parser.add_argument("--outdir", type=Path, default=None,
                        help="output folder (default: graphs/)")
    parser.add_argument("--prefix", default="",
                        help="file-name prefix (default: none)")
    parser.add_argument("--workload", default="BALANCED",
                        help="workload to plot (default: BALANCED)")
    parser.add_argument("--operations", type=int, default=1000000,
                        help="operation count to plot (default: 1000000)")
    parser.add_argument("--label", default="",
                        help="text appended to the chart title")
    return parser.parse_args()


def load_averages(summary_path, workload, operations):
    if not summary_path.exists():
        print("Error: " + str(summary_path) + " does not exist.")
        print("Run: java -cp out Benchmark  (or QuickBenchmark)")
        sys.exit(1)

    averages = {}
    for line in summary_path.read_text(encoding="utf-8").splitlines():
        match = LINE.search(line)
        if not match:
            continue
        algorithm, capacity, count, line_workload, average_ns = match.groups()
        if line_workload != workload or int(count) != operations:
            continue
        averages[(algorithm, int(capacity))] = int(average_ns) / 1_000_000.0

    if not averages:
        print("Error: no rows for workload " + workload
              + " with " + str(operations) + " operations in " + str(summary_path))
        sys.exit(1)
    return averages


def main():
    args = parse_arguments()
    summary_path = args.summary or SUMMARY_PATH
    output_dir = args.outdir or GRAPH_DIR
    averages = load_averages(summary_path, args.workload, args.operations)
    capacities = sorted({capacity for _, capacity in averages})

    plt.figure(figsize=(10, 4.7))
    for algorithm, label in (("ListBasedLRU", "List-Based (ArrayList)"),
                             ("OptimizedLRU", "HashMap + Doubly Linked List")):
        runtimes = [averages[(algorithm, capacity)] for capacity in capacities]
        plt.plot(capacities, runtimes, marker="o", linewidth=2, label=label)

    plt.xscale("log")
    plt.yscale("log")
    plt.title("LRU Runtime vs Cache Capacity (" + f"{args.operations:,}"
              + " operations, " + args.workload.title() + " workload)" + args.label)
    plt.xlabel("Cache Capacity (log scale)")
    plt.ylabel("Average Runtime (ms, log scale)")
    plt.xticks(capacities, [f"{capacity:,}" for capacity in capacities])
    plt.grid(True, which="both", linestyle="--", alpha=0.6)
    plt.legend()
    plt.tight_layout()

    output_dir.mkdir(parents=True, exist_ok=True)
    output_path = output_dir / (args.prefix + OUTPUT_NAME)
    plt.savefig(output_path, dpi=160)
    plt.close()
    print("Generated: " + str(output_path))


if __name__ == "__main__":
    main()
