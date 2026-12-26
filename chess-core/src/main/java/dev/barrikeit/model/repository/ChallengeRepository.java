package dev.barrikeit.model.repository;

import dev.barrikeit.model.domain.Challenge;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import dev.barrikeit.util.enums.ChallengeStatus;
import dev.barrikeit.util.enums.RatingCategory;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ChallengeRepository extends GenericRepository<Challenge, UUID> {

  /** Open seeks anyone can accept, newest first. */
  @Query(
      "select c from Challenge c join fetch c.creator "
          + "where c.status = :open and c.opponent is null and c.expiresAt > :now "
          + "order by c.createdAt desc")
  List<Challenge> findOpenSeeks(@Param("open") ChallengeStatus open, @Param("now") OffsetDateTime now);

  @Query(
      "select c from Challenge c join fetch c.creator "
          + "where c.status = :open and c.opponent is null and c.expiresAt > :now and c.category = :category "
          + "order by c.createdAt desc")
  List<Challenge> findOpenSeeksByCategory(
      @Param("open") ChallengeStatus open,
      @Param("now") OffsetDateTime now,
      @Param("category") RatingCategory category);

  /** Open challenges the user posted, or that were sent directly to them. */
  @Query(
      "select c from Challenge c join fetch c.creator left join fetch c.opponent "
          + "where c.status = :open and c.expiresAt > :now "
          + "and (c.creator.id = :userId or c.opponent.id = :userId) order by c.createdAt desc")
  List<Challenge> findOpenForUser(
      @Param("open") ChallengeStatus open, @Param("now") OffsetDateTime now, @Param("userId") UUID userId);

  Optional<Challenge> findFirstByCreator_IdAndStatusAndOpponentIsNull(UUID creatorId, ChallengeStatus status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "select c from Challenge c join fetch c.creator left join fetch c.opponent where c.id = :id")
  Optional<Challenge> findForUpdate(@Param("id") UUID id);
}
