package dev.barrikeit.model.repository;

import dev.barrikeit.model.domain.Puzzle;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public interface PuzzleRepository extends GenericRepository<Puzzle, Long> {

  Page<Puzzle> findByEnabledTrue(Pageable pageable);

  Optional<Puzzle> findByIdAndEnabledTrue(Long id);
}
