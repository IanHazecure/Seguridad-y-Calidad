package com.gamerevents.config;

import com.gamerevents.model.Event;
import com.gamerevents.model.Game;
import com.gamerevents.model.Profile;
import com.gamerevents.model.User;
import com.gamerevents.repository.EventRepository;
import com.gamerevents.repository.GameRepository;
import com.gamerevents.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataInitializerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private GameRepository gameRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private CommandLineRunner runner() {
        return new DataInitializer().initializeData(userRepository, gameRepository, eventRepository, passwordEncoder);
    }

    @Test
    void initializeCreatesEverythingWhenDatabaseIsEmpty() throws Exception {
        when(passwordEncoder.encode(any())).thenAnswer(invocation -> "encoded:" + invocation.getArgument(0));
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(gameRepository.findByName("Super Smash Bros. Melee")).thenReturn(Optional.empty());
        when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventRepository.findByTitleWithGames(any())).thenReturn(Optional.empty());
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

        runner().run();

        // 3 user creations + 3 profile saves
        verify(userRepository, times(6)).save(any(User.class));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(6)).save(captor.capture());
        List<User> savedUsers = captor.getAllValues();
        assertThat(savedUsers).anySatisfy(u -> {
            assertThat(u.getEmail()).isEqualTo("test1@game.com");
            assertThat(u.getPassword()).isEqualTo("encoded:gamer123");
            assertThat(u.getProfile()).isNotNull();
            assertThat(u.getProfile().getUsername()).isEqualTo("Chape");
        });
        assertThat(savedUsers).anySatisfy(u -> assertThat(u.getRole()).isEqualTo("ADMIN"));

        verify(gameRepository).save(any(Game.class));
        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(eventCaptor.capture());
        Event event = eventCaptor.getValue();
        assertThat(event.getTitle()).isEqualTo("Zenkoku Taikai 5: Ultimate Chapter");
        assertThat(event.isFeatured()).isTrue();
        assertThat(event.isParkingAvailable()).isTrue();
        assertThat(event.isPublicTransportAvailable()).isTrue();
        assertThat(event.isFoodServiceAvailable()).isTrue();
        assertThat(event.isAccommodationAvailable()).isTrue();
        assertThat(event.getOrganizer()).isEqualTo("Zenkoku Taikai Team");
        assertThat(event.getCreatedBy()).isNotNull();
        assertThat(event.getCreatedBy().getEmail()).isEqualTo("test3@game.com");
        assertThat(event.getGames()).hasSize(1);
    }

    @Test
    void initializeReusesExistingData() throws Exception {
        User first = new User("Chape", "test1@game.com", "encoded", "USER");
        first.setProfile(new Profile(first));
        User second = new User("fakeperson", "test2@game.com", "encoded", "USER");
        second.setProfile(new Profile(second));
        User third = new User("fuckleffen", "test3@game.com", "encoded", "ADMIN");
        third.setProfile(new Profile(third));
        when(userRepository.findByEmail("test1@game.com")).thenReturn(Optional.of(first));
        when(userRepository.findByEmail("test2@game.com")).thenReturn(Optional.of(second));
        when(userRepository.findByEmail("test3@game.com")).thenReturn(Optional.of(third));

        Game existingGame = new Game("Super Smash Bros. Melee", "Nintendo GameCube");
        when(gameRepository.findByName("Super Smash Bros. Melee")).thenReturn(Optional.of(existingGame));

        Event existingEvent = new Event();
        when(eventRepository.findByTitleWithGames(any())).thenReturn(Optional.of(existingEvent));

        runner().run();

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
        verify(gameRepository, never()).save(any());
        verify(eventRepository).save(existingEvent);
        assertThat(existingEvent.getGames()).contains(existingGame);
        assertThat(existingEvent.getCreatedBy()).isSameAs(third);
    }
}
