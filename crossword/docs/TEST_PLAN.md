# Test plan

## 1. How to run

```bash
mvn test                      # all tests (JUnit 5, via maven-surefire-plugin)
mvn -Dtest=GridTest test      # one class
```

Tests run from the project root. `CliTest` reads `data/sample-session-input.txt` and
`data/sample-session-output.txt` by relative path, which is where Maven runs tests from.

## 2. Strategy

* **Unit tests first** on the pure logic (`Grid`, `Generator`, `Puzzle`), because every higher layer
  depends on them being correct.
* **Properties over examples** where an invariant is the real requirement (no accidental words, exact
  undo, determinism).
* **Boundary and invalid input** for every public entry point that takes outside data.
* **One integration test** that replays a full scripted game through the CLI and compares the complete
  output with a saved transcript, so the documented example cannot drift from the code.
* **Seeds are fixed** (`Fixtures.SEED = 42`, or an explicit seed in the test), so every test is
  reproducible. No test depends on wall-clock time, randomness without a seed, or the network.

## 3. Test inventory (42 tests)

### 3.1 `GridTest` (12): placement rules and undo

| Test | Behaviour checked |
|---|---|
| `boundaryPlacementAcceptedAndOnePastRejected` | A word that exactly fits is legal; one letter too long, or starting at column −1, is not (I1). |
| `crossingConflictRejected` | Crossing letters must agree (I2). |
| `undoRestoresExactState` | `place` reports only new cells; `undo` restores the grid exactly (I5). |
| `parallelAdjacentWordRejected` | Two words side by side would form accidental 2-letter words (I3). |
| `sameDirectionOverlapAndExtensionRejected` | A word may not sit inside or extend an existing same-direction word. |
| `wordThatSwallowsAnExistingSameDirectionWordIsRejected` | `SCAT` over `CAT`, or `CATS` over `CAT`, is rejected. Found by mutation testing (§5). |
| `clearEmptiesTheGrid` | `clear()` empties every cell. |
| `invalidGridSizeRejected` | Zero-sized grid and out-of-range `get` throw. |
| `solvableFixture`, `unsatisfiableFixtureReturnsFalse`, `sameSeedSamePuzzle`, `duplicatesAndBadCharsRejected` | Small generator checks: 5 words fit in 10 × 10; two words with no shared letter fail; same seed gives equal placements; duplicates and `É` are rejected. |

### 3.2 `GeneratorTest` (9): search correctness and invariants

| Test | Behaviour checked |
|---|---|
| `oneWordPuzzle` | Smallest case: one word, no crossing required. |
| `everyPlacedWordReadsBackFromTheGrid` | Each reported placement matches the letters on the grid (I4). |
| `gridContainsNoAccidentalWords` | **Property test.** For 3 grid sizes × 10 seeds, every run of 2+ letters in any row or column is exactly one placement, and vice versa (I3). |
| `failedSolveLeavesEmptyGrid` | After a failed search every cell is empty (I6). |
| `wordLongerThanGridHasNoSolution` | A 7-letter word in a 3 × 3 grid fails cleanly. |
| `solvingTwiceGivesTheSameGridAsSolvingOnce` | `solve()` is repeatable: it clears the grid and reseeds (I6). Regression for a bug in the original code. |
| `nonSquareGridCanHoldAWordThatOnlyFitsVertically` | `CAT` in a 3 × 1 grid is placed DOWN. Regression for a bug in the original code. |
| `operationCountersAreRecorded` | The counters used by the benchmark are populated and consistent. |
| `tooShortAndEmptyWordListsRejected` | A one-letter word and an empty list throw `IllegalArgumentException`. |

### 3.3 `PuzzleTest` (17): game rules, validation, state

| Test | Behaviour checked |
|---|---|
| `fixtureHasAtLeastFiveEntries` | The fixture produces a real puzzle. |
| `unsatisfiableBankReturnsEmpty` | `generate` returns `Optional.empty()` rather than throwing. |
| `sameSeedSamePuzzle` | Same seed gives equal rendering and equal entries (I7). |
| `differentSeedsGiveDifferentPuzzlesWhenTheGridHasRoom` | Different seeds give more than one layout on a 20 × 20 grid. Found by mutation testing (§5). |
| `fullSolveIsComplete`, `oneWrongCellIsNotComplete` | Completion needs every cell right; fixing one wrong cell completes it (I10). |
| `badGuessesRejected` | Too short, too long, digits, non-ASCII letters, `null`, and an unknown clue number all throw `IllegalArgumentException` (I11). |
| `undoRestoresPreviousState` | Undo restores the exact render; undo with nothing to undo throws `IllegalStateException`. |
| `hintBudgetEnforced` | After 3 letter hints, further hints throw (I9). |
| `revealWordCostsThreeAndFillsEntry` | `revealWord` costs 3 and fills the whole entry. |
| `hintsAreNotRefundedByUndo` | Undo restores letters but not hint points. |
| `revealLetterFillsFirstWrongCellOnly` | A letter hint fixes one cell, not the entry. |
| `freshRenderHidesAnswers` | A new puzzle's render contains no letters (I8). |
| `candidatesIncludeTheAnswer` | The answer is always among the candidates. |
| `candidatesNarrowToWordsMatchingEnteredLetters` | Candidates respect letters already on the grid; a wrong entry leaves none. |
| `duplicateAndBlankClueInputRejected` | Duplicate answers (case-insensitive) and blank clue text throw. |
| `nullClueAndNullListRejected` | `null` clue, `null` list, and empty list throw `IllegalArgumentException`, not `NullPointerException`. |

### 3.4 `CliTest` (4): integration

| Test | Behaviour checked |
|---|---|
| `sampleSessionMatchesSavedOutput` | Replays `data/sample-session-input.txt` through `Cli.run` and compares the **entire** output with `data/sample-session-output.txt`. The script covers invalid commands, wrong lengths, digits, an unknown clue, a bad direction, hint exhaustion, undo, lower-case guesses, and a full solve ending in `Puzzle complete!`. |
| `invalidInputPrintsErrorsAndKeepsRunning` | Each kind of bad input prints an `Error:` line and the loop continues. |
| `hintBudgetErrorIsReportedNotThrown` | Running out of hint points is reported, not thrown to the caller. |
| `endOfInputEndsTheSessionCleanly` | End of input ends the loop without error or a false "complete". |

## 4. Edge cases and invalid input covered

| Area | Cases |
|---|---|
| Grid size | zero rows or columns; one past the boundary; negative start column |
| Words | duplicate (any case); non-ASCII (`CAFÉ`); one letter; empty list; longer than the grid; no shared letters |
| Clues | blank text; `null` clue; `null` list |
| Guesses | wrong length (short and long); digits; non-ASCII letter; `null`; unknown clue number; lower case (accepted) |
| CLI | unknown command; non-numeric clue number; bad direction; wrong argument count; end of input |
| State | undo with empty history; hints exhausted; repeated `solve()`; non-square grid |

## 5. Do the tests catch real mistakes? (mutation check)

Thirteen deliberate single-line faults were injected one at a time into a copy of the source, and the
full suite was run against each. A fault is **caught** when at least one test fails.

| # | Fault injected | Tests failing | Caught |
|---|---|---|---|
| M1 | drop the before/after-word empty-cell check | 4 | yes |
| M2 | drop the perpendicular-neighbour check | 4 | yes |
| M3 | ignore letter mismatch at a crossing | 11 | yes |
| M4 | allow same-direction overlap at a crossing | 1 | yes (after adding a test) |
| M5 | `place()` also records shared cells | 21 | yes |
| M6 | `revealWord` costs 1 point | 2 | yes |
| M7 | `guess` does not save undo state | 2 | yes |
| M8 | backtracking forgets to undo the grid | 23 | yes |
| M9 | remove the seeded shuffle | 1 | yes (after adding a test) |
| M10 | `solve()` does not clear the grid | 1 | yes |
| M11 | first word ACROSS-only on non-square grids | 1 | yes |
| M12 | `isComplete` ignores wrong cells | 6 | yes |
| M13 | `candidates` ignores entered letters | 1 | yes |

Two faults (M4, M9) were **not** caught by the first version of the suite. M4 was confirmed to be a real
gap, not a redundant check, by fuzzing: 920 of 1,200,000 random placements were accepted by the mutated
code and rejected by the original. Both gaps were closed by new tests.

## 6. Known gaps

* The incompleteness of the search (DESIGN.md §5.1) is documented but not pinned by a test, because a
  test asserting the wrong answer would have to be rewritten the moment the algorithm is improved.
* `Cli.main` argument handling (a non-numeric seed prints `seed must be an integer`) is not tested;
  `Cli.run` is.
* `Benchmark` is a developer tool and has no tests of its own (its counters are tested via
  `operationCountersAreRecorded`).
* There are no performance-regression tests; timing is machine-dependent. Operation counts are in
  COMPLEXITY.md.

## 7. Execution record

**Final run on a clean clone (authors fill in):**

```
Date:         TODO
Machine/OS:   TODO
Java -version: TODO
Command:      mvn test
Result:       TODO  (expected: Tests run: 42, Failures: 0, Errors: 0, Skipped: 0)
```

**Pre-submission check (2026-12-08, before the authors' own run):** all 42 tests passed (Grid 12,
Generator 9, Puzzle 17, CLI 4) on JDK 21 using a JUnit-compatible test runner, and the code compiled at
Java 17 language level. This is *not* a substitute for the Maven run above.