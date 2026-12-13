package com.gamerevents.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ApiExceptionHandlerTest {

    @Test
    void handleValidationReturnsBadRequest() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        var response = handler.handleValidation(mock(MethodArgumentNotValidException.class));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(Map.of("error", "Invalid request data"));
    }
}
