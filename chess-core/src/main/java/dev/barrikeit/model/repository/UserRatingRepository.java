package dev.barrikeit.model.repository;

import dev.barrikeit.model.domain.UserRating;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import dev.barrikeit.util.enums.RatingCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRatingRepository extends GenericRepository<UserRating, UUID> {

  Optional<UserRating> findByUser_IdAndCategory(UUID userId, RatingCategory category);

  List<UserRating> findByUser_Id(UUID userId);

  List<UserRating> findByUser_UsernameIgnoreCase(String username);
}
