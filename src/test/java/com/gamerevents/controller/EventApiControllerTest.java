package com.gamerevents.controller;

import com.gamerevents.dto.EventRequest;
import com.gamerevents.dto.EventResponse;
import com.gamerevents.model.Event;
import com.gamerevents.model.Game;
import com.gamerevents.model.User;
import com.gamerevents.repository.EventRepository;
import com.gamerevents.repository.GameRepository;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventApiControllerTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 30, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2027, 1, 31, 18, 0);

    @Mock
    private EventRepository eventRepository;
    @Mock
    private GameRepository gameRepository;
    @Mock
    private UserRepository userRepository;

    private EventApiController controller;

    @BeforeEach
    void setUp() {
        controller = new EventApiController(eventRepository, gameRepository, userRepository);
    }

    private Event event(long id) {
        Event event = new Event("Title", "Desc", START, END, "Chile", "Addr", "Tournament");
        try {
            Field field = Event.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(event, id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
        event.setFeatured(true);
        event.setOrganizer("Org");
        event.setMainSpeakers("Speakers");
        event.getGames().add(new Game("Melee", "GameCube"));
        return event;
    }

    private UserDetails userDetails(String email) {
        return userDetails(email, "ROLE_ADMIN");
    }

    private UserDetails userDetails(String email, String authority) {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn(email);
        java.util.Collection<? extends org.springframework.security.core.GrantedAuthority> granted =
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(authority));
        org.mockito.Mockito.doReturn(granted).when(userDetails).getAuthorities();
        return userDetails;
    }

    private EventRequest request() {
        return new EventRequest("Title", "Desc", START, END, "Chile", "Addr", "Tournament", "Melee", "GameCube", "Org");
    }

    @Test
    void getEventsEmpty() {
        when(eventRepository.findAllDetailedByOrderByStartDateAsc()).thenReturn(List.of());
        assertThat(controller.getEvents()).isEmpty();
    }

    @Test
    void getEventsMapsDetailedEvents() {
        when(eventRepository.findAllDetailedByOrderByStartDateAsc()).thenReturn(List.of(event(1L), event(2L)));
        List<EventResponse> responses = controller.getEvents();
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).id()).isEqualTo(1L);
        assertThat(responses.get(0).title()).isEqualTo("Title");
        assertThat(responses.get(0).featured()).isTrue();
        assertThat(responses.get(0).organizer()).isEqualTo("Org");
        assertThat(responses.get(0).mainSpeakers()).isEqualTo("Speakers");
        assertThat(responses.get(0).games()).containsExactly("Melee");
    }

    @Test
    void getEventFound() {
        when(eventRepository.findDetailedById(1L)).thenReturn(Optional.of(event(1L)));
        var response = controller.getEvent(1L);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(1L);
    }

    @Test
    void getEventNotFound() {
        when(eventRepository.findDetailedById(99L)).thenReturn(Optional.empty());
        var response = controller.getEvent(99L);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    void createEventWithExistingGame() {
        User user = new User("Name", "u@test.com", "pw", "USER");
        Game game = new Game("Melee", "GameCube");
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user));
        when(gameRepository.findByName("Melee")).thenReturn(Optional.of(game));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event saved = invocation.getArgument(0);
            assertThat(saved.getCreatedBy()).isSameAs(user);
            assertThat(saved.getGames()).containsExactly(game);
            assertThat(saved.getOrganizer()).isEqualTo("Org");
            try {
                Field field = Event.class.getDeclaredField("id");
                field.setAccessible(true);
                field.set(saved, 7L);
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
            return saved;
        });

        var response = controller.createEvent(request(), userDetails("u@test.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(7L);
        assertThat(response.getBody().games()).containsExactly("Melee");
        verify(gameRepository, never()).save(any());
    }

    @Test
    void createEventWithNewGame() {
        when(userRepository.findByEmail("u@test.com"))
                .thenReturn(Optional.of(new User("Name", "u@test.com", "pw", "USER")));
        when(gameRepository.findByName("Melee")).thenReturn(Optional.empty());
        Game newGame = new Game("Melee", "GameCube");
        when(gameRepository.save(any(Game.class))).thenReturn(newGame);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.createEvent(request(), userDetails("u@test.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(gameRepository).save(any(Game.class));
        assertThat(response.getBody().games()).containsExactly("Melee");
    }

    @Test
    void createEventForbiddenForNonAdmin() {
        var response = controller.createEvent(request(), userDetails("u@test.com", "ROLE_USER"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNull();
        verify(userRepository, never()).findByEmail(any());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEventForbiddenForAnonymous() {
        var response = controller.createEvent(request(), null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEventWithUnknownUserThrows() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.createEvent(request(), userDetails("ghost@test.com")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Authenticated user was not found");
        verify(eventRepository, never()).save(any());
    }
}
