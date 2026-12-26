package dev.barrikeit.service;

import dev.barrikeit.chesslib.game.GameSession;
import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.exception.NotFoundException;
import dev.barrikeit.model.domain.Puzzle;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.domain.UserPuzzle;
import dev.barrikeit.model.repository.PuzzleRepository;
import dev.barrikeit.model.repository.UserPuzzleRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.service.dto.PuzzleCheckResult;
import dev.barrikeit.service.dto.PuzzleCreateRequest;
import dev.barrikeit.service.dto.PuzzleDto;
import dev.barrikeit.service.engine.ChessEngineService;
import dev.barrikeit.util.constants.ExceptionConstants;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PuzzleService {

  public static final String CORRECT = "CORRECT";
  public static final String WRONG = "WRONG";
  public static final String SOLVED = "SOLVED";

  private final PuzzleRepository puzzles;
  private final UserPuzzleRepository progress;
  private final UserRepository users;
  private final ChessEngineService engine;

  @Transactional(readOnly = true)
  public Page<PuzzleDto> list(UUID userId, Pageable pageable) {
    User user = user(userId);
    Page<Puzzle> page = puzzles.findByEnabledTrue(pageable);
    Map<Long, UserPuzzle> mine =
        progress
            .findByUser_IdAndPuzzle_IdIn(user.getId(), page.getContent().stream().map(Puzzle::getId).toList())
            .stream()
            .collect(Collectors.toMap(up -> up.getPuzzle().getId(), Function.identity()));
    return page.map(p -> toDto(p, mine.get(p.getId())));
  }

  @Transactional(readOnly = true)
  public PuzzleDto find(UUID userId, Long id) {
    User user = user(userId);
    return toDto(load(id), progress.findByUser_IdAndPuzzle_Id(user.getId(), id).orElse(null));
  }

  /**
   * Checks the player's moves so far against the puzzle. Each correct move that does not finish the
   * puzzle answers with the opponent's reply from the stored line. Any checkmate counts as solved,
   * not only the stored one.
   */
  @Transactional
  public PuzzleCheckResult check(UUID userId, Long id, List<String> moves) {
    User user = user(userId);
    Puzzle puzzle = load(id);
    String[] line = puzzle.getSolution().trim().split("\\s+");

    GameSession session = engine.sessionFromFen(puzzle.getFen());
    if (puzzle.getSetupMove() != null) {
      engine.playUci(session, puzzle.getSetupMove());
    }
    PuzzleCheckResult result = null;
    for (int i = 0; i < moves.size() && result == null; i++) {
      engine.playUci(session, moves.get(i));
      boolean mate = session.getCurrentState().getGameStatus() == GameStatus.CHECKMATE;
      int own = 2 * i;
      if (mate) {
        result = new PuzzleCheckResult(SOLVED, null);
      } else if (own >= line.length || !moves.get(i).equals(line[own])) {
        result = new PuzzleCheckResult(WRONG, null);
      } else if (own + 1 >= line.length) {
        result = new PuzzleCheckResult(SOLVED, null);
      } else {
        engine.playUci(session, line[own + 1]);
        if (i == moves.size() - 1) {
          result = new PuzzleCheckResult(CORRECT, line[own + 1]);
        }
      }
    }
    if (result == null) {
      throw new BadRequestException(ExceptionConstants.ERROR_ILLEGAL_MOVE, String.join(" ", moves));
    }
    if (!CORRECT.equals(result.outcome())) {
      record(user, puzzle, SOLVED.equals(result.outcome()));
    }
    return result;
  }

  /** Admin: adds a puzzle after replaying it, so a puzzle with an illegal move can never be stored. */
  @Transactional
  public PuzzleDto create(PuzzleCreateRequest request) {
    GameSession session = engine.sessionFromFen(request.fen());
    try {
      if (request.setupMove() != null && !request.setupMove().isBlank()) {
        engine.playUci(session, request.setupMove());
      }
      for (String uci : request.solution().trim().split("\\s+")) {
        engine.playUci(session, uci);
      }
    } catch (BadRequestException e) {
      throw new BadRequestException(ExceptionConstants.ERROR_PUZZLE_INVALID, e.getMessage());
    }
    OffsetDateTime now = OffsetDateTime.now();
    Puzzle saved =
        puzzles.save(
            Puzzle.builder()
                .description(request.description())
                .fen(request.fen())
                .setupMove(request.setupMove() == null || request.setupMove().isBlank() ? null : request.setupMove())
                .solution(request.solution().trim())
                .rating(request.rating() == null ? RatingService.START_RATING : request.rating())
                .themes(request.themes())
                .enabled(true)
                .createdAt(now)
                .updatedAt(now)
                .build());
    return PuzzleDto.from(saved, false, 0);
  }

  private void record(User user, Puzzle puzzle, boolean solved) {
    UserPuzzle up =
        progress
            .findByUser_IdAndPuzzle_Id(user.getId(), puzzle.getId())
            .orElseGet(() -> UserPuzzle.builder().user(user).puzzle(puzzle).attempts(0).build());
    OffsetDateTime now = OffsetDateTime.now();
    up.setAttempts(up.getAttempts() + 1);
    up.setLastAttemptAt(now);
    if (solved && !up.isSolved()) {
      up.setSolved(true);
      up.setFirstSolvedAt(now);
    }
    progress.save(up);
  }

  private PuzzleDto toDto(Puzzle puzzle, UserPuzzle up) {
    return PuzzleDto.from(puzzle, up != null && up.isSolved(), up == null ? 0 : up.getAttempts());
  }

  private Puzzle load(Long id) {
    return puzzles
        .findByIdAndEnabledTrue(id)
        .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id));
  }

  private User user(UUID id) {
    return users
        .findById(id)
        .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id));
  }
}
