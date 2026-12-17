package com.admitflow.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import com.admitflow.auth.StaffAccount;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.support.Repositories;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The tenant rule, checked on every repository in the app, so a new one can't forget it (CLAUDE.md §6):
 * for an entity with an {@code institutionId}, every repository method takes {@code UUID institutionId},
 * except {@code save} and methods marked {@link CrossTenant}. A JpaRepository (findById, findAll...) fails this.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class TenantRepositoryRulesTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    ListableBeanFactory beans;

    @Test
    void everyTenantRepositoryMethodIsScopedByInstitution() {
        Repositories repositories = new Repositories(beans);
        List<String> unscoped = new ArrayList<>();
        int tenantRepositories = 0;
        for (Class<?> entity : repositories) {
            if (hasInstitutionId(entity)) {
                tenantRepositories++;
                unscoped.addAll(unscopedMethods(
                        repositories.getRepositoryInformationFor(entity).orElseThrow().getRepositoryInterface()));
            }
        }
        assertThat(tenantRepositories).isPositive();
        assertThat(unscoped)
                .as("These methods can read another institution's records. Add a 'UUID institutionId' parameter "
                        + "(from CurrentTenant), or mark a deliberate exception with @CrossTenant(reason = ...)")
                .isEmpty();
    }

    @Test
    void theRuleCatchesAPlainJpaRepository() {
        assertThat(unscopedMethods(UnsafeRepository.class)).contains("UnsafeRepository.findById", "UnsafeRepository.findAll");
    }

    interface UnsafeRepository extends JpaRepository<StaffAccount, UUID> {
    }

    static List<String> unscopedMethods(Class<?> repository) {
        return Arrays.stream(repository.getMethods())
                .filter(m -> !m.getName().equals("save") && !m.isAnnotationPresent(CrossTenant.class))
                .filter(m -> Arrays.stream(m.getParameters())
                        .noneMatch(p -> p.getType() == UUID.class && p.getName().equals("institutionId")))
                .map(m -> repository.getSimpleName() + "." + m.getName())
                .distinct()
                .toList();
    }

    private static boolean hasInstitutionId(Class<?> entity) {
        for (Class<?> c = entity; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals("institutionId")) {
                    return true;
                }
            }
        }
        return false;
    }
}
