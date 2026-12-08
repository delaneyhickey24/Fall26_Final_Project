package crossword;

import java.util.*;

public final class Cli {
    private Cli() {}

    public static void main(String[] args) {
        long seed = Fixtures.SEED;
        if (args.length > 0) {
            try {
                seed = Long.parseLong(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("seed must be an integer");
                return;
            }
        }
        Optional<Puzzle> generated = Puzzle.generate(Fixtures.ROWS, Fixtures.COLS, Fixtures.CLUES, seed);
        if (generated.isEmpty()) {
            System.out.println("No solution: these words cannot all be placed in a "
                    + Fixtures.ROWS + "x" + Fixtures.COLS + " grid.");
            return;
        }
        run(generated.get(), new Scanner(System.in));
    }

    static void run(Puzzle puzzle, Scanner in) {
        System.out.println("=== " + Fixtures.TITLE + " ===\n");
        printHelp();
        show(puzzle);
        while (true) {
            System.out.print("> ");
            if (!in.hasNextLine()) return;
            String line = in.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] t = line.split("\\s+");
            try {
                switch (t[0].toLowerCase(Locale.ROOT)) {
                    case "quit", "exit" -> { return; }
                    case "help" -> printHelp();
                    case "show" -> show(puzzle);
                    case "clues" -> printClues(puzzle);
                    case "guess" -> {
                        need(t, 4, "guess <number> <A|D> <word>");
                        boolean ok = puzzle.guess(number(t[1]), dir(t[2]), t[3]);
                        System.out.println(ok ? "That entry is correct." : "Entered (not fully correct yet).");
                        show(puzzle);
                    }
                    case "hint" -> {
                        need(t, 3, "hint <number> <A|D>");
                        puzzle.revealLetter(number(t[1]), dir(t[2]));
                        show(puzzle);
                    }
                    case "reveal" -> {
                        need(t, 3, "reveal <number> <A|D>");
                        puzzle.revealWord(number(t[1]), dir(t[2]));
                        show(puzzle);
                    }
                    case "candidates" -> {
                        need(t, 3, "candidates <number> <A|D>");
                        System.out.println(puzzle.candidates(number(t[1]), dir(t[2])));
                    }
                    case "undo" -> {
                        puzzle.undo();
                        show(puzzle);
                    }
                    default -> System.out.println("Unknown command. Type 'help'.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
            if (puzzle.isComplete()) {
                System.out.println("Puzzle complete!");
                return;
            }
        }
    }

    private static void need(String[] t, int n, String usage) {
        if (t.length != n) throw new IllegalArgumentException("usage: " + usage);
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid clue number: " + s);
        }
    }

    private static Direction dir(String s) {
        return switch (s.toUpperCase(Locale.ROOT)) {
            case "A", "ACROSS" -> Direction.ACROSS;
            case "D", "DOWN" -> Direction.DOWN;
            default -> throw new IllegalArgumentException("direction must be A or D");
        };
    }

    private static void show(Puzzle p) {
        System.out.println(p.render());
        printClues(p);
        System.out.println("Hint points left: " + p.hintsLeft());
    }

    private static void printClues(Puzzle p) {
        for (Direction d : Direction.values()) {
            System.out.println(d == Direction.ACROSS ? "Across:" : "Down:");
            for (Puzzle.Entry e : p.entries())
                if (e.dir() == d) System.out.printf("  %2d. %s (%d)%n", e.number(), e.clue(), e.length());
        }
    }

    private static void printHelp() {
        System.out.println("""
                Commands:
                  guess     <Number of Clue>    <Across or Down>    <Your guess>    enter a word for clue n
                  hint      <Number of Clue>    <Across or Down>                    reveal one letter (1 hint point)
                  reveal    <Number of Clue>    <Across or Down>                    reveal the whole word (3 hint points)
                  candidates <Number of Clue>   <Across or Down>                    bank words that fit what you've entered
                  undo | show | clues | help | quit
                """);
    }
}