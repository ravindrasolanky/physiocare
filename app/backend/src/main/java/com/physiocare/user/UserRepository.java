package com.physiocare.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameAndActiveTrue(String username);

    Optional<User> findByEmailAndActiveTrue(String email);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsernameAndClinicId(String username, Long clinicId);

    boolean existsByEmailAndClinicId(String email, Long clinicId);

    @Query("SELECT u FROM User u JOIN FETCH u.permissions WHERE u.id = :id")
    Optional<User> findByIdWithPermissions(@Param("id") Long id);

    @Query("SELECT u FROM User u JOIN FETCH u.permissions WHERE u.username = :username AND u.active = true")
    Optional<User> findByUsernameWithPermissions(@Param("username") String username);

    @Query("SELECT u FROM User u WHERE u.clinicId = :clinicId AND u.active = true AND u.role IN :roles")
    Set<User> findByClinicIdAndRoleIn(@Param("clinicId") Long clinicId, @Param("roles") Set<UserRole> roles);
}