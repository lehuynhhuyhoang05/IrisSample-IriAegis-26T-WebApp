package vn.iriaegis.jobs;

import java.time.OffsetDateTime;
import java.util.UUID;

public record JobView(UUID jobId, String status, OffsetDateTime createdAt, OffsetDateTime endedAt,
                      Object result, String error) {}
