package crossword.src.test;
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
}