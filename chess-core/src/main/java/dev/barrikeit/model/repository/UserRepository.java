package dev.barrikeit.model.repository;

import dev.barrikeit.model.domain.User;
import dev.barrikeit.springframework.data.repository.FilterBaseRepository;
import dev.barrikeit.springframework.data.repository.GenericRepository;
import java.util.Optional;
import java.util.UUID;

import java.util.Collection;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends GenericRepository<User, UUID>, FilterBaseRepository<User> {

  Optional<User> findByUsernameEqualsIgnoreCase(String user);

  Optional<User> findByEmailEqualsIgnoreCase(String email);

  Optional<User> findByUsernameEqualsIgnoreCaseAndEmailEqualsIgnoreCase(String user, String email);

  /** Locks the row, so that attempts on the same account are counted one at a time. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<User> findWithLockByUsernameEqualsIgnoreCase(String user);

  /** Locks the rows (always in id order, so two callers cannot deadlock) while a game is created. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.id in :ids order by u.id")
  List<User> lockAllById(@Param("ids") Collection<UUID> ids);
}
