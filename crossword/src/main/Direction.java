package crossword.src.main;

public class Direction {
    ACROSS(0,1), DOWN(1, 0);

    public final int dr, dc;

    Direction(int dr, int dc) {
        this.dr = dr;
        this.dc = dc;
    }
}
