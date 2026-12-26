-- The puzzles that used to be hardcoded in the Android app (ui/puzzles/Puzzle.kt).
-- fen is the position BEFORE the setup move; solution starts with the player's move.
-- Ids come from puzzles_seq in order, so they stay 1, 2 and 3 as in the app.
INSERT INTO puzzles (id, description, fen, setup_move, solution, rating, themes)
VALUES (nextval('puzzles_seq'),
        'White to move. Mate in one.',
        '7k/5ppp/8/8/8/8/8/4R1K1 b - - 0 1',
        'h8g8',
        'e1e8',
        600,
        'mateIn1,backRankMate'),
       (nextval('puzzles_seq'),
        'White to move. Mate in two.',
        '7k/5ppp/8/7Q/2B5/8/8/6K1 b - - 0 1',
        'h8g8',
        'h5f7 g8h8 f7f8',
        900,
        'mateIn2'),
       (nextval('puzzles_seq'),
        'Black to move. Mate in two.',
        '6k1/8/8/2b5/7q/8/5PPP/7K w - - 0 1',
        'h1g1',
        'h4f2 g1h1 f2f1',
        900,
        'mateIn2');
