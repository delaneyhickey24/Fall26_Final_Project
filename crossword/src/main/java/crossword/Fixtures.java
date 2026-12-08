package crossword;

import java.util.List;

/** Curated word bank plus a fixed seed, so demos and tests are reproducible. */
public final class Fixtures {
    private Fixtures() {}

    public static final String TITLE = "May the Odds Be Ever in Your Favor";
    public static final int ROWS = 12, COLS = 12;
    public static final long SEED = 42L;

    public static final List<Clue> CLUES = List.of(
            new Clue("KATNISS", "Archer from District 12 who volunteers in her sister's place"),
            new Clue("PEETA", "Baker's son who shares the arena with Katniss"),
            new Clue("GALE", "Katniss's hunting partner back home"),
            new Clue("PRIM", "Katniss's gentle younger sister whose name is drawn at the reaping"),
            new Clue("HAYMITCH", "Mentor and past victor who is often drunk"),
            new Clue("EFFIE", "Escort from the Capitol with colorful wigs and a love of etiquette"),
            new Clue("PANEM", "Nation divided into districts, ruled from the Capitol"),
            new Clue("MOCKINGJAY", "Bird whose pin becomes the symbol of the rebellion"),
            new Clue("TRIBUTE", "Young person selected to fight in the Games"),
            new Clue("ARENA", "Dangerous outdoor setting where the Games take place"),
            new Clue("CAPITOL", "Wealthy, flashy city that controls all the districts"),
            new Clue("CINNA", "Stylist who makes Katniss's outfits unforgettable"),
            new Clue("REAPING", "Ceremony where the tributes are chosen"));

    /** No shared letters, so the words can never cross. */
    public static final List<Clue> UNSOLVABLE = List.of(
            new Clue("ABC", "First three letters"),
            new Clue("XYZ", "Last three letters"));
}