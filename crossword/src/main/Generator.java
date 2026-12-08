package crossword.src.main;

import java.util.*;

/** Places every word via recursive backtracking, picking the most constrained word first. */
public final class Generator {
    private final Grid grid;
    private final List<String> words;
    private final Random rng;
    private final Deque<Placement> placed = new ArrayDeque<>();

    public Generator(int rows, int cols, Collection<String> rawWords, long seed) {
        this.grid = new Grid(rows, cols);
        this.words = normalize(rawWords);
        this.rng = new Random(seed);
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

    /** @return true if every word was placed; false means "no solution". */
    public boolean solve() {
        placed.clear();
        return backtrack(words);
    }

    public Grid grid() { return grid; }

    /** Placements in the order they were made. */
    public List<Placement> placements() {
        List<Placement> list = new ArrayList<>(placed);
        Collections.reverse(list); // Deque used as a stack: head is newest
        return list;
    }

    List<Placement> legalPlacements(String word, boolean first) {
        List<Placement> out = new ArrayList<>();
        // first word: ACROSS only, avoids mirror-image duplicates
        for (Direction d : first ? new Direction[]{Direction.ACROSS} : Direction.values())
            for (int r = 0; r < grid.rows(); r++)
                for (int c = 0; c < grid.cols(); c++) {
                    Placement p = new Placement(word, r, c, d);
                    if (grid.canPlace(p, !first)) out.add(p);
                }
        return out;
    }

    private boolean backtrack(List<String> remaining) {
        if (remaining.isEmpty()) return true;
        boolean first = placed.isEmpty();

        // most-constrained-first: among words that CAN be placed now, take the one with the fewest options.
        // A word with zero options is not a dead end by itself: it may cross a word placed later.
        // Dead end only when no remaining word can be placed (the grid can no longer change).
        String bestWord = null;
        List<Placement> best = null;
        for (String w : remaining) {
            List<Placement> opts = legalPlacements(w, first);
            if (opts.isEmpty()) continue;
            if (best == null || opts.size() < best.size()) { best = opts; bestWord = w; }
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
