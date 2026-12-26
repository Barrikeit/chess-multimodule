package dev.barrikeit.model.domain;

import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.springframework.data.entity.GenericEntity;
import dev.barrikeit.util.constants.EntityConstants;
import dev.barrikeit.util.enums.ChallengeStatus;
import dev.barrikeit.util.enums.ColorPreference;
import dev.barrikeit.util.enums.RatingCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@SuperBuilder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = EntityConstants.CHALLENGES)
public class Challenge extends GenericEntity<UUID> {

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_CREATOR, nullable = false, updatable = false)
  private User creator;

  /** Null = open to anyone; set = a direct challenge (e.g. a rematch offer). */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = EntityConstants.ID_OPPONENT, updatable = false)
  private User opponent;

  @NotNull
  @Size(max = 30)
  @Column(name = EntityConstants.TIME_CONTROL, nullable = false, length = 30, updatable = false)
  private String timeControl;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.CATEGORY, nullable = false, length = 20, updatable = false)
  private RatingCategory category;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.VARIANT, nullable = false, length = 10, updatable = false)
  private VariationType variant;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.COLOR, nullable = false, length = 10, updatable = false)
  private ColorPreference color;

  @Column(name = EntityConstants.RATED, nullable = false, updatable = false)
  private boolean rated;

  @Column(name = EntityConstants.MIN_RATING, updatable = false)
  private Integer minRating;

  @Column(name = EntityConstants.MAX_RATING, updatable = false)
  private Integer maxRating;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.STATUS, nullable = false, length = 20)
  private ChallengeStatus status;

  /** The game created when the challenge was accepted. */
  @Column(name = EntityConstants.ID_GAME)
  private UUID gameId;

  /** For a rematch offer: the finished game it asks to replay. */
  @Column(name = EntityConstants.ID_REMATCH_OF, updatable = false)
  private UUID rematchOf;

  @NotNull
  @Column(name = EntityConstants.CREATED_AT, nullable = false, updatable = false,
      columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime createdAt;

  @NotNull
  @Column(name = EntityConstants.EXPIRES_AT, nullable = false, updatable = false,
      columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime expiresAt;

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Challenge e)) return false;
    return id != null && Objects.equals(id, e.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "Challenge{" + "id=" + id + '}';
  }
}
