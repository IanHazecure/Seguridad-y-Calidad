package com.gamerevents.controller;

import com.gamerevents.dto.AuthRequest;
import com.gamerevents.dto.RegisterRequest;
import com.gamerevents.model.User;
import com.gamerevents.repository.UserRepository;
import com.gamerevents.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthApiControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    private AuthApiController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthApiController(authenticationManager, userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerCreatesUserWithEncodedPasswordAndProfile() {
        when(userRepository.existsByEmail("u@test.com")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("encoded-secret");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.register(new RegisterRequest("Name", "u@test.com", "secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Name");
        assertThat(saved.getEmail()).isEqualTo("u@test.com");
        assertThat(saved.getPassword()).isEqualTo("encoded-secret");
        assertThat(saved.getRole()).isEqualTo("USER");
        assertThat(saved.getProfile()).isNotNull();
        assertThat(saved.getProfile().getUser()).isSameAs(saved);
        assertThat(saved.getProfile().getUsername()).isEqualTo("Name");
        assertThat(saved.getProfile().isNotificationsEnabled()).isTrue();
    }

    @Test
    void registerDuplicateEmailReturnsConflict() {
        when(userRepository.existsByEmail("u@test.com")).thenReturn(true);
        var response = controller.register(new RegisterRequest("Name", "u@test.com", "secret"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void loginReturnsBearerToken() {
        Authentication authentication = mock(Authentication.class);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtService.generateToken(authentication)).thenReturn("token123");

        var response = controller.login(new AuthRequest("u@test.com", "secret"));

        assertThat(response.token()).isEqualTo("token123");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("u@test.com");
        assertThat(captor.getValue().getCredentials()).isEqualTo("secret");
    }

    @Test
    void loginWithBadCredentialsThrows() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));
        assertThatThrownBy(() -> controller.login(new AuthRequest("u@test.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verify(jwtService, never()).generateToken(any());
    }
}
