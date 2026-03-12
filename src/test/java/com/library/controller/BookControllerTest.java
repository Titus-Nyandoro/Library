package com.library.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.model.dto.request.CreateBookRequest;
import com.library.model.dto.response.BookResponse;
import com.library.model.enums.BookStatus;
import com.library.service.BookService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * WHY @SpringBootTest instead of @WebMvcTest:
 *
 * @WebMvcTest only loads the web layer but our SecurityConfig creates an
 * AuthenticationManager that requires AuthenticationConfiguration — a full
 * Spring context bean not available in the slice. Every workaround
 * (@Import, @MockBean on the filter) just shifts the missing dependency.
 *
 * @SpringBootTest + @AutoConfigureMockMvc loads the full context but lets
 * us mock the service layer. This is the correct approach when security
 * config has dependencies that don't fit in a web slice.
 *
 * The trade-off: slightly slower startup. The benefit: it actually works,
 * and tests run against the REAL security filter chain — which means
 * our 401/403 assertions are testing real behavior, not mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("BookController")
class BookControllerTest {

    @Autowired MockMvc        mockMvc;
    @Autowired ObjectMapper   objectMapper;

    // Mock only the service — everything else is real
    @MockBean BookService bookService;

    private final BookResponse sampleBook = new BookResponse(
            1L, "Clean Code", "R. Martin", "978-0132350884",
            "A handbook.", "Software Engineering", 2008,
            BookStatus.AVAILABLE, 3, 3, "admin@library.com", null, null);

    private final CreateBookRequest validRequest = new CreateBookRequest(
            "Clean Code", "R. Martin", "978-0132350884",
            "A handbook.", "Software Engineering", 2008, 3);

    // ── POST /api/v1/books ─────────────────────────────────────────────────

    @Nested @DisplayName("POST /api/v1/books")
    class CreateBook {

        @Test @DisplayName("201 — ADMIN can create books")
        @WithMockUser(roles = "ADMIN")
        void returns201_forAdmin() throws Exception {
            given(bookService.createBook(any())).willReturn(sampleBook);

            mockMvc.perform(post("/api/v1/books").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.title").value("Clean Code"))
                    .andExpect(jsonPath("$.status").value("AVAILABLE"));
        }

        @Test @DisplayName("201 — COLLABORATOR can create books")
        @WithMockUser(roles = "COLLABORATOR")
        void returns201_forCollaborator() throws Exception {
            given(bookService.createBook(any())).willReturn(sampleBook);

            mockMvc.perform(post("/api/v1/books").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isCreated());
        }

        @Test @DisplayName("403 — STUDENT cannot create books")
        @WithMockUser(roles = "STUDENT")
        void returns403_forStudent() throws Exception {
            mockMvc.perform(post("/api/v1/books").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test @DisplayName("403 — TEACHER cannot create books")
        @WithMockUser(roles = "TEACHER")
        void returns403_forTeacher() throws Exception {
            mockMvc.perform(post("/api/v1/books").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test @DisplayName("400 — blank title and negative copies fails validation")
        @WithMockUser(roles = "ADMIN")
        void returns400_whenValidationFails() throws Exception {
            String invalid = """
                {"title":"","author":"X","isbn":"978-0132350884",
                 "genre":"SE","publishYear":2008,"totalCopies":-1}
                """;

            mockMvc.perform(post("/api/v1/books").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors.title").exists())
                    .andExpect(jsonPath("$.fieldErrors.totalCopies").exists());
        }

        @Test @DisplayName("401 — unauthenticated request rejected")
        void returns401_whenNotAuthenticated() throws Exception {
            mockMvc.perform(post("/api/v1/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ── GET /api/v1/books/{id} ─────────────────────────────────────────────

    @Nested @DisplayName("GET /api/v1/books/{id}")
    class GetBook {

        @Test @DisplayName("200 — any authenticated user can read")
        @WithMockUser(roles = "STUDENT")
        void returns200_forStudent() throws Exception {
            given(bookService.getBookById(1L)).willReturn(sampleBook);

            mockMvc.perform(get("/api/v1/books/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.title").value("Clean Code"));
        }

        @Test @DisplayName("401 — unauthenticated cannot read")
        void returns401_whenNotAuthenticated() throws Exception {
            mockMvc.perform(get("/api/v1/books/1"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ── DELETE /api/v1/books/{id} ──────────────────────────────────────────

    @Nested @DisplayName("DELETE /api/v1/books/{id}")
    class DeleteBook {

        @Test @DisplayName("204 — ADMIN can retire books")
        @WithMockUser(roles = "ADMIN")
        void returns204_forAdmin() throws Exception {
            mockMvc.perform(delete("/api/v1/books/1").with(csrf()))
                    .andExpect(status().isNoContent());
        }

        @Test @DisplayName("403 — COLLABORATOR can write but cannot delete")
        @WithMockUser(roles = "COLLABORATOR")
        void returns403_forCollaborator() throws Exception {
            mockMvc.perform(delete("/api/v1/books/1").with(csrf()))
                    .andExpect(status().isForbidden());
        }

        @Test @DisplayName("403 — TEACHER cannot delete books")
        @WithMockUser(roles = "TEACHER")
        void returns403_forTeacher() throws Exception {
            mockMvc.perform(delete("/api/v1/books/1").with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    // ── PUT /api/v1/books/{id} ─────────────────────────────────────────────

    @Nested @DisplayName("PUT /api/v1/books/{id}")
    class UpdateBook {

        @Test @DisplayName("200 — COLLABORATOR can update books")
        @WithMockUser(roles = "COLLABORATOR")
        void returns200_forCollaborator() throws Exception {
            given(bookService.updateBook(any(), any())).willReturn(sampleBook);

            mockMvc.perform(put("/api/v1/books/1").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Updated Title"}"""))
                    .andExpect(status().isOk());
        }

        @Test @DisplayName("403 — STUDENT cannot update books")
        @WithMockUser(roles = "STUDENT")
        void returns403_forStudent() throws Exception {
            mockMvc.perform(put("/api/v1/books/1").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Hacked"}"""))
                    .andExpect(status().isForbidden());
        }
    }
}
