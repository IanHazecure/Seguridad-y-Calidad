package com.gamerevents.controller;

import com.gamerevents.model.Profile;
import com.gamerevents.model.User;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProfileControllerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RedirectAttributes redirectAttributes;

    private ProfileController controller;

    @BeforeEach
    void setUp() {
        controller = new ProfileController(userRepository);
    }

    private UserDetails userDetails(String email) {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn(email);
        return userDetails;
    }

    @Test
    void profileShowsUserAndProfile() {
        User user = new User("Name", "u@test.com", "pw", "USER");
        Profile profile = new Profile(user);
        user.setProfile(profile);
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.profile(userDetails("u@test.com"), model);

        assertThat(view).isEqualTo("profile");
        assertThat(model.getAttribute("user")).isSameAs(user);
        assertThat(model.getAttribute("profile")).isSameAs(profile);
    }

    @Test
    void profileWithUnknownUserThrows() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.profile(userDetails("ghost@test.com"), new ExtendedModelMap()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Authenticated user was not found");
    }

    @Test
    void updateProfileWithExistingProfile() {
        User user = new User("Name", "u@test.com", "pw", "USER");
        Profile profile = new Profile(user);
        user.setProfile(profile);
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String view = controller.updateProfile(userDetails("u@test.com"), "player1",
                "https://example.com/a.png", "Melee", true, redirectAttributes);

        assertThat(view).isEqualTo("redirect:/profile");
        verify(redirectAttributes).addFlashAttribute("updated", "Perfil actualizado correctamente.");
        assertThat(profile.getUsername()).isEqualTo("player1");
        assertThat(profile.getAvatarUrl()).isEqualTo("https://example.com/a.png");
        assertThat(profile.getFavoriteGames()).isEqualTo("Melee");
        assertThat(profile.isNotificationsEnabled()).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void updateProfileCreatesProfileWhenMissing() {
        User user = new User("Name", "u@test.com", "pw", "USER");
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String view = controller.updateProfile(userDetails("u@test.com"), "player1", "", "", false, redirectAttributes);

        assertThat(view).isEqualTo("redirect:/profile");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getProfile()).isNotNull();
        assertThat(captor.getValue().getProfile().getUser()).isSameAs(user);
        assertThat(captor.getValue().getProfile().getUsername()).isEqualTo("player1");
        assertThat(captor.getValue().getProfile().isNotificationsEnabled()).isFalse();
    }

    @Test
    void updateProfileWithUnknownUserThrows() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.updateProfile(userDetails("ghost@test.com"), "x", "", "", false, redirectAttributes))
                .isInstanceOf(IllegalStateException.class);
    }
}
