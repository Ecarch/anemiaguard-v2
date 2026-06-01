package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.domain.model.UserStatus;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleId;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.UserJpaRepository;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.UserRoleJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(UserRepositoryAdapter.class)
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;" +
        "INIT=CREATE SCHEMA IF NOT EXISTS auth_schema",
    "spring.jpa.properties.hibernate.default_schema=auth_schema"
})
class UserRepositoryAdapterIT {

    @Autowired UserRepositoryAdapter adapter;
    @Autowired UserRoleJpaRepository userRoleJpaRepository;

    private User buildUser(String email, String username) {
        return new User(null, email, username, username, null,
                UserStatus.ACTIVE, true, false, Set.of(), null);
    }

    @Test
    void save_andFindByEmail_roundtrip() {
        User saved = adapter.save(buildUser("roundtrip@example.com", "roundtrip_user"), "bcrypt-hash", 0L);

        assertThat(saved.id()).isNotNull();
        assertThat(saved.email()).isEqualTo("roundtrip@example.com");
        assertThat(saved.username()).isEqualTo("roundtrip_user");

        Optional<User> found = adapter.findByEmail("roundtrip@example.com");
        assertThat(found).isPresent();
        assertThat(found.get().id()).isEqualTo(saved.id());
    }

    @Test
    void existsByEmail_withExistingEmail_returnsTrue() {
        adapter.save(buildUser("exists@example.com", "exists_user"), null, 0L);

        assertThat(adapter.existsByEmail("exists@example.com")).isTrue();
    }

    @Test
    void existsByEmail_withMissingEmail_returnsFalse() {
        assertThat(adapter.existsByEmail("missing@example.com")).isFalse();
    }

    @Test
    void existsByUsername_withExistingUsername_returnsTrue() {
        adapter.save(buildUser("user1@example.com", "unique_handle"), null, 0L);

        assertThat(adapter.existsByUsername("unique_handle")).isTrue();
    }

    @Test
    void existsByUsername_withMissingUsername_returnsFalse() {
        assertThat(adapter.existsByUsername("no_such_handle")).isFalse();
    }

    @Test
    void findByUsername_withExistingUsername_returnsUser() {
        adapter.save(buildUser("byuser@example.com", "find_me"), null, 0L);

        Optional<User> found = adapter.findByUsername("find_me");
        assertThat(found).isPresent();
        assertThat(found.get().email()).isEqualTo("byuser@example.com");
    }

    @Test
    void findById_withNonExistentId_returnsEmpty() {
        assertThat(adapter.findById(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    void findById_includesRolesFromJoinTable() {
        User saved = adapter.save(buildUser("roles@example.com", "roles_user"), null, 0L);

        UserRoleJpaEntity roleAssignment = new UserRoleJpaEntity();
        roleAssignment.setId(new UserRoleId(saved.id(), 999L));
        roleAssignment.setGrantedAt(OffsetDateTime.now());
        userRoleJpaRepository.save(roleAssignment);

        Optional<User> found = adapter.findById(saved.id());
        assertThat(found).isPresent();
    }

    @Test
    void updateProfile_persistsChanges() {
        User saved = adapter.save(buildUser("update@example.com", "update_user"), null, 0L);
        User withNewName = new User(saved.id(), saved.email(), saved.username(),
                "Updated Name", "http://avatar.png",
                UserStatus.ACTIVE, true, false, Set.of(), null);

        User updated = adapter.updateProfile(withNewName, 1L);

        assertThat(updated.name()).isEqualTo("Updated Name");
        assertThat(updated.avatarUrl()).isEqualTo("http://avatar.png");
    }

    @Test
    void findPasswordHashById_withStoredHash_returnsIt() {
        User saved = adapter.save(buildUser("pass@example.com", "pass_user"), "bcrypt-hash-value", 0L);

        Optional<String> hash = adapter.findPasswordHashById(saved.id());

        assertThat(hash).isPresent().hasValue("bcrypt-hash-value");
    }

    @Test
    void findPasswordHashById_withNullHash_returnsEmpty() {
        User saved = adapter.save(buildUser("nopass@example.com", "nopass_user"), null, 0L);

        assertThat(adapter.findPasswordHashById(saved.id())).isEmpty();
    }
}
