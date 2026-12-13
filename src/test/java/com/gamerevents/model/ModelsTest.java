package com.gamerevents.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ModelsTest {

    @Test
    void eventAccessors() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 30, 9, 0);
        LocalDateTime end = LocalDateTime.of(2027, 1, 31, 18, 0);
        Event event = new Event("Title", "Desc", start, end, "Chile", "Address", "Tournament");
        assertThat(event.getId()).isNull();
        assertThat(event.getTitle()).isEqualTo("Title");
        assertThat(event.getDescription()).isEqualTo("Desc");
        assertThat(event.getStartDate()).isEqualTo(start);
        assertThat(event.getEndDate()).isEqualTo(end);
        assertThat(event.getLocation()).isEqualTo("Chile");
        assertThat(event.getAddress()).isEqualTo("Address");
        assertThat(event.getCategory()).isEqualTo("Tournament");
        assertThat(event.isFeatured()).isFalse();
        assertThat(event.getGames()).isEmpty();

        User creator = new User("Creator", "c@test.com", "pw", "USER");
        Game game = new Game("Melee", "GameCube");
        event.setTitle("New");
        event.setDescription("New desc");
        event.setStartDate(end);
        event.setEndDate(start);
        event.setLocation("Loc");
        event.setAddress("Addr");
        event.setCategory("Cat");
        event.setFeatured(true);
        event.setParkingAvailable(true);
        event.setPublicTransportAvailable(true);
        event.setFoodServiceAvailable(true);
        event.setAccommodationAvailable(true);
        event.setOrganizer("Org");
        event.setMainSpeakers("Speakers");
        event.setCreatedBy(creator);
        event.setGames(Set.of(game));

        assertThat(event.getTitle()).isEqualTo("New");
        assertThat(event.getDescription()).isEqualTo("New desc");
        assertThat(event.getStartDate()).isEqualTo(end);
        assertThat(event.getEndDate()).isEqualTo(start);
        assertThat(event.getLocation()).isEqualTo("Loc");
        assertThat(event.getAddress()).isEqualTo("Addr");
        assertThat(event.getCategory()).isEqualTo("Cat");
        assertThat(event.isFeatured()).isTrue();
        assertThat(event.isParkingAvailable()).isTrue();
        assertThat(event.isPublicTransportAvailable()).isTrue();
        assertThat(event.isFoodServiceAvailable()).isTrue();
        assertThat(event.isAccommodationAvailable()).isTrue();
        assertThat(event.getOrganizer()).isEqualTo("Org");
        assertThat(event.getMainSpeakers()).isEqualTo("Speakers");
        assertThat(event.getCreatedBy()).isSameAs(creator);
        assertThat(event.getGames()).containsExactly(game);

        Event empty = new Event();
        assertThat(empty.getTitle()).isNull();
        assertThat(empty.getGames()).isEmpty();
    }

    @Test
    void userAccessors() {
        User user = new User("Name", "u@test.com", "secret", "ADMIN");
        assertThat(user.getId()).isNull();
        assertThat(user.getName()).isEqualTo("Name");
        assertThat(user.getEmail()).isEqualTo("u@test.com");
        assertThat(user.getPassword()).isEqualTo("secret");
        assertThat(user.getRole()).isEqualTo("ADMIN");
        assertThat(user.getProfile()).isNull();

        Profile profile = new Profile(user);
        user.setName("NewName");
        user.setEmail("new@test.com");
        user.setPassword("new-secret");
        user.setRole("USER");
        user.setProfile(profile);

        assertThat(user.getName()).isEqualTo("NewName");
        assertThat(user.getEmail()).isEqualTo("new@test.com");
        assertThat(user.getPassword()).isEqualTo("new-secret");
        assertThat(user.getRole()).isEqualTo("USER");
        assertThat(user.getProfile()).isSameAs(profile);
        assertThat(new User().getEmail()).isNull();
    }

    @Test
    void profileAccessors() {
        User user = new User("Name", "u@test.com", "pw", "USER");
        Profile profile = new Profile(user);
        assertThat(profile.getId()).isNull();
        assertThat(profile.getUser()).isSameAs(user);
        assertThat(profile.isNotificationsEnabled()).isFalse();

        User other = new User("Other", "o@test.com", "pw", "USER");
        profile.setUsername("player1");
        profile.setAvatarUrl("https://example.com/a.png");
        profile.setFavoriteGames("Melee, SF6");
        profile.setNotificationsEnabled(true);
        profile.setUser(other);

        assertThat(profile.getUsername()).isEqualTo("player1");
        assertThat(profile.getAvatarUrl()).isEqualTo("https://example.com/a.png");
        assertThat(profile.getFavoriteGames()).isEqualTo("Melee, SF6");
        assertThat(profile.isNotificationsEnabled()).isTrue();
        assertThat(profile.getUser()).isSameAs(other);
        assertThat(new Profile().getUser()).isNull();
    }

    @Test
    void gameAccessors() {
        Game game = new Game("Melee", "GameCube");
        assertThat(game.getId()).isNull();
        assertThat(game.getName()).isEqualTo("Melee");
        assertThat(game.getPlatform()).isEqualTo("GameCube");

        game.setName("SF6");
        game.setPlatform("PS5");
        assertThat(game.getName()).isEqualTo("SF6");
        assertThat(game.getPlatform()).isEqualTo("PS5");
        assertThat(new Game().getName()).isNull();
    }
}
