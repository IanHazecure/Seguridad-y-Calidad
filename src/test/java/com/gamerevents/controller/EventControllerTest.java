package com.gamerevents.controller;

import com.gamerevents.model.Event;
import com.gamerevents.model.Game;
import com.gamerevents.model.User;
import com.gamerevents.repository.EventRepository;
import com.gamerevents.repository.GameRepository;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventControllerTest {

    private static final LocalDateTime START = LocalDateTime.of(2027, 1, 30, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2027, 1, 31, 18, 0);

    @Mock
    private EventRepository eventRepository;
    @Mock
    private GameRepository gameRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RedirectAttributes redirectAttributes;

    private EventController controller;
    private ExtendedModelMap model;

    @BeforeEach
    void setUp() {
        controller = new EventController(eventRepository, gameRepository, userRepository);
        model = new ExtendedModelMap();
    }

    private UserDetails userDetails(String email, String... authorities) {
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn(email);
        java.util.Collection<? extends org.springframework.security.core.GrantedAuthority> authoritiesCollection =
                Set.of(authorities).stream().map(SimpleGrantedAuthority::new).toList();
        doReturn(authoritiesCollection).when(userDetails).getAuthorities();
        return userDetails;
    }

    private User user(String email) {
        return new User("Name", email, "pw", "USER");
    }

    private void setId(Event event, long id) {
        try {
            Field field = Event.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(event, id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    private String createPost(UserDetails userDetails) {
        return controller.createEvent(userDetails, "Title", "Desc", START, END, "Chile", "Addr", "Tournament",
                "Melee", "GameCube", "Org", true, true, false, redirectAttributes);
    }

    @Test
    void eventsWithoutFilters() {
        List<Event> events = List.of(new Event());
        when(eventRepository.search(null, null, null, null)).thenReturn(events);

        String view = controller.events(null, null, null, null, model);

        assertThat(view).isEqualTo("events");
        assertThat(model.getAttribute("events")).isSameAs(events);
        assertThat(model.getAttribute("category")).isEqualTo("");
        assertThat(model.getAttribute("location")).isEqualTo("");
        assertThat(model.getAttribute("from")).isEqualTo("");
        assertThat(model.getAttribute("to")).isEqualTo("");
    }

    @Test
    void eventsWithFilters() {
        LocalDate from = LocalDate.of(2027, 1, 30);
        LocalDate to = LocalDate.of(2027, 1, 31);
        when(eventRepository.search("Tournament", "chi", from.atStartOfDay(),
                to.plusDays(1).atStartOfDay().minusNanos(1))).thenReturn(List.of());

        String view = controller.events("Tournament", "chi", from, to, model);

        assertThat(view).isEqualTo("events");
        assertThat(model.getAttribute("category")).isEqualTo("Tournament");
        assertThat(model.getAttribute("location")).isEqualTo("chi");
        assertThat(model.getAttribute("from")).isEqualTo(from);
        assertThat(model.getAttribute("to")).isEqualTo(to);
    }

    @Test
    void createEventForm() {
        String view = controller.createEvent(userDetails("admin@test.com", "ROLE_ADMIN"), model, redirectAttributes);
        assertThat(view).isEqualTo("event-form");
        assertThat(model.getAttribute("event")).isInstanceOf(Event.class);
        assertThat(model.getAttribute("formTitle")).isEqualTo("Crear evento");
        assertThat(model.getAttribute("formAction")).isEqualTo("/events/create");
    }

    @Test
    void createEventFormForbiddenForNonAdmin() {
        String view = controller.createEvent(userDetails("u@test.com", "ROLE_USER"), model, redirectAttributes);
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "Solo los administradores pueden crear eventos.");
        assertThat(model.getAttribute("event")).isNull();
    }

    @Test
    void createEventFormForbiddenForAnonymous() {
        String view = controller.createEvent(null, model, redirectAttributes);
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "Solo los administradores pueden crear eventos.");
    }

    @Test
    void createEventPostForbiddenForNonAdmin() {
        String view = createPost(userDetails("u@test.com", "ROLE_USER"));
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "Solo los administradores pueden crear eventos.");
        verify(eventRepository, never()).save(any());
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void createEventWithInvalidDatesRedirectsBack() {
        String view = controller.createEvent(userDetails("u@test.com", "ROLE_ADMIN"), "T", "D", END, START, "L", "A", "C",
                "G", "P", "O", false, false, false, redirectAttributes);
        assertThat(view).isEqualTo("redirect:/events/create");
        verify(redirectAttributes).addFlashAttribute("error", "La fecha de término debe ser posterior a la fecha de inicio.");
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEventWithExistingGame() {
        User creator = user("u@test.com");
        Game existing = new Game("Melee", "GameCube");
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(creator));
        when(gameRepository.findByName("Melee")).thenReturn(Optional.of(existing));
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event event = invocation.getArgument(0);
            setId(event, 42L);
            return event;
        });

        String view = createPost(userDetails("u@test.com", "ROLE_ADMIN"));

        assertThat(view).isEqualTo("redirect:/events/42");
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        Event saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Title");
        assertThat(saved.isFeatured()).isTrue();
        assertThat(saved.isParkingAvailable()).isTrue();
        assertThat(saved.isPublicTransportAvailable()).isFalse();
        assertThat(saved.getOrganizer()).isEqualTo("Org");
        assertThat(saved.getCreatedBy()).isSameAs(creator);
        assertThat(saved.getGames()).containsExactly(existing);
        verify(gameRepository, never()).save(any());
    }

    @Test
    void createEventWithNewGame() {
        when(userRepository.findByEmail("u@test.com")).thenReturn(Optional.of(user("u@test.com")));
        when(gameRepository.findByName("Melee")).thenReturn(Optional.empty());
        Game savedGame = new Game("Melee", "GameCube");
        when(gameRepository.save(any(Game.class))).thenReturn(savedGame);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event event = invocation.getArgument(0);
            setId(event, 43L);
            return event;
        });

        String view = createPost(userDetails("u@test.com", "ROLE_ADMIN"));

        assertThat(view).isEqualTo("redirect:/events/43");
        ArgumentCaptor<Game> gameCaptor = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).save(gameCaptor.capture());
        assertThat(gameCaptor.getValue().getName()).isEqualTo("Melee");
        assertThat(gameCaptor.getValue().getPlatform()).isEqualTo("GameCube");
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        assertThat(captor.getValue().getGames()).containsExactly(savedGame);
    }

    @Test
    void createEventWithUnknownUserThrows() {
        when(userRepository.findByEmail("ghost@test.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> createPost(userDetails("ghost@test.com", "ROLE_ADMIN")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Authenticated user was not found");
    }

    @Test
    void editEventByOwner() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        when(eventRepository.findDetailedById(5L)).thenReturn(Optional.of(event));

        String view = controller.editEvent(5L, userDetails("owner@test.com", "ROLE_USER"), model, redirectAttributes);

        assertThat(view).isEqualTo("event-form");
        assertThat(model.getAttribute("event")).isSameAs(event);
        assertThat(model.getAttribute("formTitle")).isEqualTo("Editar evento");
        assertThat(model.getAttribute("formAction")).isEqualTo("/events/5/edit");
    }

    @Test
    void editEventByAdmin() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        when(eventRepository.findDetailedById(5L)).thenReturn(Optional.of(event));

        String view = controller.editEvent(5L, userDetails("admin@test.com", "ROLE_ADMIN"), model, redirectAttributes);

        assertThat(view).isEqualTo("event-form");
    }

    @Test
    void editEventForbiddenForNonOwner() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        when(eventRepository.findDetailedById(5L)).thenReturn(Optional.of(event));

        String view = controller.editEvent(5L, userDetails("other@test.com", "ROLE_USER"), model, redirectAttributes);

        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "No tienes permiso para editar este evento.");
        assertThat(model.getAttribute("event")).isNull();
    }

    @Test
    void editEventWithoutCreatorForbiddenForNonAdmin() {
        Event event = new Event();
        when(eventRepository.findDetailedById(5L)).thenReturn(Optional.of(event));

        String view = controller.editEvent(5L, userDetails("other@test.com", "ROLE_USER"), model, redirectAttributes);

        assertThat(view).isEqualTo("redirect:/events");
    }

    @Test
    void editEventNotFoundRedirects() {
        when(eventRepository.findDetailedById(99L)).thenReturn(Optional.empty());
        String view = controller.editEvent(99L, userDetails("u@test.com"), model, redirectAttributes);
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "No se encontró el evento.");
    }

    private String updatePost(long id, UserDetails userDetails, LocalDateTime start, LocalDateTime end) {
        return controller.updateEvent(id, userDetails, "NewTitle", "NewDesc", start, end, "NewLoc", "NewAddr",
                "NewCat", "Melee", "GameCube", "NewOrg", true, false, true, redirectAttributes);
    }

    @Test
    void updateEventNotFound() {
        when(eventRepository.findDetailedById(9L)).thenReturn(Optional.empty());
        String view = updatePost(9L, userDetails("u@test.com"), START, END);
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "No tienes permiso para editar este evento.");
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEventForbidden() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        when(eventRepository.findDetailedById(9L)).thenReturn(Optional.of(event));
        String view = updatePost(9L, userDetails("other@test.com", "ROLE_USER"), START, END);
        assertThat(view).isEqualTo("redirect:/events");
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEventWithInvalidDates() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        when(eventRepository.findDetailedById(9L)).thenReturn(Optional.of(event));
        String view = updatePost(9L, userDetails("owner@test.com", "ROLE_USER"), END, START);
        assertThat(view).isEqualTo("redirect:/events/9/edit");
        verify(redirectAttributes).addFlashAttribute("error", "La fecha de término debe ser posterior a la fecha de inicio.");
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEventValidReplacesGame() {
        Event event = new Event();
        event.setCreatedBy(user("owner@test.com"));
        event.getGames().add(new Game("Old", "OldPlatform"));
        Game game = new Game("Melee", "GameCube");
        when(eventRepository.findDetailedById(9L)).thenReturn(Optional.of(event));
        when(gameRepository.findByName("Melee")).thenReturn(Optional.of(game));

        String view = updatePost(9L, userDetails("owner@test.com", "ROLE_USER"), START, END);

        assertThat(view).isEqualTo("redirect:/events/9");
        assertThat(event.getTitle()).isEqualTo("NewTitle");
        assertThat(event.getDescription()).isEqualTo("NewDesc");
        assertThat(event.getStartDate()).isEqualTo(START);
        assertThat(event.getEndDate()).isEqualTo(END);
        assertThat(event.getLocation()).isEqualTo("NewLoc");
        assertThat(event.getAddress()).isEqualTo("NewAddr");
        assertThat(event.getCategory()).isEqualTo("NewCat");
        assertThat(event.getOrganizer()).isEqualTo("NewOrg");
        assertThat(event.isFeatured()).isTrue();
        assertThat(event.isParkingAvailable()).isFalse();
        assertThat(event.isPublicTransportAvailable()).isTrue();
        assertThat(event.getGames()).containsExactly(game);
        verify(eventRepository).save(event);
    }

    @Test
    void eventDetailsFound() {
        Event event = new Event();
        when(eventRepository.findDetailedById(3L)).thenReturn(Optional.of(event));
        String view = controller.eventDetails(3L, model, redirectAttributes);
        assertThat(view).isEqualTo("event-details");
        assertThat(model.getAttribute("event")).isSameAs(event);
    }

    @Test
    void eventDetailsNotFound() {
        when(eventRepository.findDetailedById(3L)).thenReturn(Optional.empty());
        String view = controller.eventDetails(3L, model, redirectAttributes);
        assertThat(view).isEqualTo("redirect:/events");
        verify(redirectAttributes).addFlashAttribute("error", "No se encontró el evento.");
    }
}
