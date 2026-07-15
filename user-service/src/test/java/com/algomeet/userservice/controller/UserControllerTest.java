package com.algomeet.userservice.controller;

import com.algomeet.userservice.dto.UserRequest;
import com.algomeet.userservice.dto.UserResponse;
import com.algomeet.userservice.exception.ResourceNotFoundException;
import com.algomeet.userservice.model.Role;
import com.algomeet.userservice.model.User;
import com.algomeet.userservice.repository.RoleRepository;
import com.algomeet.userservice.repository.UserProfileRepository;
import com.algomeet.userservice.repository.UserRepository;
import com.algomeet.userservice.service.UserQueryService;
import com.algomeet.userservice.util.MessageUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserQueryService userQueryService;
    @Mock private PasswordEncoder passwordEncoder;

    private UserController controller;

    @BeforeAll
    static void initMessageSource() {
        ReloadableResourceBundleMessageSource ms = new ReloadableResourceBundleMessageSource();
        ms.setBasename("classpath:messages");
        ms.setDefaultEncoding("UTF-8");
        ms.setUseCodeAsDefaultMessage(true);
        new MessageUtil(ms);
    }

    @BeforeEach
    void setUp() {
        controller = new UserController(
                userRepository, userProfileRepository, roleRepository,
                userQueryService, passwordEncoder
        );
    }

    private Role userRole() {
        Role role = new Role();
        role.setId(1L);
        role.setName("USER");
        return role;
    }

    @Test
    void createUserDefaultsToUserRoleWhenRoleNotSupplied() {
        UserRequest request = UserRequest.builder()
                .email("new@example.com")
                .username("newuser")
                .password("hashed")
                .build();

        when(userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse("new@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("newuser")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole()));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<?> response = controller.createUser(request);

        assertEquals(200, response.getStatusCode().value());
        verify(roleRepository).findByName("USER");
        verify(roleRepository, never()).findByName(eq("ADMIN"));
    }

    @Test
    void createUserPersistsGoogleAndAppleSub() {
        UserRequest request = UserRequest.builder()
                .email("social@example.com")
                .username("socialuser")
                .password("hashed")
                .googleSub("g-sub-1")
                .appleSub("a-sub-1")
                .build();

        when(userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse(anyString())).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole()));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        controller.createUser(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("g-sub-1", captor.getValue().getGoogleSub());
        assertEquals("a-sub-1", captor.getValue().getAppleSub());
    }

    @Test
    void createUserReturnsConflictWhenEmailAlreadyTaken() {
        UserRequest request = UserRequest.builder()
                .email("taken@example.com")
                .username("newuser")
                .build();

        when(userRepository.existsByEmailIgnoreCaseAndIsDeletedFalse("taken@example.com")).thenReturn(true);
        when(userRepository.existsByUsernameIgnoreCase("newuser")).thenReturn(false);

        ResponseEntity<?> response = controller.createUser(request);

        assertEquals(409, response.getStatusCode().value());
        verify(userRepository, never()).save(any());
    }

    @Test
    void getUserByGoogleSubReturnsUserWhenFound() {
        User user = new User();
        user.setGoogleSub("g-sub-1");
        user.setEmail("found@example.com");
        when(userRepository.findByGoogleSubAndIsDeletedFalse("g-sub-1")).thenReturn(Optional.of(user));

        ResponseEntity<UserResponse> response = controller.getUserByGoogleSub("g-sub-1");

        assertEquals(200, response.getStatusCode().value());
        assertEquals("found@example.com", response.getBody().getEmail());
    }

    @Test
    void getUserByGoogleSubReturns404WhenNotFound() {
        when(userRepository.findByGoogleSubAndIsDeletedFalse("missing")).thenReturn(Optional.empty());

        ResponseEntity<UserResponse> response = controller.getUserByGoogleSub("missing");

        assertEquals(404, response.getStatusCode().value());
    }

    @Test
    void linkSocialAccountSetsGoogleSubForGoogleProvider() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<UserResponse> response = controller.linkSocialAccount(1L, "GOOGLE", "g-sub-9");

        assertEquals("g-sub-9", user.getGoogleSub());
        assertEquals(200, response.getStatusCode().value());
    }

    @Test
    void linkSocialAccountSetsAppleSubForAppleProvider() {
        User user = new User();
        user.setId(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        controller.linkSocialAccount(2L, "apple", "a-sub-9");

        assertEquals("a-sub-9", user.getAppleSub());
    }

    @Test
    void linkSocialAccountRejectsUnsupportedProvider() {
        User user = new User();
        user.setId(3L);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> controller.linkSocialAccount(3L, "FACEBOOK", "sub"));
    }

    @Test
    void linkSocialAccountThrowsWhenUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> controller.linkSocialAccount(99L, "GOOGLE", "sub"));
    }
}
