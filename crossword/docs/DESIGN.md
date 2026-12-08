# Design

This document describes the data model, architecture, invariants, and core algorithm of the crossword
generator and game. For Big-O analysis see [COMPLEXITY.md](COMPLEXITY.md); for tests see
[TEST_PLAN.md](TEST_PLAN.md).

## 1. Scope

**Input:** a word bank (answer + clue text), a grid size, and an integer seed.
**Output:** a crossword in which every word is placed and crosses at least one other word, then an
interactive text game over that puzzle (guess, hint, reveal, undo, candidates).
**Out of scope:** a GUI, persistence, loading word banks from files, non-ASCII words, symmetric
"newspaper-style" block patterns, and clue-quality checking.

## 2. Architecture

```mermaid
classDiagram
    direction LR
    class Cli {
        +main(args)
        ~run(Puzzle, Scanner)
    }
    class Puzzle {
        +generate(rows, cols, clues, seed) Optional~Puzzle~
        +guess() revealLetter() revealWord()
        +undo() isComplete() candidates() render()
    }
    class Generator {
        +solve() boolean
        +placements() List~Placement~
        -backtrack(remaining) boolean
    }
    class Grid {
        +canPlace(Placement, requireCrossing) boolean
        +place(Placement) List~int[]~
        +undo(List~int[]~)
    }
    class Placement {
        <<record>>
        word, row, col, dir
    }
    class Direction {
        <<enum>>
        ACROSS(0,1) DOWN(1,0)
    }
    class Clue {
        <<record>>
        answer, text
    }
    class Entry {
        <<record>>
        number, row, col, dir, length, clue
    }
    Cli --> Puzzle : plays
    Puzzle --> Generator : generate() runs
    Generator --> Grid : owns
    Generator o-- Placement : stack of placed words
    Puzzle o-- Entry : public clue list
    Placement --> Direction
    Puzzle ..> Clue : input
    Fixtures ..> Clue : curated bank
    Benchmark ..> Generator : counts operations
```

Data flow for one puzzle:

```mermaid
flowchart LR
    A[Clue list] --> B[Generator.normalize<br/>uppercase, A-Z only,<br/>no duplicates]
    B --> C[Generator.solve<br/>backtracking search]
    C -->|false| D[Optional.empty]
    C -->|true| E[placements in order]
    E --> F[Puzzle constructor<br/>crop to bounding box,<br/>number start cells,<br/>build entries]
    F --> G[Cli game loop]
```

Responsibilities are deliberately narrow: `Grid` knows only the geometric rules, `Generator` knows only
how to search, `Puzzle` knows only game state and rules, `Cli` knows only text I/O.

## 3. Data structures and why each was chosen

| Structure | Where | Purpose | Why this choice |
|---|---|---|---|
| `char[][] cells` with `EMPTY = '\0'` | `Grid` | Letter grid used during search | O(1) read/write by coordinate; the search touches cells millions of times (see COMPLEXITY.md), so no boxing or hashing. Default `char` value `'\0'` means "empty" with no initialisation pass. |
| `Direction` enum with `dr`, `dc` | everywhere | Direction as a step vector | One code path serves ACROSS and DOWN: cell `i` of a word is `(row + i*dr, col + i*dc)`; the perpendicular neighbour is `(r + dc, c + dr)`. Removes duplicated across/down branches. |
| `record Placement(word,row,col,dir)` | `Generator`, `Grid` | One candidate or committed word position | Immutable value with free `equals`/`hashCode`, so placements can be compared and put in sets (used by the determinism tests). |
| `Deque<Placement> placed` used as a stack | `Generator` | Words committed so far, newest first | Backtracking is last-in-first-out: `push` on commit, `pop` on undo. `placements()` reverses it to give placement order. |
| `List<int[]>` returned by `Grid.place` | `Grid` / `Generator` | Exactly the cells the call newly filled | Cells shared with an earlier word are **not** recorded, so `undo` blanks only what that placement added and never erases a crossing letter that belongs to another word. This is what makes undo exact. |
| `char[][] answer` and `char[][] player` | `Puzzle` | Answer key and player's entries, kept apart | Separation means no render path can leak an answer: `render()` only reads `player` and uses `answer` just to decide which cells are blocked. |
| `int[][] numberAt` | `Puzzle` | Clue number on each start cell | O(1) lookup while rendering. Built from a `TreeSet` of start-cell keys so numbers go left-to-right, top-to-bottom, and an across and down word starting in one cell share a number. |
| `List<Entry> entries` (immutable copy) | `Puzzle` | Public clue list | `Entry` holds no answer text. `List.copyOf` prevents callers mutating it. Sorted by number then direction for stable output. |
| `Deque<char[][]> undoStack` | `Puzzle` | Snapshots of the player grid | Simple and obviously correct: undo is a `pop`. Costs O(r·c) space per operation, which is trivial at crossword sizes (see Limitations). |
| `List<String> bank` | `Puzzle` | Words for `candidates()` | A linear scan matches each candidate against the entered pattern. With one entry per clue (13 in the fixture) a scan is cheaper and simpler than an index. See COMPLEXITY.md for the cost. |

### Invariants

These are the properties the code relies on. Each is enforced in one place and checked by a test.

| # | Invariant | Enforced by | Checked by |
|---|---|---|---|
| I1 | No letter is ever written outside the grid. | `Grid.canPlace` bounds checks | `GridTest.boundaryPlacementAcceptedAndOnePastRejected` |
| I2 | Where two words cross, their letters agree. | `canPlace`: `cur != ch` | `GridTest.crossingConflictRejected` |
| I3 | Every run of two or more letters in any row or column is exactly one placed word (no accidental words). | `canPlace`: before/after cells empty, perpendicular neighbours of new cells empty, no same-direction overlap | `GeneratorTest.gridContainsNoAccidentalWords` (scans 30 generated grids) |
| I4 | Every word after the first crosses an existing word. | `canPlace(p, requireCrossing = !first)` | `GeneratorTest.everyPlacedWordReadsBackFromTheGrid` |
| I5 | `place` followed by `undo` restores the grid exactly. | `place` returns only new cells | `GridTest.undoRestoresExactState` |
| I6 | A failed `solve()` leaves an empty grid, and `solve()` can be called again with the same result. | backtracking undoes every placement; `solve()` clears the grid and reseeds | `GeneratorTest.failedSolveLeavesEmptyGrid`, `solvingTwiceGivesTheSameGridAsSolvingOnce` |
| I7 | The same inputs and seed give the same puzzle. | single `Random(seed)`; no other source of nondeterminism | `PuzzleTest.sameSeedSamePuzzle`, `GridTest.sameSeedSamePuzzle` |
| I8 | `Puzzle.render()` never shows an answer letter before the player enters it. | player and answer grids kept separate | `PuzzleTest.freshRenderHidesAnswers` |
| I9 | `0 <= hintsLeft <= HINT_BUDGET`, and a failed hint request spends nothing. | `spend()` checks before any change | `PuzzleTest.hintBudgetEnforced` |
| I10 | The puzzle is complete exactly when every answer cell equals the player's letter. | `isComplete` | `PuzzleTest.fullSolveIsComplete`, `oneWrongCellIsNotComplete` |
| I11 | A rejected guess changes nothing (no cells, no undo entry). | validation runs before `pushUndo()` | `PuzzleTest.badGuessesRejected` |

## 4. Core algorithms

### 4.1 Placement legality: `Grid.canPlace(p, requireCrossing)`

```
canPlace(word, row, col, dir, requireCrossing):
    (dr, dc) = dir.step ; len = |word|
    end = (row + (len-1)*dr, col + (len-1)*dc)
    if start or end is outside the grid:                      return false
    if the cell before start or the cell after end is filled: return false   # would extend a word
    crossings = 0
    for i in 0 .. len-1:
        (r, c) = (row + i*dr, col + i*dc)
        if cell(r,c) is empty:
            if the cell on either perpendicular side of (r,c) is filled:
                return false                                   # would create an accidental word
        else:
            if cell(r,c) != word[i]:                           return false   # letter conflict
            if the cell before or after (r,c) along dir is filled:
                return false                                   # same-direction overlap
            crossings += 1
    if crossings == len:                                       return false   # nothing new
    return (not requireCrossing) or crossings >= 1
```

Cost is O(L) for a word of length L, with an O(1) rejection when it is out of bounds.

### 4.2 Search: `Generator.solve()` (backtracking with most-constrained-first)

```
solve():
    grid.clear() ; rng = Random(seed) ; placed = empty stack
    return BACKTRACK(all words)

BACKTRACK(remaining):
    if remaining is empty: return true
    first = (placed is empty)
    best = none
    for w in remaining:
        opts = every legal placement of w          # scan all (row, col, dir)
        if opts is empty: continue                 # w may cross a word placed later
        if best is none or |opts| < |best|:        # most constrained = fewest options
            best = opts ; bestWord = w
    if best is none: return false                  # grid can no longer change
    shuffle(best, rng)                             # seeded, so reproducible
    for p in best:
        changed = grid.place(p) ; push p
        if BACKTRACK(remaining - bestWord): return true
        pop ; grid.undo(changed)
    return false
```

Design decisions:

* **Most-constrained-first.** Picking the word with the fewest legal placements fails early on tight
  grids. The measured effect is in COMPLEXITY.md, tables D and E, including the case where it is *not*
  worth it.
* **First word.** On a square grid only ACROSS is tried for the first word, because transposing any
  solution gives a mirror image. On a non-square grid the transpose has different dimensions, so both
  directions are tried. (A 3×1 grid holding `CAT` is only solvable downwards; this was a bug in the
  original code and is now covered by `nonSquareGridCanHoldAWordThatOnlyFitsVertically`.)
* **Words with zero options are skipped, not fatal.** A word that cannot be placed *now* may cross a
  word placed later.
* **Seeded shuffle.** Trying placements in a seeded random order gives different puzzles for different
  seeds and the same puzzle for the same seed. `solve()` reseeds, so repeated calls agree.

### 4.3 Numbering and cropping: `Puzzle` constructor

```
bounding box of all placements -> (minR, minC, maxR, maxC)
rows = maxR - minR + 1 ; cols = maxC - minC + 1          # crop away unused margin
for each placement: write its letters into answer[][], add its start cell to a sorted set
number the sorted start cells 1, 2, 3, ...               # left-to-right, top-to-bottom
build one Entry per placement; sort by (number, direction)
```

### 4.4 Game rules

* A guess must match `[A-Za-z]+` and equal the entry length. Invalid guesses throw
  `IllegalArgumentException` and change nothing. Wrong guesses are accepted and overwrite the cells.
* Hint budget is 3 points. `revealLetter` costs 1 and fills the first wrong or empty cell. `revealWord`
  costs 3. `undo` restores the grid but does **not** refund hints.
* `candidates` lists bank words matching the length and every letter currently entered (`_` = unknown).

## 5. Known limitations

These are stated plainly because they affect how results should be interpreted.

1. **The search is sound but not complete.** Every puzzle it returns is valid, but `solve() == false`
   (and `Optional.empty()`) means *no solution found*, not *no solution exists*. Each step tries only the
   chosen word's currently legal positions, so a word that can attach only through a word placed later
   is never tried.
   Concrete case: a 4×3 grid with words `BA`, `AC`, `BC`. A valid solution exists:

   ```
   . B A        BA across at (0,1)
   A C .        BC down at (0,1), AC across at (1,0) sharing BC's C
   . . .
   . . .
   ```

   The generator places `BA`, then must choose between attaching `AC` to `BA`'s A or `BC` to `BA`'s B.
   The two choices exclude each other, and the solution needs `AC` attached to `BC`, which the search
   never considers. This was found by comparing the generator with an exhaustive search on small random
   instances (41 tried; the generator missed a solution on 3 of them). A complete search would branch over every
   (word, placement) pair at every step; that is factorial in the word count on inputs with no solution,
   so the incomplete search was kept. Fixing it is a possible extension, not a regression.
2. **Worst-case running time is exponential** in the number of words (see COMPLEXITY.md). The fixture
   solves in milliseconds; a large bank on a tight grid could take much longer.
3. **`candidates` is a free helper that can give away an answer.** When only one bank word has the
   entry's length (`HAYMITCH`, 8 letters, and `MOCKINGJAY`, 10 letters, in the fixture), calling it on an
   empty entry returns that word without spending a hint point. `PuzzleTest.candidatesIncludeTheAnswer`
   requires the answer to be listed, so this is treated as intended behaviour for a word-bank helper.
4. **The seed has no visible effect on the default 12×12 fixture.** The grid is tight enough that the
   layout is essentially forced: 10 seeds gave 1 distinct layout at 12×12, 9 at 16×16, and 10 at 20×20.
   `PuzzleTest.differentSeedsGiveDifferentPuzzlesWhenTheGridHasRoom` tests the seed on a roomier grid.
5. **Undo memory is unbounded.** Each guess or hint pushes a full copy of the player grid. This is
   immaterial for a 12×12 puzzle and would need a diff-based or capped history for large ones.
6. **Words are ASCII A-Z only**, length at least 2, and the CLI plays only the built-in fixture.
7. **Not production-ready for real publishing:** no dictionary or clue-quality checks, no symmetry or
   density targets, no persistence, single-threaded.