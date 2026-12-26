package dev.barrikeit.model.domain;

import dev.barrikeit.springframework.data.entity.GenericEntity;
import dev.barrikeit.util.constants.EntityConstants;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = EntityConstants.USER_PUZZLES)
public class UserPuzzle extends GenericEntity<UUID> {

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_USER, nullable = false, updatable = false)
  private User user;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_PUZZLE, nullable = false, updatable = false)
  private Puzzle puzzle;

  @Column(name = EntityConstants.SOLVED, nullable = false)
  private boolean solved;

  @NotNull
  @Column(name = EntityConstants.ATTEMPTS, nullable = false)
  private Integer attempts;

  @Column(name = EntityConstants.FIRST_SOLVED_AT, columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime firstSolvedAt;

  @Column(name = EntityConstants.LAST_ATTEMPT_AT, columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime lastAttemptAt;

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof UserPuzzle e)) return false;
    return id != null && Objects.equals(id, e.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "UserPuzzle{" + "id=" + id + '}';
  }
}
