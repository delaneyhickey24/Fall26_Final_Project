package crossword;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

/** Integration tests: drive Cli.run with scripted input and inspect what it prints. */
class CliTest {
    private static String normalize(String s) { return s.replace("\r\n", "\n"); }

    private static String runScript(String input) {
        Puzzle p = Puzzle.generate(Fixtures.ROWS, Fixtures.COLS, Fixtures.CLUES, Fixtures.SEED).orElseThrow();
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
            Cli.run(p, new Scanner(input));
        } finally {
            System.setOut(original);
        }
        return normalize(bytes.toString(StandardCharsets.UTF_8));
    }

    @Test void sampleSessionMatchesSavedOutput() throws IOException {
        String input = Files.readString(Path.of("data/sample-session-input.txt"), StandardCharsets.UTF_8);
        String expected = normalize(Files.readString(Path.of("data/sample-session-output.txt"), StandardCharsets.UTF_8));
        assertEquals(expected, runScript(input));
    }

    @Test void invalidInputPrintsErrorsAndKeepsRunning() {
        String out = runScript("frobnicate\nguess 8 A PEET\nguess x A PEETA\nguess 8 Q PEETA\nguess 99 A PEETA\nquit\n");
        assertTrue(out.contains("Unknown command"));
        assertTrue(out.contains("Error: expected 5 letters, got 4"));
        assertTrue(out.contains("Error: invalid clue number: x"));
        assertTrue(out.contains("Error: direction must be A or D"));
        assertTrue(out.contains("Error: no ACROSS entry numbered 99"));
        assertFalse(out.contains("Puzzle complete!"));
    }

    @Test void hintBudgetErrorIsReportedNotThrown() {
        String out = runScript("reveal 13 A\nreveal 7 D\nquit\n");
        assertTrue(out.contains("Hint points left: 0"));
        assertTrue(out.contains("Error: not enough hint points (0 left, need 3)"));
    }

    @Test void endOfInputEndsTheSessionCleanly() {
        String out = runScript("show\n");
        assertFalse(out.contains("Puzzle complete!"));
        assertTrue(out.contains("Hint points left: 3"));
    }
}