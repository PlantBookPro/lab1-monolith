package com.plantarena.identity.application.gateway;

import com.plantarena.identity.domain.Email;
import com.plantarena.identity.domain.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface UserRepository {

    User save(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(Email email);

    List<User> findAll(int offset, int limit);

    long count();
}
