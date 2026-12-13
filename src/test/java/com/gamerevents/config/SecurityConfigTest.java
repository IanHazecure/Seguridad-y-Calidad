package com.gamerevents.config;

import com.gamerevents.model.User;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private UserRepository userRepository;

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void passwordEncoderHashesAndMatches() {
        PasswordEncoder encoder = config.passwordEncoder();
        String hash = encoder.encode("secret");
        assertThat(hash).isNotEqualTo("secret");
        assertThat(encoder.matches("secret", hash)).isTrue();
        assertThat(encoder.matches("wrong", hash)).isFalse();
    }

    @Test
    void userDetailsServiceLoadsExistingUser() {
        when(userRepository.findByEmail("u@test.com"))
                .thenReturn(Optional.of(new User("Name", "u@test.com", "encoded-pw", "USER")));

        UserDetails userDetails = config.userDetailsService(userRepository).loadUserByUsername("u@test.com");

        assertThat(userDetails.getUsername()).isEqualTo("u@test.com");
        assertThat(userDetails.getPassword()).isEqualTo("encoded-pw");
        assertThat(userDetails.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
    }

    @Test
    void userDetailsServiceWithAdminRole() {
        when(userRepository.findByEmail("admin@test.com"))
                .thenReturn(Optional.of(new User("Admin", "admin@test.com", "encoded-pw", "ADMIN")));

        UserDetails userDetails = config.userDetailsService(userRepository).loadUserByUsername("admin@test.com");

        assertThat(userDetails.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    void userDetailsServiceThrowsWhenUserNotFound() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> config.userDetailsService(userRepository).loadUserByUsername("ghost@test.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    void authenticationManagerDelegatesToConfiguration() throws Exception {
        AuthenticationConfiguration configuration = mock(AuthenticationConfiguration.class);
        AuthenticationManager manager = mock(AuthenticationManager.class);
        when(configuration.getAuthenticationManager()).thenReturn(manager);
        assertThat(config.authenticationManager(configuration)).isSameAs(manager);
    }

    @Test
    void authenticationProviderIsDaoProvider() {
        UserDetailsService service = mock(UserDetailsService.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuthenticationProvider provider = config.authenticationProvider(service, encoder);
        assertThat(provider).isInstanceOf(DaoAuthenticationProvider.class);
    }
}
