package crossword;

import java.util.*;

/**
 * Developer tool (not part of the game): counts operations done by Generator.solve().
 * Run with: java -cp target/classes crossword.Benchmark
 * Counts are deterministic for a given seed; milliseconds depend on the machine.
 */
public final class Benchmark {
    private Benchmark() {}

    private static final List<String> WORDS = Fixtures.CLUES.stream().map(Clue::answer).toList();
    private static final int SEEDS = 20;

    private record Result(boolean solved, long nodes, long checks, double ms) {}

    private static Result run(int rows, int cols, List<String> words, long seed, boolean mcv) {
        Generator g = new Generator(rows, cols, words, seed, mcv);
        long t0 = System.nanoTime();
        boolean ok = g.solve();
        return new Result(ok, g.nodesExpanded(), g.placementChecks(), (System.nanoTime() - t0) / 1e6);
    }

    private static double median(List<Double> xs) {
        List<Double> s = new ArrayList<>(xs);
        Collections.sort(s);
        return s.get(s.size() / 2);
    }

    private static void row(String label, int rows, int cols, List<String> words, boolean mcv) {
        List<Double> nodes = new ArrayList<>(), checks = new ArrayList<>(), ms = new ArrayList<>();
        int solved = 0;
        for (long seed = 1; seed <= SEEDS; seed++) {
            Result r = run(rows, cols, words, seed, mcv);
            if (r.solved()) solved++;
            nodes.add((double) r.nodes());
            checks.add((double) r.checks());
            ms.add(r.ms());
        }
        System.out.printf("| %-22s | %2d/%d | %9.0f | %12.0f | %8.2f |%n",
                label, solved, SEEDS, median(nodes), median(checks), median(ms));
    }

    private static void header(String title) {
        System.out.println("\n### " + title);
        System.out.println("| config                 | solved | nodes (median) | canPlace calls (median) | ms (median) |");
        System.out.println("|------------------------|--------|-----------|--------------|----------|");
    }

    public static void main(String[] args) {
        run(12, 12, WORDS, 1, true); // JIT warm-up, result ignored

        header("A. Grid size N x N, all 13 fixture words, most-constrained-first");
        for (int n : new int[]{12, 24, 48, 96}) row(n + "x" + n, n, n, WORDS, true);

        header("B. Word count W on a 12 x 12 grid, most-constrained-first");
        for (int w : new int[]{3, 5, 7, 9, 11, 13}) row(w + " words", 12, 12, WORDS.subList(0, w), true);

        header("C. Tighter grids, all 13 words, most-constrained-first (cost of failure)");
        for (int n : new int[]{8, 9, 10, 11}) row(n + "x" + n, n, n, WORDS, true);

        header("D. Ordering heuristic, 13 words on 12 x 12");
        row("most-constrained-first", 12, 12, WORDS, true);
        row("input order", 12, 12, WORDS, false);

        header("E. Ordering heuristic, 13 words on 16 x 16");
        row("most-constrained-first", 16, 16, WORDS, true);
        row("input order", 16, 16, WORDS, false);
    }
}