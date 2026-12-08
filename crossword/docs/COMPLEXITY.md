# Complexity analysis

## Variables

| Symbol | Meaning |
|---|---|
| `W` | number of words (clues) in the bank; the fixture has `W = 13` |
| `L` | length of the longest word (fixture: 10, `MOCKINGJAY`) |
| `T` | total letters in all words, `T <= W·L` |
| `R`, `C` | rows and columns of the grid the generator searches (fixture: 12 × 12) |
| `r`, `c` | rows and columns of the cropped puzzle, `r <= R`, `c <= C` |
| `k` | number of undoable operations the player has performed |

`N = R·C` is the number of cells in the search grid.

## 1. Operations

### Grid

| Operation | Time | Extra space | Notes |
|---|---|---|---|
| `get`, `inBounds` | O(1) | O(1) | |
| `canPlace` | O(L) | O(1) | Rejected in O(1) when out of bounds. |
| `place` | O(L) | O(L) | Returns only newly filled cells. |
| `undo(changed)` | O(L) | O(1) | `changed` has at most `L` cells. |
| `clear`, `snapshot` | O(R·C) | O(R·C) for `snapshot`, O(1) for `clear` | |
| storage | | O(R·C) | one `char[R][C]` |

### Generator

| Operation | Time | Extra space |
|---|---|---|
| `normalize` (validate, uppercase, de-duplicate) | O(T) | O(T) |
| `legalPlacements(word)` | O(R·C·L) worst case; about O(R·C) typical, since most positions fail at the first cell or at the bounds check | O(R·C) (at most 2·R·C placements) |
| one search node (`backtrack` body) | O(m·R·C·L) for `m` remaining words, plus O(R·C) to shuffle the best list | O(R·C + W) |
| `solve`, **worst case** | O((2·R·C)^W · W·R·C·L): up to `2RC` choices at each of `W` levels | O(R·C + W·(R·C + W)): the grid, plus one `best` list per recursion level |
| `solve`, **no backtracking** (every node's first choice is kept) | exactly `W` nodes; see §2 | same |

The exponential bound is the honest worst case for backtracking: when no solution is found the search
may visit most of its tree. The most-constrained-first rule and the early return when no remaining word
can be placed are what keep real inputs small (§2).

### Puzzle

| Operation | Time | Extra space | Notes |
|---|---|---|---|
| `generate` | O(T) validation + search + O(T + W log W + r·c) to build | O(r·c + W) | Building sorts start cells and entries. |
| `find(number, dir)` (internal) | O(W) | O(1) | Linear scan of entries. |
| `guess` | O(W + L + r·c) | O(r·c) | The `r·c` is the undo snapshot. |
| `revealLetter` | O(W + L + r·c) | O(r·c) when it succeeds, none when it throws | |
| `revealWord` | O(W + L + r·c) | O(r·c) | |
| `undo` | O(1) | O(1) | Pops a stored snapshot; no copy. |
| `isComplete` | O(r·c) | O(1) | |
| `candidates` | O(W + W·L) = O(W·L) | O(W) for the result list | Scans the whole bank. |
| `render` | O(r·c) | O(r·c) | |
| storage | | O(r·c + W + k·r·c) | answer, player and number grids, entries and bank, plus `k` undo snapshots |

For the 12 × 12 fixture every player-facing operation touches at most a few hundred cells, so the
interactive cost is negligible. The only expensive operation is `generate`.

## 2. Measured operation counts

The benchmark counts two things inside `Generator.solve()`:

* **nodes**: calls to the recursive search method;
* **canPlace calls**: the dominant cost, since each one is O(L) at worst.

Both are deterministic for a given seed, so these tables reproduce exactly on any machine. Each row is
the **median over seeds 1–20**.

Reproduce with:

```bash
mvn -q compile exec:java -Dexec.mainClass=crossword.Benchmark
```

### A. Doubling the grid side (13 fixture words, most-constrained-first)

| Grid | Solved | Nodes | `canPlace` calls | Ratio to previous row |
|---|---|---|---|---|
| 12 × 12 | 20/20 | 194 | 410,256 | n/a (needs backtracking) |
| 24 × 24 | 20/20 | 13 | 97,344 | n/a |
| 48 × 48 | 20/20 | 13 | 389,376 | **4.00** |
| 96 × 96 | 20/20 | 13 | 1,557,504 | **4.00** |

Doubling the side quadruples the cells, and the work quadruples with it: cost per node is Θ(R·C).
When the search never backtracks (nodes = `W`) the count has an exact closed form on a square grid:

```
canPlace calls = W² · R·C        e.g. 13² · 96² = 1,557,504   (matches the table)
```

Derivation: the first node scans `W` words over `R·C` positions in one direction (`W·R·C`). The node
with `m` words left scans `m` words over `2·R·C` positions. Summing `m = W-1 … 1` gives `R·C·W(W-1)`, and
`W·R·C + R·C·W(W-1) = R·C·W²`.

The 12 × 12 row is far above the formula (`13²·144 = 24,336` predicted, 410,256 measured) because the
grid is tight and the search backtracks 194 nodes instead of 13.

### B. Growing the word count (12 × 12 grid)

| Words `W` | Nodes | `canPlace` calls | No-backtracking prediction `W²·R·C` | Measured / predicted |
|---|---|---|---|---|
| 3 | 3 | 1,296 | 1,296 | 1.0 |
| 5 | 6 | 3,888 | 3,600 | 1.1 |
| 7 | 13 | 13,104 | 7,056 | 1.9 |
| 9 | 57 | 76,464 | 11,664 | 6.6 |
| 11 | 166 | 279,504 | 17,424 | 16.0 |
| 13 | 194 | 410,256 | 24,336 | 16.9 |

For 3 to 5 words the search backtracks little (nodes ≈ `W`) and cost stays close to `W²·R·C`. Beyond that, backtracking
dominates and cost grows much faster than quadratically in `W`, as the exponential worst case predicts.
(It is not a clean exponential: the table shows `W = 13` costing only slightly more than `W = 11`.)

### C. Tight grids: cost of not finding a solution (13 words)

| Grid | Solved | Nodes | `canPlace` calls |
|---|---|---|---|
| 8 × 8 | 0/20 | 38 | 48,832 |
| 9 × 9 | 0/20 | 106 | 163,539 |
| 10 × 10 | 0/20 | 76 | 133,500 |
| 11 × 11 | 0/20 | 200 | 396,759 |

These runs end quickly. Because the search is not complete (DESIGN.md §5.1), "not solved" here means
*no solution found*. The 12 × 12 fixture is the smallest square size tried that solves.

### D and E. The ordering heuristic is a real trade-off

| Setup | Order | Solved | Nodes | `canPlace` calls |
|---|---|---|---|---|
| 13 words, 12 × 12 (tight) | most-constrained-first | **20/20** | 194 | 410,256 |
| 13 words, 12 × 12 (tight) | input order | 0/20 | 3,284 | 2,701,296 |
| 13 words, 16 × 16 (roomy) | most-constrained-first | 20/20 | 24 | 81,664 |
| 13 words, 16 × 16 (roomy) | **input order** | 20/20 | 16 | **13,568** |

* On the **tight** grid, most-constrained-first solves every seed while input order solves none, and
  most-constrained-first does about 6.6× fewer `canPlace` calls.
* On the **roomy** grid there is almost no backtracking, so the extra work of scanning every remaining
  word at every node costs more than it saves: input order does about 6× fewer calls.

The heuristic spends extra work per node (it scans all remaining words, not just one) to avoid dead
ends. That pays off exactly when dead ends are likely. This is the algorithmic trade-off the project
demonstrates.

### Wall-clock time

Measured in a shared container, so treat as indicative only (counts above are the reliable figures). The
12 × 12 fixture solved in roughly 5 to 15 ms per puzzle, and the largest case (96 × 96, about 1.6 million
`canPlace` calls) in roughly 40 ms. Run-to-run variation was about ±30 %, and the first rows of a run
are slower while the JVM warms up.

## 3. Scalability and limits

* **Per-node cost scales with the grid and the bank.** Each node recomputes the legal placements of
  every remaining word over the whole grid, so a bank of `W` words costs about `W²·R·C` per full pass.
  That is fine for tens of words and would be slow for hundreds.
* **Obvious optimisation (not implemented):** only positions that cross an existing letter matter after
  the first word, so legal placements could be generated from the letters already on the grid (an index
  of letter → positions) instead of scanning all `2·R·C` positions. That changes the per-word cost from
  O(R·C·L) to roughly O(letters on grid · occurrences of that letter in the word · L).
* **Candidate lookup** is a linear scan over `W` words. A trie or length-bucketed index would make
  `candidates` cheaper for large banks; at `W = 13` the scan is at most about 130 character comparisons.
* **Worst-case time is exponential** and the search is incomplete, so a "no solution" answer is not a
  proof (DESIGN.md §5). A production generator would need a time or node budget and a way to report that
  it gave up.
* **Memory** is trivial for crosswords (a few hundred cells) apart from the undo history, which grows
  by one grid copy per operation.