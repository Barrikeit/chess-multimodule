package dev.barrikeit.model.repository;

import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.model.domain.Game;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface GameRepository extends GenericRepository<Game, UUID> {

  @Query(
      "select g from Game g join fetch g.white join fetch g.black "
          + "where g.status = :live and (g.white.id = :userId or g.black.id = :userId)")
  Optional<Game> findLiveByPlayer(@Param("userId") UUID userId, @Param("live") GameStatus live);

  @Query(
      "select count(g) > 0 from Game g "
          + "where g.status = :live and (g.white.id = :userId or g.black.id = :userId)")
  boolean existsLiveByPlayer(@Param("userId") UUID userId, @Param("live") GameStatus live);

  @Query(
      value =
          "select g from Game g join fetch g.white join fetch g.black "
              + "where g.status <> :live and (g.white.id = :userId or g.black.id = :userId)",
      countQuery =
          "select count(g) from Game g where g.status <> :live and (g.white.id = :userId or g.black.id = :userId)")
  Page<Game> findFinishedByPlayer(
      @Param("userId") UUID userId, @Param("live") GameStatus live, Pageable pageable);

  @Query("select g from Game g join fetch g.white join fetch g.black where g.id = :id")
  Optional<Game> findWithPlayers(@Param("id") UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select g from Game g join fetch g.white join fetch g.black where g.id = :id")
  Optional<Game> findForUpdate(@Param("id") UUID id);

  /** Games left live by a stopped server can never finish: close them without a PGN. */
  @Modifying
  @Query(
      "update Game g set g.status = :abandoned, g.result = '*', g.termination = :reason, g.endedAt = :now "
          + "where g.status = :live")
  int abandonLiveGames(
      @Param("live") GameStatus live,
      @Param("abandoned") GameStatus abandoned,
      @Param("reason") String reason,
      @Param("now") OffsetDateTime now);
}
