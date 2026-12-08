package crossword.src.main;


/** A word anchored at (row, col) running in a direction. */
public record Placement(String word, int row, int col, Direction dir) {}