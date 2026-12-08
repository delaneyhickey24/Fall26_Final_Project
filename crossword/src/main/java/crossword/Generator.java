package crossword;
import java.util.*;

/**
 * Places every word via recursive backtracking, picking the most constrained word first.
 * Sound but not complete: every grid it produces is valid, but a false result means "no solution found",
 * not "none exists" (each step only tries the chosen word's currently legal spots, so a word that could
 * only attach through a word placed later is never tried). See docs/DESIGN.md, "Known limitations".
 */
public final class Generator {
    private final Grid grid;
    private final List<String> words;
    private final long seed;
    private Random rng;
    private final Deque<Placement> placed = new ArrayDeque<>();
    private final boolean mostConstrainedFirst;
    private long nodes, placementChecks; // operation counters, reset by solve()

    public Generator(int rows, int cols, Collection<String> rawWords, long seed) {
        this(rows, cols, rawWords, seed, true);
    }

    /** mostConstrainedFirst=false uses input order instead; kept only so the benchmark can show the trade-off. */
    Generator(int rows, int cols, Collection<String> rawWords, long seed, boolean mostConstrainedFirst) {
        this.grid = new Grid(rows, cols);
        this.words = normalize(rawWords);
        this.seed = seed;
        this.rng = new Random(seed);
        this.mostConstrainedFirst = mostConstrainedFirst;
    }

    /** Uppercases, requires A-Z and length >= 2, rejects duplicates. */
    static List<String> normalize(Collection<String> raw) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String w : raw) {
            String t = w == null ? "" : w.trim();
            // check BEFORE uppercasing: toUpperCase turns e.g. 'ß' into "SS", which would sneak through
            if (!t.matches("[A-Za-z]{2,}")) throw new IllegalArgumentException("invalid word: '" + w + "'");
            String u = t.toUpperCase(Locale.ROOT);
            if (!seen.add(u)) throw new IllegalArgumentException("duplicate word: " + u);
            out.add(u);
        }
        if (out.isEmpty()) throw new IllegalArgumentException("no words");
        return out;
    }

    /** @return true if every word was placed; false means no solution was found. */
    public boolean solve() {
        grid.clear(); // a second call must not see letters left by the first
        rng = new Random(seed); // ...nor a shifted random sequence, so solve() is repeatable
        placed.clear();
        nodes = 0;
        placementChecks = 0;
        return backtrack(words);
    }

    /** Recursive calls made by the last solve(). */
    public long nodesExpanded() { return nodes; }

    /** Calls to Grid.canPlace made by the last solve(). */
    public long placementChecks() { return placementChecks; }

    public Grid grid() { return grid; }

    /** Placements in the order they were made. */
    public List<Placement> placements() {
        List<Placement> list = new ArrayList<>(placed);
        Collections.reverse(list); // Deque used as a stack: head is newest
        return list;
    }

    List<Placement> legalPlacements(String word, boolean first) {
        List<Placement> out = new ArrayList<>();
        // first word: ACROSS only on a SQUARE grid, because transposing a solution gives a mirror image.
        // On a non-square grid the transpose has different dimensions, so both directions are needed.
        boolean acrossOnly = first && grid.rows() == grid.cols();
        for (Direction d : acrossOnly ? new Direction[]{Direction.ACROSS} : Direction.values())
            for (int r = 0; r < grid.rows(); r++)
                for (int c = 0; c < grid.cols(); c++) {
                    Placement p = new Placement(word, r, c, d);
                    placementChecks++;
                    if (grid.canPlace(p, !first)) out.add(p);
                }
        return out;
    }

    private boolean backtrack(List<String> remaining) {
        if (remaining.isEmpty()) return true;
        nodes++;
        boolean first = placed.isEmpty();

        // most-constrained-first: among words that CAN be placed now, take the one with the fewest options.
        // A word with zero options is not a dead end by itself: it may cross a word placed later.
        // Dead end only when no remaining word can be placed (the grid can no longer change).
        String bestWord = null;
        List<Placement> best = null;
        for (String w : remaining) {
            List<Placement> opts = legalPlacements(w, first);
            if (opts.isEmpty()) continue;
            if (best == null || (mostConstrainedFirst && opts.size() < best.size())) { best = opts; bestWord = w; }
            if (!mostConstrainedFirst) break; // input order: first word that can be placed
        }
        if (best == null) return false;

        List<String> next = new ArrayList<>(remaining);
        next.remove(bestWord);
        Collections.shuffle(best, rng); // seeded => reproducible

        for (Placement p : best) {
            List<int[]> changed = grid.place(p);
            placed.push(p);
            if (backtrack(next)) return true;
            placed.pop();
            grid.undo(changed);
        }
        return false;
    }
}