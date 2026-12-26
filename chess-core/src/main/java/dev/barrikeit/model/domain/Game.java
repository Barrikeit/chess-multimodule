package dev.barrikeit.model.domain;

import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.springframework.data.entity.GenericEntity;
import dev.barrikeit.util.constants.EntityConstants;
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
@Table(name = EntityConstants.GAMES)
public class Game extends GenericEntity<UUID> {

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_WHITE, nullable = false, updatable = false)
  private User white;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_BLACK, nullable = false, updatable = false)
  private User black;

  /** PGN TimeControl tag, e.g. {@code 300+3}. */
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

  @Column(name = EntityConstants.RATED, nullable = false, updatable = false)
  private boolean rated;

  /** Start position when it is not the standard one (Chess960); null otherwise. */
  @Size(max = 100)
  @Column(name = EntityConstants.INITIAL_FEN, length = 100, updatable = false)
  private String initialFen;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.STATUS, nullable = false, length = 30)
  private GameStatus status;

  /** {@code 1-0}, {@code 0-1}, {@code 1/2-1/2} or {@code *}; null while the game is live. */
  @Size(max = 7)
  @Column(name = EntityConstants.RESULT, length = 7)
  private String result;

  @Size(max = 255)
  @Column(name = EntityConstants.TERMINATION)
  private String termination;

  @NotNull
  @Column(name = EntityConstants.STARTED_AT, nullable = false, updatable = false,
      columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime startedAt;

  @Column(name = EntityConstants.ENDED_AT, columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime endedAt;

  /** The whole game. Null until the game ends: moves are written once, at the end. */
  @Column(name = EntityConstants.PGN, columnDefinition = "TEXT")
  private String pgn;

  @Column(name = EntityConstants.PLY_COUNT)
  private Integer plyCount;

  @Column(name = EntityConstants.WHITE_RATING_BEFORE)
  private Integer whiteRatingBefore;

  @Column(name = EntityConstants.WHITE_RATING_AFTER)
  private Integer whiteRatingAfter;

  @Column(name = EntityConstants.BLACK_RATING_BEFORE)
  private Integer blackRatingBefore;

  @Column(name = EntityConstants.BLACK_RATING_AFTER)
  private Integer blackRatingAfter;

  @Column(name = EntityConstants.ID_REMATCH_OF, updatable = false)
  private UUID rematchOf;

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Game e)) return false;
    return id != null && Objects.equals(id, e.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "Game{" + "id=" + id + '}';
  }
}
