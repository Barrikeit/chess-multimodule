package dev.barrikeit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.model.domain.Puzzle;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.domain.UserPuzzle;
import dev.barrikeit.model.repository.PuzzleRepository;
import dev.barrikeit.model.repository.UserPuzzleRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.service.dto.PuzzleCheckResult;
import dev.barrikeit.service.dto.PuzzleCreateRequest;
import dev.barrikeit.service.engine.ChessEngineService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PuzzleServiceTest {

  private static final UUID ALICE = UUID.randomUUID();

  private final PuzzleRepository puzzles = mock(PuzzleRepository.class);
  private final UserPuzzleRepository progress = mock(UserPuzzleRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final PuzzleService service = new PuzzleService(puzzles, progress, users, new ChessEngineService());

  /** The "mate in two" puzzle seeded in V2_2: Qxf7+ Kh8 Qf8#. */
  private final Puzzle mateInTwo =
      Puzzle.builder()
          .description("Mate in two")
          .fen("7k/5ppp/8/7Q/2B5/8/8/6K1 b - - 0 1")
          .setupMove("h8g8")
          .solution("h5f7 g8h8 f7f8")
          .rating(900)
          .enabled(true)
          .build();

  @BeforeEach
  void setUp() {
    when(users.findById(ALICE)).thenReturn(Optional.of(User.builder().username("alice").build()));
    when(puzzles.findByIdAndEnabledTrue(2L)).thenReturn(Optional.of(mateInTwo));
    when(progress.findByUser_IdAndPuzzle_Id(any(), any())).thenReturn(Optional.empty());
  }

  @Test
  void correctFirstMoveGetsTheOpponentReplyAndIsNotRecordedYet() {
    PuzzleCheckResult r = service.check(ALICE, 2L, List.of("h5f7"));
    assertEquals(PuzzleService.CORRECT, r.outcome());
    assertEquals("g8h8", r.reply());
    verify(progress, never()).save(any());
  }

  @Test
  void finishingTheLineSolvesAndRecordsIt() {
    PuzzleCheckResult r = service.check(ALICE, 2L, List.of("h5f7", "f7f8"));
    assertEquals(PuzzleService.SOLVED, r.outcome());
    assertNull(r.reply());
    ArgumentCaptor<UserPuzzle> saved = ArgumentCaptor.forClass(UserPuzzle.class);
    verify(progress).save(saved.capture());
    assertEquals(true, saved.getValue().isSolved());
    assertEquals(1, saved.getValue().getAttempts());
  }

  @Test
  void aLegalButWrongMoveIsWrongAndCountsAsAnAttempt() {
    PuzzleCheckResult r = service.check(ALICE, 2L, List.of("h5h6"));
    assertEquals(PuzzleService.WRONG, r.outcome());
    ArgumentCaptor<UserPuzzle> saved = ArgumentCaptor.forClass(UserPuzzle.class);
    verify(progress).save(saved.capture());
    assertEquals(false, saved.getValue().isSolved());
  }

  @Test
  void anIllegalMoveIsRejectedNotJudged() {
    assertThrows(BadRequestException.class, () -> service.check(ALICE, 2L, List.of("a1a8")));
  }

  @Test
  void adminCreateRefusesAPuzzleWhoseSolutionIsNotPlayable() {
    var bad = new PuzzleCreateRequest("x", "7k/5ppp/8/7Q/2B5/8/8/6K1 b - - 0 1", "h8g8", "h5f7 g8h8 a1a8", 900, null);
    assertThrows(BadRequestException.class, () -> service.create(bad));
    verify(puzzles, never()).save(any());
  }
}
