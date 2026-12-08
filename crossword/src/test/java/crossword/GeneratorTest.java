package crossword;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GeneratorTest {
    @Test void oneWordPuzzle() {
        Generator g = new Generator(3, 5, java.util.List.of("HELLO"), 1L);
        assertTrue(g.solve());
        assertEquals(1, g.placements().size());
    }

    @Test void everyPlacedWordReadsBackFromTheGrid() {
        Generator g = new Generator(Fixtures.ROWS, Fixtures.COLS,
                Fixtures.CLUES.stream().map(Clue::answer).toList(), Fixtures.SEED);
        assertTrue(g.solve());
        assertTrue(g.placements().size() >= 5);
        for (Placement p : g.placements())
            for (int i = 0; i < p.word().length(); i++)
                assertEquals(p.word().charAt(i), g.grid().get(p.row() + i * p.dir().dr, p.col() + i * p.dir().dc));
    }

    @Test void failedSolveLeavesEmptyGrid() {
        Generator g = new Generator(6, 6, java.util.List.of("ABC", "XYZ"), 1L);
        assertFalse(g.solve());
        for (int r = 0; r < 6; r++)
            for (int c = 0; c < 6; c++) assertEquals(Grid.EMPTY, g.grid().get(r, c));
    }

    @Test void wordLongerThanGridHasNoSolution() {
        assertFalse(new Generator(3, 3, java.util.List.of("TOOLONG"), 1L).solve());
    }

    @Test void solvingTwiceGivesTheSameGridAsSolvingOnce() {
        Generator once = new Generator(8, 8, java.util.List.of("CAT", "ACE", "TEA"), 3L);
        Generator twice = new Generator(8, 8, java.util.List.of("CAT", "ACE", "TEA"), 3L);
        assertTrue(once.solve());
        assertTrue(twice.solve());
        assertTrue(twice.solve());
        assertEquals(once.grid().toString(), twice.grid().toString());
        assertEquals(once.placements(), twice.placements());
    }

    @Test void nonSquareGridCanHoldAWordThatOnlyFitsVertically() {
        Generator g = new Generator(3, 1, java.util.List.of("CAT"), 1L);
        assertTrue(g.solve());
        assertEquals(Direction.DOWN, g.placements().get(0).dir());
    }

    @Test void operationCountersAreRecorded() {
        Generator g = new Generator(Fixtures.ROWS, Fixtures.COLS,
                Fixtures.CLUES.stream().map(Clue::answer).toList(), Fixtures.SEED);
        assertTrue(g.solve());
        assertTrue(g.nodesExpanded() >= Fixtures.CLUES.size()); // at least one node per placed word
        assertTrue(g.placementChecks() > g.nodesExpanded());
    }

    @Test void tooShortAndEmptyWordListsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Generator(5, 5, java.util.List.of("A"), 1L));
        assertThrows(IllegalArgumentException.class, () -> new Generator(5, 5, java.util.List.of(), 1L));
    }

    /** Every maximal run of 2+ letters in a row or column must be exactly one placed word, and nothing else. */
    @Test void gridContainsNoAccidentalWords() {
        java.util.List<String> words = Fixtures.CLUES.stream().map(Clue::answer).toList();
        for (int size : new int[]{12, 16, 20})
            for (long seed = 1; seed <= 10; seed++) {
                Generator gen = new Generator(size, size, words, seed);
                assertTrue(gen.solve());
                Grid grid = gen.grid();
                java.util.Set<Placement> found = new java.util.HashSet<>();
                for (Direction d : Direction.values()) {
                    for (int r = 0; r < size; r++)
                        for (int c = 0; c < size; c++) {
                            boolean startsRun = grid.get(r, c) != Grid.EMPTY
                                    && !(grid.inBounds(r - d.dr, c - d.dc) && grid.get(r - d.dr, c - d.dc) != Grid.EMPTY);
                            if (!startsRun) continue;
                            StringBuilder sb = new StringBuilder();
                            for (int rr = r, cc = c; grid.inBounds(rr, cc) && grid.get(rr, cc) != Grid.EMPTY; rr += d.dr, cc += d.dc)
                                sb.append(grid.get(rr, cc));
                            if (sb.length() >= 2) found.add(new Placement(sb.toString(), r, c, d));
                        }
                }
                assertEquals(new java.util.HashSet<>(gen.placements()), found);
            }
    }
}