package dev.barrikeit.model.repository;

import dev.barrikeit.model.domain.UserPuzzle;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public interface UserPuzzleRepository extends GenericRepository<UserPuzzle, UUID> {

  Optional<UserPuzzle> findByUser_IdAndPuzzle_Id(UUID userId, Long puzzleId);

  List<UserPuzzle> findByUser_IdAndPuzzle_IdIn(UUID userId, Collection<Long> puzzleIds);
}
