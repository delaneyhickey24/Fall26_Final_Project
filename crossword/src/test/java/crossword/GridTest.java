package crossword;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GridTest {
    @Test void boundaryPlacementAcceptedAndOnePastRejected() {
        Grid g = new Grid(3, 4);
        assertTrue(g.canPlace(new Placement("ABCD", 0, 0, Direction.ACROSS), false));
        assertFalse(g.canPlace(new Placement("ABCDE", 0, 0, Direction.ACROSS), false));
        assertFalse(g.canPlace(new Placement("ABC", 0, -1, Direction.ACROSS), false));
    }

    @Test void crossingConflictRejected() {
        Grid g = new Grid(5, 5);
        g.place(new Placement("CAT", 0, 0, Direction.ACROSS));
        assertFalse(g.canPlace(new Placement("DOG", 0, 1, Direction.DOWN), true)); // needs A at (0,1)
        assertTrue(g.canPlace(new Placement("AXE", 0, 1, Direction.DOWN), true));
    }

    @Test void undoRestoresExactState() {
        Grid g = new Grid(5, 5);
        g.place(new Placement("CAT", 0, 0, Direction.ACROSS));
        char[][] before = g.snapshot();
        List<int[]> changed = g.place(new Placement("AXE", 0, 1, Direction.DOWN));
        assertEquals(2, changed.size()); // shared 'A' not recorded
        g.undo(changed);
        assertTrue(Arrays.deepEquals(before, g.snapshot()));
        assertEquals('A', g.get(0, 1));
    }

    @Test void solvableFixture() {
        Generator gen = new Generator(10, 10, List.of("JAVA", "STACK", "TRIE", "ARRAY", "GRID"), 42L);
        assertTrue(gen.solve());
        assertEquals(5, gen.placements().size());
    }

    @Test void unsatisfiableFixtureReturnsFalse() {
        Generator gen = new Generator(6, 6, List.of("ABC", "XYZ"), 1L); // no shared letters
        assertFalse(gen.solve());
    }

    @Test void sameSeedSamePuzzle() {
        List<String> w = List.of("JAVA", "STACK", "TRIE", "ARRAY", "GRID");
        Generator a = new Generator(10, 10, w, 7L), b = new Generator(10, 10, w, 7L);
        a.solve(); b.solve();
        assertEquals(a.placements(), b.placements());
    }

    @Test void duplicatesAndBadCharsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Generator(5, 5, List.of("CAT", "cat"), 1L));
        assertThrows(IllegalArgumentException.class, () -> new Generator(5, 5, List.of("CAFÉ"), 1L));
    }

    @Test void parallelAdjacentWordRejected() {
        Grid g = new Grid(5, 5);
        g.place(new Placement("CAT", 0, 0, Direction.ACROSS));
        assertFalse(g.canPlace(new Placement("DOG", 1, 0, Direction.ACROSS), true)); // side by side forms 2-letter words
    }

    @Test void sameDirectionOverlapAndExtensionRejected() {
        Grid g = new Grid(5, 5);
        g.place(new Placement("CAT", 0, 0, Direction.ACROSS));
        assertFalse(g.canPlace(new Placement("AT", 0, 1, Direction.ACROSS), false));   // sits inside CAT
        assertFalse(g.canPlace(new Placement("TO", 0, 3, Direction.ACROSS), false));   // would extend CAT into CATTO
    }

    @Test void clearEmptiesTheGrid() {
        Grid g = new Grid(3, 3);
        g.place(new Placement("CAT", 0, 0, Direction.ACROSS));
        g.clear();
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) assertEquals(Grid.EMPTY, g.get(r, c));
    }

    @Test void invalidGridSizeRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Grid(0, 5));
        assertThrows(IndexOutOfBoundsException.class, () -> new Grid(2, 2).get(2, 0));
    }

    @Test void wordThatSwallowsAnExistingSameDirectionWordIsRejected() {
        Grid g = new Grid(5, 5);
        g.place(new Placement("CAT", 0, 1, Direction.ACROSS));
        assertFalse(g.canPlace(new Placement("SCAT", 0, 0, Direction.ACROSS), true)); // extends CAT to the left
        assertFalse(g.canPlace(new Placement("CATS", 0, 1, Direction.ACROSS), true)); // extends CAT to the right
    }
}