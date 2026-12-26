package dev.barrikeit.model.domain;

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
@Table(name = EntityConstants.USER_RATINGS)
public class UserRating extends GenericEntity<UUID> {

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = EntityConstants.ID_USER, nullable = false, updatable = false)
  private User user;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = EntityConstants.CATEGORY, nullable = false, length = 20, updatable = false)
  private RatingCategory category;

  @NotNull
  @Column(name = EntityConstants.RATING, nullable = false)
  private Integer rating;

  @NotNull
  @Column(name = EntityConstants.GAMES_PLAYED, nullable = false)
  private Integer gamesPlayed;

  @Column(name = EntityConstants.UPDATED_AT, columnDefinition = EntityConstants.DATE_COLUMN_DEFINITION)
  private OffsetDateTime updatedAt;

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof UserRating e)) return false;
    return id != null && Objects.equals(id, e.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }

  @Override
  public String toString() {
    return "UserRating{" + "id=" + id + '}';
  }
}
