# Demo

## Demo Video - https://drive.google.com/file/d/1XtfbAExJOnOPxVG79exnM1U0um5ojFoG/view?usp=sharing

# Shot list (covers the five required demo items)

| # | Show | Command or action | What the viewer should see |
|---|---|---|---|
| 1 | App starts from the documented command | `mvn package` then `java -jar target/crossword-1.0.jar` | Title, help text, empty numbered grid, clue list, `Hint points left: 3` |
| 2 | Normal successful workflow | `guess 8 A PEETA`, `guess 1 D EFFIE`, a few more | `That entry is correct.` and the letters appearing in the grid, crossing letters shared between words |
| 3 | Boundary and invalid input | `guess 8 A PEET` (too short), `guess 8 A PEE7A` (digit), `guess 99 A PEETA` (no such clue), `hint 10 D` three times then once more | An `Error:` line each time, and the game keeps running; the fourth hint is refused with `not enough hint points` |
| 4 | Central algorithm result | `candidates 7 D`, then `hint 7 D`, `undo` | Candidate list narrowing to words that fit; undo restores the grid but hint points stay spent. Optionally run `mvn -q compile exec:java -Dexec.mainClass=crossword.Benchmark` and pause on table D to show the heuristic trade-off |
| 5 | Tests passing | `mvn test` | `Tests run: 42, Failures: 0, Errors: 0` |

A ready-made script for steps 2 to 4 is `data/sample-session-input.txt`:

```bash
mvn -q compile exec:java < data/sample-session-input.txt
```

Its full output is `data/sample-session-output.txt`.