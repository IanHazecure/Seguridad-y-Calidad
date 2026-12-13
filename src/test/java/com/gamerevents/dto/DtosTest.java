package com.gamerevents.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DtosTest {

    @Test
    void authAndRegisterAccessors() {
        AuthRequest auth = new AuthRequest("u@test.com", "secret");
        assertThat(auth.email()).isEqualTo("u@test.com");
        assertThat(auth.password()).isEqualTo("secret");

        AuthResponse response = new AuthResponse("token123", "Bearer");
        assertThat(response.token()).isEqualTo("token123");
        assertThat(response.tokenType()).isEqualTo("Bearer");

        RegisterRequest register = new RegisterRequest("Name", "u@test.com", "secret");
        assertThat(register.name()).isEqualTo("Name");
        assertThat(register.email()).isEqualTo("u@test.com");
        assertThat(register.password()).isEqualTo("secret");
    }

    @Test
    void eventRequestAccessors() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 30, 9, 0);
        LocalDateTime end = LocalDateTime.of(2027, 1, 31, 18, 0);
        EventRequest request = new EventRequest("T", "D", start, end, "Loc", "Addr", "Cat", "Game", "Plat", "Org");
        assertThat(request.title()).isEqualTo("T");
        assertThat(request.description()).isEqualTo("D");
        assertThat(request.startDate()).isEqualTo(start);
        assertThat(request.endDate()).isEqualTo(end);
        assertThat(request.location()).isEqualTo("Loc");
        assertThat(request.address()).isEqualTo("Addr");
        assertThat(request.category()).isEqualTo("Cat");
        assertThat(request.gameName()).isEqualTo("Game");
        assertThat(request.platform()).isEqualTo("Plat");
        assertThat(request.organizer()).isEqualTo("Org");
    }

    @Test
    void eventResponseAccessors() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 30, 9, 0);
        EventResponse response = new EventResponse(7L, "T", "D", start, start.plusDays(1), "Loc", "Addr", "Cat",
                true, true, false, false, true, "Org", "Speakers", List.of("Melee"));
        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.title()).isEqualTo("T");
        assertThat(response.description()).isEqualTo("D");
        assertThat(response.startDate()).isEqualTo(start);
        assertThat(response.featured()).isTrue();
        assertThat(response.parkingAvailable()).isTrue();
        assertThat(response.publicTransportAvailable()).isFalse();
        assertThat(response.foodServiceAvailable()).isFalse();
        assertThat(response.accommodationAvailable()).isTrue();
        assertThat(response.organizer()).isEqualTo("Org");
        assertThat(response.mainSpeakers()).isEqualTo("Speakers");
        assertThat(response.games()).containsExactly("Melee");
    }
}
