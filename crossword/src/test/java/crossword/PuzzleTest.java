package crossword;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PuzzleTest {
    private Puzzle fixture() {
        return Puzzle.generate(Fixtures.ROWS, Fixtures.COLS, Fixtures.CLUES, Fixtures.SEED).orElseThrow();
    }

    private void fillAll(Puzzle p) {
        for (Puzzle.Entry e : p.entries()) p.guess(e.number(), e.dir(), p.answerOf(e.number(), e.dir()));
    }

    @Test void fixtureHasAtLeastFiveEntries() {
        assertTrue(fixture().entries().size() >= 5);
    }

    @Test void unsatisfiableBankReturnsEmpty() {
        assertTrue(Puzzle.generate(6, 6, Fixtures.UNSOLVABLE, 1L).isEmpty());
    }

    @Test void sameSeedSamePuzzle() {
        assertEquals(fixture().render(), fixture().render());
        assertEquals(fixture().entries(), fixture().entries());
    }

    @Test void fullSolveIsComplete() {
        Puzzle p = fixture();
        assertFalse(p.isComplete());
        fillAll(p);
        assertTrue(p.isComplete());
    }

    @Test void oneWrongCellIsNotComplete() {
        Puzzle p = fixture();
        fillAll(p);
        Puzzle.Entry e = p.entries().get(0);
        String right = p.answerOf(e.number(), e.dir());
        String wrong = (right.charAt(0) == 'Z' ? 'Y' : 'Z') + right.substring(1);
        p.guess(e.number(), e.dir(), wrong);
        assertFalse(p.isComplete());
        p.guess(e.number(), e.dir(), right);
        assertTrue(p.isComplete());
    }

    @Test void badGuessesRejected() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        assertThrows(IllegalArgumentException.class, () -> p.guess(e.number(), e.dir(), "X"));
        assertThrows(IllegalArgumentException.class, () -> p.guess(e.number(), e.dir(), "A".repeat(e.length()) + "A"));
        assertThrows(IllegalArgumentException.class, () -> p.guess(e.number(), e.dir(), "1".repeat(e.length())));
        assertThrows(IllegalArgumentException.class, () -> p.guess(e.number(), e.dir(), "É".repeat(e.length())));
        assertThrows(IllegalArgumentException.class, () -> p.guess(e.number(), e.dir(), null));
        assertThrows(IllegalArgumentException.class, () -> p.guess(999, Direction.ACROSS, "AB"));
    }

    @Test void undoRestoresPreviousState() {
        Puzzle p = fixture();
        String before = p.render();
        Puzzle.Entry e = p.entries().get(0);
        p.guess(e.number(), e.dir(), p.answerOf(e.number(), e.dir()));
        assertNotEquals(before, p.render());
        p.undo();
        assertEquals(before, p.render());
        assertThrows(IllegalStateException.class, p::undo);
    }

    @Test void hintBudgetEnforced() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        for (int i = 0; i < Puzzle.HINT_BUDGET; i++) p.revealLetter(e.number(), e.dir());
        assertEquals(0, p.hintsLeft());
        assertThrows(IllegalStateException.class, () -> p.revealLetter(e.number(), e.dir()));
        assertThrows(IllegalStateException.class, () -> p.revealWord(e.number(), e.dir()));
    }

    @Test void revealWordCostsThreeAndFillsEntry() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        p.revealWord(e.number(), e.dir());
        assertEquals(Puzzle.HINT_BUDGET - Puzzle.WORD_COST, p.hintsLeft());
        assertTrue(p.guess(e.number(), e.dir(), p.answerOf(e.number(), e.dir())));
    }

    @Test void freshRenderHidesAnswers() {
        assertFalse(fixture().render().matches("(?s).*[A-Za-z].*"));
    }

    @Test void candidatesIncludeTheAnswer() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        assertTrue(p.candidates(e.number(), e.dir()).contains(p.answerOf(e.number(), e.dir())));
    }

    @Test void duplicateAndBlankClueInputRejected() {
        assertThrows(IllegalArgumentException.class, () -> Puzzle.generate(6, 6,
                List.of(new Clue("CAT", "a"), new Clue("cat", "b")), 1L));
        assertThrows(IllegalArgumentException.class, () -> Puzzle.generate(6, 6,
                List.of(new Clue("CAT", " ")), 1L));
    }

    @Test void nullClueAndNullListRejected() {
        assertThrows(IllegalArgumentException.class, () -> Puzzle.generate(6, 6,
                java.util.Arrays.asList((Clue) null), 1L));
        assertThrows(IllegalArgumentException.class, () -> Puzzle.generate(6, 6, null, 1L));
        assertThrows(IllegalArgumentException.class, () -> Puzzle.generate(6, 6, List.of(), 1L));
    }

    @Test void hintsAreNotRefundedByUndo() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        p.revealLetter(e.number(), e.dir());
        p.undo();
        assertEquals(Puzzle.HINT_BUDGET - Puzzle.LETTER_COST, p.hintsLeft());
    }

    @Test void revealLetterFillsFirstWrongCellOnly() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        String ans = p.answerOf(e.number(), e.dir());
        p.revealLetter(e.number(), e.dir());
        // the entry is not complete after one letter, but the first letter now matches
        assertFalse(p.guess(e.number(), e.dir(), ans.charAt(0) + "Q".repeat(e.length() - 1)));
    }

    @Test void differentSeedsGiveDifferentPuzzlesWhenTheGridHasRoom() {
        // On the tight 12x12 fixture the layout is almost forced, so use a roomier grid here.
        java.util.Set<String> layouts = new java.util.HashSet<>();
        for (long seed = 1; seed <= 10; seed++)
            layouts.add(Puzzle.generate(20, 20, Fixtures.CLUES, seed).orElseThrow().entries().toString());
        assertTrue(layouts.size() > 1);
    }

    @Test void candidatesNarrowToWordsMatchingEnteredLetters() {
        Puzzle p = fixture();
        Puzzle.Entry e = p.entries().get(0);
        String ans = p.answerOf(e.number(), e.dir());
        p.revealLetter(e.number(), e.dir());
        for (String w : p.candidates(e.number(), e.dir())) assertEquals(ans.charAt(0), w.charAt(0));
        assertTrue(p.candidates(e.number(), e.dir()).contains(ans));
        p.guess(e.number(), e.dir(), "Q".repeat(e.length()));
        assertTrue(p.candidates(e.number(), e.dir()).isEmpty());
    }
}