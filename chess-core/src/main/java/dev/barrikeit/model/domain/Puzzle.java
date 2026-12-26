package dev.barrikeit.model.domain;

import dev.barrikeit.springframework.data.entity.GenericEntity;
import dev.barrikeit.util.constants.EntityConstants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Objects;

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
@Table(name = EntityConstants.PUZZLES)
public class Puzzle extends GenericEntity<Long> {

  @NotNull
  @Size(max = 255)
  @Column(name = EntityConstants.DESCRIPTION, nullable = false)
  private String description;

  /** The position before {@link #setupMove}. */
  @NotNull
  @Size(max = 100)
  @Column(name = EntityConstants.FEN, nullable = false, length = 100)
  private String fen;

  /** The opponent's intro move in UCI (e.g. {@code h8g8}), played before the player's first move. */
  @Size(max = 5)
  @Column(name = EntityConstants.SETUP_MOVE, length = 5)
  private String setupMove;

  /** UCI plies that solve the puzzle after the setup, player first, space separated. */
  @NotNull
  @Size(max = 500)
  @Column(name = EntityConstants.SOLUTION, nullable = false, length = 500)
  private String solution;

  @NotNull
  @Column(name = EntityConstants.RATING, nullable = false)
  private Integer rating;

  /** Comma separated tags, e.g. {@code mateIn1,backRankMate}. */
  @Size(max = 255)
  @Column(name = EntityConstants.THEMES)
  private String themes;

  @Column(name = EntityConstants.ENABLED, nullable = false)
  private boolean enabled;

  @Column(name = EntityConstants.CREATED_AT, nullable = false, updatable = false,
      columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime createdAt;

  @Column(name = EntityConstants.UPDATED_AT, columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime updatedAt;

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Puzzle e)) return false;
    return id != null && Objects.equals(id, e.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "Puzzle{" + "id=" + id + '}';
  }
}
