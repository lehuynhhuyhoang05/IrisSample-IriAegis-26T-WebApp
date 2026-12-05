package vn.iriaegis.jobs;

import java.util.Optional;
import java.util.UUID;

import vn.iriaegis.auth.Account;

public interface JobSource {
    Optional<JobView> findJob(Account actor, UUID id);
}
