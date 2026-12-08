package crossword;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Rectangular letter grid. place() returns exactly the cells it filled, so undo() is exact. */
public class Grid {
    public static final char EMPTY = '\0';

    private final int rows, cols;
    private final char[][] cells;

    public Grid(int rows, int cols) {
        if (rows <= 0 || cols <= 0) throw new IllegalArgumentException("grid must be positive");
        this.rows = rows;
        this.cols = cols;
        this.cells = new char[rows][cols];
    }

    public int rows() { return rows; }
    public int cols() { return cols; }

    public boolean inBounds(int r, int c) { return r >= 0 && r < rows && c >= 0 && c < cols; }

    public char get(int r, int c) {
        if (!inBounds(r, c)) throw new IndexOutOfBoundsException("(" + r + "," + c + ")");
        return cells[r][c];
    }

    /** Out-of-bounds counts as not filled. */
    private boolean isFilled(int r, int c) { return inBounds(r, c) && cells[r][c] != EMPTY; }

    /**
     * Legal if: inside the grid, letters agree at crossings, no accidental adjacency,
     * not overlapping an existing word in the same direction, and (optionally) crosses something.
     */
    public boolean canPlace(Placement p, boolean requireCrossing) {
        int dr = p.dir().dr, dc = p.dir().dc, len = p.word().length();
        int endR = p.row() + (len - 1) * dr, endC = p.col() + (len - 1) * dc;
        if (!inBounds(p.row(), p.col()) || !inBounds(endR, endC)) return false;

        // cells just before and after the word must be empty (or off-grid)
        if (isFilled(p.row() - dr, p.col() - dc) || isFilled(endR + dr, endC + dc)) return false;

        int crossings = 0;
        for (int i = 0; i < len; i++) {
            int r = p.row() + i * dr, c = p.col() + i * dc;
            char cur = cells[r][c], ch = p.word().charAt(i);
            if (cur == EMPTY) {
                // perpendicular neighbours must be empty, else we'd form an accidental word
                if (isFilled(r + dc, c + dr) || isFilled(r - dc, c - dr)) return false;
            } else {
                if (cur != ch) return false;
                // a true crossing has nothing filled along OUR direction (that would be a same-direction overlap)
                if (isFilled(r - dr, c - dc) || isFilled(r + dr, c + dc)) return false;
                crossings++;
            }
        }
        if (crossings == len) return false; // fully overlaps existing letters
        return !requireCrossing || crossings >= 1;
    }

    /** Places the word (call canPlace first). Returns only the cells newly filled. */
    public List<int[]> place(Placement p) {
        List<int[]> changed = new ArrayList<>();
        for (int i = 0; i < p.word().length(); i++) {
            int r = p.row() + i * p.dir().dr, c = p.col() + i * p.dir().dc;
            if (cells[r][c] == EMPTY) {
                cells[r][c] = p.word().charAt(i);
                changed.add(new int[]{r, c});
            }
        }
        return changed;
    }

    public void undo(List<int[]> changed) {
        for (int[] rc : changed) cells[rc[0]][rc[1]] = EMPTY;
    }

    /** Empties every cell. */
    public void clear() {
        for (char[] row : cells) Arrays.fill(row, EMPTY);
    }

    /** Deep copy of the cells, handy for "undo restores exact state" tests. */
    public char[][] snapshot() {
        char[][] copy = new char[rows][];
        for (int r = 0; r < rows; r++) copy[r] = cells[r].clone();
        return copy;
    }

    @Override public String toString() {
        StringBuilder sb = new StringBuilder();
        for (char[] row : cells) {
            for (char ch : row) sb.append(ch == EMPTY ? '.' : ch).append(' ');
            sb.append('\n');
        }
        return sb.toString();
    }
}
