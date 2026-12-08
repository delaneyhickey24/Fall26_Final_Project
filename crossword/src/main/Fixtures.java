package crossword.src.main;

import java.util.List;

/** Curated word bank plus a fixed seed, so demos and tests are reproducible. */
public final class Fixtures {
    private Fixtures() {}

    public static final int ROWS = 12, COLS = 12;
    public static final long SEED = 42L;

    public static final List<Clue> CLUES = List.of(
            new Clue("JAVA", "Language that runs on the JVM"),
            new Clue("STACK", "Last-in, first-out structure"),
            new Clue("TRIE", "Prefix tree"),
            new Clue("ARRAY", "Fixed-size indexed collection"),
            new Clue("GRID", "Rows and columns of cells"),
            new Clue("QUEUE", "First-in, first-out structure"),
            new Clue("HEAP", "Priority queue backing structure"));

    /** No shared letters, so the words can never cross. */
    public static final List<Clue> UNSOLVABLE = List.of(
            new Clue("ABC", "First three letters"),
            new Clue("XYZ", "Last three letters"));
}
