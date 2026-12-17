package com.admitflow.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Finds the institution named on a public form (register, sign in). After sign-in, use {@link CurrentTenant}. */
public interface InstitutionRepository extends Repository<Institution, UUID> {

    @Query("select i from Institution i where upper(i.code) = upper(trim(:code)) and i.status = 'ACTIVE'")
    Optional<Institution> findActiveByCode(String code);

    /** Takes the next number and makes other submissions of this institution wait until this transaction ends. */
    @Query(nativeQuery = true, value = """
            update {h-schema}institution set last_application_number = last_application_number + 1
            where institution_id = :institutionId returning last_application_number""")
    Long nextApplicationNumber(UUID institutionId);
}
