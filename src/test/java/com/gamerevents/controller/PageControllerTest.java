package com.gamerevents.controller;

import com.gamerevents.model.Event;
import com.gamerevents.model.User;
import com.gamerevents.repository.EventRepository;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PageControllerTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RedirectAttributes redirectAttributes;

    private PageController controller;

    @BeforeEach
    void setUp() {
        controller = new PageController(eventRepository, userRepository, passwordEncoder);
    }

    @Test
    void homeAddsFeaturedAndUpcomingEvents() {
        List<Event> featured = List.of(new Event());
        List<Event> upcoming = List.of(new Event(), new Event());
        when(eventRepository.findByFeaturedTrueOrderByStartDateAsc()).thenReturn(featured);
        when(eventRepository.findAllByOrderByStartDateAsc()).thenReturn(upcoming);
        ExtendedModelMap model = new ExtendedModelMap();
        assertThat(controller.home(model)).isEqualTo("home");
        assertThat(model.getAttribute("featuredEvents")).isSameAs(featured);
        assertThat(model.getAttribute("upcomingEvents")).isSameAs(upcoming);
    }

    @Test
    void loginAndRegisterPages() {
        assertThat(controller.login()).isEqualTo("login");
        assertThat(controller.register()).isEqualTo("register");
    }

    @Test
    void registerUserSuccess() {
        when(userRepository.existsByEmail("u@test.com")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String view = controller.registerUser("Name", "u@test.com", "secret", redirectAttributes);

        assertThat(view).isEqualTo("redirect:/login");
        verify(redirectAttributes).addFlashAttribute("registered", "Registro completado. Ya puedes iniciar sesión.");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("encoded");
        assertThat(captor.getValue().getRole()).isEqualTo("USER");
        assertThat(captor.getValue().getProfile().getUsername()).isEqualTo("Name");
        assertThat(captor.getValue().getProfile().isNotificationsEnabled()).isTrue();
    }

    @Test
    void registerUserDuplicateEmail() {
        when(userRepository.existsByEmail("u@test.com")).thenReturn(true);
        String view = controller.registerUser("Name", "u@test.com", "secret", redirectAttributes);
        assertThat(view).isEqualTo("redirect:/register");
        verify(redirectAttributes).addFlashAttribute("error", "Este correo electrónico ya está registrado.");
        verify(userRepository, never()).save(any());
    }
}
