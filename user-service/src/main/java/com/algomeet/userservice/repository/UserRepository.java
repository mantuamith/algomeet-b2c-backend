package com.algomeet.userservice.repository;

import com.algomeet.multitenancy.annotations.UsePublicSchema;
import com.algomeet.userservice.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    List<User> findAllByEmailIn(List<String> emails);

    @Query("SELECT u FROM User u WHERE LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<User> searchUsers(@Param("query") String query);

    //boolean deleteUserByEmail(String email);

    //boolean existsByEmailIgnoreCase(String email);

    void deleteByEmail(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByPhone(String phone);

    Optional<User> findByUsernameIgnoreCaseAndIsDeletedFalse(String username);
    Optional<User> findByEmailIgnoreCaseAndIsDeletedFalse(String email);
    
    @UsePublicSchema
    Optional<User> findByUserKey(UUID key);

    List<User> findAllByUserKeyIn(List<UUID> keys);

    List<User> findByUserKeyIn(Collection<UUID> keys);

    @Query("""
SELECT
u.id as id,
u.username as username,
u.email as email,
u.password as password,
r.name as role,
u.activeDeviceId as activeDeviceId,
u.userKey as userKey,
u.loginTypePolicy as loginTypePolicy,
u.tenantId as tenantId,
u.lang as lang,
u.passwordResetRequired as passwordResetRequired,
u.accountStatus as accountStatus,
d.name as departmentName
FROM User u
LEFT JOIN Role r ON r.id = u.roleId
LEFT JOIN UserDepartment ud ON ud.userId = u.id
LEFT JOIN Department d ON d.id = ud.departmentId
""")
    Page<UserSearchProjection> searchUsers(Pageable pageable);

    long countByIsDeletedFalse();

    @Query("""
SELECT COUNT(u)
FROM User u
LEFT JOIN u.role r
WHERE u.isDeleted = false
  AND UPPER(COALESCE(r.name, '')) <> UPPER(:excludedRole)
""")
    long countActiveUsersExcludingRole(@Param("excludedRole") String excludedRole);

    boolean existsByEmailIgnoreCaseAndIsDeletedFalse(String email);

    @Query("SELECT LOWER(u.email) FROM User u WHERE LOWER(u.email) IN :emails AND u.isDeleted = false")
    Set<String> findExistingEmails(@Param("emails") Set<String> emails);

    @Query("SELECT u.phone FROM User u WHERE u.phone IN :phones AND u.isDeleted = false")
    Set<String> findExistingPhones(@Param("phones") Set<String> phones);

    @Query("SELECT LOWER(u.username) FROM User u WHERE LOWER(u.username) IN :usernames AND u.isDeleted = false")
    Set<String> findExistingUsernames(@Param("usernames") Set<String> usernames);
}
