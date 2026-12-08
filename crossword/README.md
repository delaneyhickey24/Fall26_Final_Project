# Crossword Generator and Game

A command-line crossword: given a bank of words and clues, it generates a grid in which every word crosses at least one other, then lets you play it with guesses, hints, undo, and a pattern-matching word helper.

The built-in puzzle is a 13-word Hunger Games trivia set, "May the Odds Be Ever in Your Favor".

# Problem statement

Placing a set of words so they interlock in a rectangular grid, without forming accidental words, is a constraint-satisfaction problem. This project solves it with recursive backtracking that always extends the most constrained word first, and wraps the result in a game whose state is separated from the answer key so answers are never printed.
- Input: a word bank (answer and clue text), grid size, and an integer seed.
- 
- Output: a numbered crossword, or "no solution found" if the search cannot place every word.
- Users: a player solving the puzzle in a terminal, and a developer experimenting with seeds, grid sizes, and word banks.

# Features

- Seeded, reproducible puzzle generation (same seed and inputs give the same puzzle).
- Backtracking placement search with most-constrained-first ordering and exact undo.
- Rules enforced when placing words: in bounds, crossing letters agree, no accidental adjacent words, no same-direction overlap, every word crosses another.
- Standard crossword numbering; an across and a down word starting in one cell share a number.
- Grid cropped to the words' bounding box.
- Game commands: guess, hint (1 point), reveal (3 points, budget 3), candidates, undo, show, clues, help, quit.
- Input validation with clear error messages; bad input never crashes the game loop.
- Operation-counting benchmark and a written complexity analysis.

# Commands
guess <number> <A|D> <word>     enter a word for a clue
hint <number> <A|D>             reveal one letter (costs 1 of 3 hint points)
reveal <number> <A|D>           reveal the whole word (costs 3)
candidates <number> <A|D>       bank words that fit what you have entered
undo | show | clues | help | quit

Guesses are case-insensitive letters A-Z and must match the entry length. Wrong guesses are allowed; the puzzle is complete when every cell is correct. Undo does not refund hint points.

## Final board:

  #   #  1E   #  2C   A   P   I  3T   O   L   #
 4R   #   F   #   #   #   #   #   R   #   #  5P
  E   #   F   #   #   #   #  6C   I   N   N   A
  A   #   I   #  7H   #   #   #   B   #   #   N
 8P   E   E   T   A   #   #   #   U   #   #   E
  I   #   #   #   Y   #  9K   #   T   #   #   M
  N   # 10P   #   M   # 11A   R   E   N   A   #
  G   #   R   #   I   #   T   #   #   #   #   #
  #   #   I   #   T   #   N   #   #   # 12G   #
  #   # 13M   O   C   K   I   N   G   J   A   Y
  #   #   #   #   H   #   S   #   #   #   L   #
  #   #   #   #   #   #   S   #   #   #   E   #
Puzzle complete!