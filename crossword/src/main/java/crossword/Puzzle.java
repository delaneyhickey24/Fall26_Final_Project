package crossword;
import java.util.*;

/**
 * A generated puzzle plus player state.
 * The answer key and the player grid are separate; nothing here prints the answers.
 *
 * Rules:
 *  - Clue numbers go left-to-right, top-to-bottom over start cells; an across and a down word
 *    starting in the same cell share one number.
 *  - A guess must be letters A-Z and exactly as long as the entry. Wrong guesses are allowed
 *    (they overwrite those cells); completion needs every cell correct.
 *  - Hints: a budget of 3 points. revealLetter costs 1, revealWord costs 3. Undo does not refund hints.
 */
public final class Puzzle {
    public static final int HINT_BUDGET = 3, LETTER_COST = 1, WORD_COST = 3;

    /** Public clue info only: no answer text. */
    public record Entry(int number, int row, int col, Direction dir, int length, String clue) {}

    private final int rows, cols;
    private final char[][] answer;
    private char[][] player;
    private final int[][] numberAt;
    private final List<Entry> entries;
    // A simple list is enough for this small word bank. Each candidate is
    // checked against the letters currently entered by the player.
    private final List<String> bank = new ArrayList<>();
    private final Deque<char[][]> undoStack = new ArrayDeque<>();
    private int hintsLeft = HINT_BUDGET;

    /** @return the puzzle, or empty if no way of placing all the words was found ("no solution found"). */
    public static Optional<Puzzle> generate(int rows, int cols, List<Clue> clues, long seed) {
        if (clues == null) throw new IllegalArgumentException("no clues");
        for (Clue c : clues) {
            if (c == null) throw new IllegalArgumentException("null clue");
            if (c.text() == null || c.text().isBlank()) throw new IllegalArgumentException("blank clue for " + c.answer());
        }
        List<String> norm = Generator.normalize(clues.stream().map(Clue::answer).toList());
        Generator gen = new Generator(rows, cols, norm, seed);
        if (!gen.solve()) return Optional.empty();
        Map<String, String> clueByWord = new HashMap<>();
        for (int i = 0; i < norm.size(); i++) clueByWord.put(norm.get(i), clues.get(i).text().trim());
        return Optional.of(new Puzzle(gen.placements(), clueByWord));
    }

    private Puzzle(List<Placement> placements, Map<String, String> clueByWord) {
        int minR = Integer.MAX_VALUE, minC = Integer.MAX_VALUE, maxR = -1, maxC = -1;
        for (Placement p : placements) {
            int len = p.word().length();
            minR = Math.min(minR, p.row());
            minC = Math.min(minC, p.col());
            maxR = Math.max(maxR, p.row() + (len - 1) * p.dir().dr);
            maxC = Math.max(maxC, p.col() + (len - 1) * p.dir().dc);
        }
        rows = maxR - minR + 1; // crop the grid to the words' bounding box
        cols = maxC - minC + 1;
        answer = new char[rows][cols];
        player = new char[rows][cols];
        numberAt = new int[rows][cols];

        TreeSet<Integer> starts = new TreeSet<>();
        for (Placement p : placements) {
            int r0 = p.row() - minR, c0 = p.col() - minC;
            starts.add(r0 * cols + c0);
            for (int i = 0; i < p.word().length(); i++)
                answer[r0 + i * p.dir().dr][c0 + i * p.dir().dc] = p.word().charAt(i);
        }
        int n = 1;
        for (int key : starts) numberAt[key / cols][key % cols] = n++;

        List<Entry> list = new ArrayList<>();
        for (Placement p : placements) {
            int r0 = p.row() - minR, c0 = p.col() - minC;
            list.add(new Entry(numberAt[r0][c0], r0, c0, p.dir(), p.word().length(), clueByWord.get(p.word())));
        }
        list.sort(Comparator.comparingInt(Entry::number).thenComparing(Entry::dir));
        entries = List.copyOf(list);
        bank.addAll(clueByWord.keySet());
    }

    public int rows() { return rows; }
    public int cols() { return cols; }
    public List<Entry> entries() { return entries; }
    public int hintsLeft() { return hintsLeft; }

    /** Enters a guess. Returns true if that entry is now fully correct. */
    public boolean guess(int number, Direction dir, String text) {
        Entry e = find(number, dir);
        String t = text == null ? "" : text.trim();
        if (!t.matches("[A-Za-z]+")) throw new IllegalArgumentException("guess must contain only letters A-Z");
        if (t.length() != e.length())
            throw new IllegalArgumentException("expected " + e.length() + " letters, got " + t.length());
        pushUndo();
        String g = t.toUpperCase(Locale.ROOT);
        for (int i = 0; i < e.length(); i++) player[e.row() + i * dir.dr][e.col() + i * dir.dc] = g.charAt(i);
        return isEntryCorrect(e);
    }

    /** Reveals the first wrong or empty letter of an entry. Costs LETTER_COST. */
    public void revealLetter(int number, Direction dir) {
        Entry e = find(number, dir);
        spend(LETTER_COST);
        for (int i = 0; i < e.length(); i++) {
            int r = e.row() + i * dir.dr, c = e.col() + i * dir.dc;
            if (player[r][c] != answer[r][c]) {
                pushUndo();
                player[r][c] = answer[r][c];
                hintsLeft -= LETTER_COST;
                return;
            }
        }
        throw new IllegalArgumentException("that entry is already correct");
    }

    /** Reveals a whole entry. Costs WORD_COST. */
    public void revealWord(int number, Direction dir) {
        Entry e = find(number, dir);
        spend(WORD_COST);
        pushUndo();
        for (int i = 0; i < e.length(); i++) {
            int r = e.row() + i * dir.dr, c = e.col() + i * dir.dc;
            player[r][c] = answer[r][c];
        }
        hintsLeft -= WORD_COST;
    }

    /** Restores the player grid to before the last guess/reveal (hints are not refunded). */
    public void undo() {
        if (undoStack.isEmpty()) throw new IllegalStateException("nothing to undo");
        player = undoStack.pop();
    }

    /** True only when every answer cell holds the correct letter. */
    public boolean isComplete() {
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (answer[r][c] != player[r][c]) return false;
        return true;
    }

    /**
     * Bank words that fit the letters currently entered for this entry.
     * Note: this is a free helper, so when only one bank word has the right length it effectively gives the answer.
     */
    public List<String> candidates(int number, Direction dir) {
        Entry e = find(number, dir);
        StringBuilder pat = new StringBuilder();
        for (int i = 0; i < e.length(); i++) {
            char ch = player[e.row() + i * dir.dr][e.col() + i * dir.dc];
            pat.append(ch == 0 ? '_' : ch);
        }
        List<String> matches = new ArrayList<>();
        for (String word : bank) {
            if (fitsPattern(word, pat)) matches.add(word);
        }
        return matches;
    }

    /** Returns true when a word has the same length and matches every known letter. */
    private static boolean fitsPattern(String word, CharSequence pattern) {
        if (word.length() != pattern.length()) return false;
        for (int i = 0; i < word.length(); i++) {
            char wanted = pattern.charAt(i);
            if (wanted != '_' && wanted != word.charAt(i)) return false;
        }
        return true;
    }

    /** Player-facing grid: numbers on start cells, '_' for empty, '#' for blocked. Never shows answers. */
    public String render() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (answer[r][c] == 0) { sb.append("  # "); continue; }
                String num = numberAt[r][c] > 0 ? String.valueOf(numberAt[r][c]) : "";
                sb.append(String.format("%2s", num)).append(player[r][c] == 0 ? '_' : player[r][c]).append(' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    // package-private for tests only
    String answerOf(int number, Direction dir) {
        Entry e = find(number, dir);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < e.length(); i++) sb.append(answer[e.row() + i * dir.dr][e.col() + i * dir.dc]);
        return sb.toString();
    }

    private Entry find(int number, Direction dir) {
        for (Entry e : entries) if (e.number() == number && e.dir() == dir) return e;
        throw new IllegalArgumentException("no " + dir + " entry numbered " + number);
    }

    private boolean isEntryCorrect(Entry e) {
        for (int i = 0; i < e.length(); i++) {
            int r = e.row() + i * e.dir().dr, c = e.col() + i * e.dir().dc;
            if (player[r][c] != answer[r][c]) return false;
        }
        return true;
    }

    private void spend(int cost) {
        if (hintsLeft < cost) throw new IllegalStateException("not enough hint points (" + hintsLeft + " left, need " + cost + ")");
    }

    private void pushUndo() {
        char[][] copy = new char[rows][];
        for (int r = 0; r < rows; r++) copy[r] = player[r].clone();
        undoStack.push(copy);
    }
}