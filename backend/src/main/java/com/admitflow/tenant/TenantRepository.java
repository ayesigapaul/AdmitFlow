package com.admitflow.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

/**
 * Base for repositories of tenant records (every entity with an {@code institutionId}).
 *
 * <p>It deliberately does <b>not</b> extend {@code JpaRepository}: that would bring {@code findById} and {@code findAll},
 * which read across institutions. Every query method you add must take {@code UUID institutionId} (from
 * {@link CurrentTenant}, never from the request). {@code TenantRepositoryRulesTest} fails the build otherwise.
 * A deliberate exception needs {@link CrossTenant} with a reason.
 *
 * @param <T> entity with {@code id} and {@code institutionId} properties
 */
@NoRepositoryBean
public interface TenantRepository<T> extends Repository<T, UUID> {

    /** Found only inside this institution. Wrap with {@link CurrentTenant#require} to answer 404 otherwise. */
    Optional<T> findByInstitutionIdAndId(UUID institutionId, UUID id);

    <S extends T> S save(S entity);
}
