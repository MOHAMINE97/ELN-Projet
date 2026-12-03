package com.eln.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    // =====================================================
    // handleIllegalArgument()
    // =====================================================

    @Test
    void handleIllegalArgument_shouldReturnBadRequest() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Argument invalide");

        ResponseEntity<Map<String, Object>> response =
                handler.handleIllegalArgument(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());

        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().get("status"));
        assertEquals("Bad Request", response.getBody().get("error"));
        assertEquals("Argument invalide", response.getBody().get("message"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    // =====================================================
    // handleGeneric()
    // =====================================================

    @Test
    void handleGeneric_shouldReturnInternalServerError() {

        Exception exception =
                new Exception("Erreur inattendue");

        ResponseEntity<Map<String, Object>> response =
                handler.handleGeneric(exception);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().get("status"));
        assertEquals("Internal Server Error", response.getBody().get("error"));

        assertEquals(
                "Une erreur interne est survenue",
                response.getBody().get("message")
        );

        assertNotNull(response.getBody().get("timestamp"));
    }

    // =====================================================
    // messageFor() via handleExceptionInternal()
    // =====================================================

    private static class TestableGlobalExceptionHandler
            extends GlobalExceptionHandler {

        public ResponseEntity<Object> callHandleExceptionInternal(
                Exception exception,
                HttpStatus status) {

            HttpHeaders headers = new HttpHeaders();

            WebRequest request = new ServletWebRequest(
                    new MockHttpServletRequest()
            );

            return super.handleExceptionInternal(
                    exception,
                    null,
                    headers,
                    status,
                    request
            );
        }
    }

    @Test
    void messageFor_shouldReturnMethodNotAllowedMessage() {

        assertInternalMessage(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Méthode HTTP non autorisée"
        );
    }

    @Test
    void messageFor_shouldReturnUnsupportedMediaTypeMessage() {

        assertInternalMessage(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Type de contenu non supporté"
        );
    }

    @Test
    void messageFor_shouldReturnNotAcceptableMessage() {

        assertInternalMessage(
                HttpStatus.NOT_ACCEPTABLE,
                "Format de réponse non acceptable"
        );
    }

    @Test
    void messageFor_shouldReturnBadRequestMessage() {

        assertInternalMessage(
                HttpStatus.BAD_REQUEST,
                "Requête invalide"
        );
    }

    @Test
    void messageFor_shouldReturnDefaultReasonPhrase() {

        assertInternalMessage(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error"
        );
    }

    // =====================================================
    // Méthode utilitaire
    // =====================================================

    private void assertInternalMessage(
            HttpStatus status,
            String expectedMessage) {

        TestableGlobalExceptionHandler testHandler =
                new TestableGlobalExceptionHandler();

        ResponseEntity<Object> response =
                testHandler.callHandleExceptionInternal(
                        new Exception("Test exception"),
                        status
                );

        assertEquals(status, response.getStatusCode());

        assertNotNull(response.getBody());

        Map<?, ?> body = (Map<?, ?>) response.getBody();

        assertEquals(expectedMessage, body.get("message"));
        assertEquals(status.value(), body.get("status"));
        assertEquals(status.getReasonPhrase(), body.get("error"));
        assertNotNull(body.get("timestamp"));
    }
}
