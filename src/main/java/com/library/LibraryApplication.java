package com.library;

import com.library.model.entity.Book;
import com.library.model.entity.User;
import com.library.model.enums.BookStatus;
import com.library.model.enums.Role;
import com.library.repository.BookRepository;
import com.library.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@SpringBootApplication
@Slf4j
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }

    /**
     * Seeds demo data so you can test the API immediately.
     * All 4 roles are represented with known credentials.
     */
    @Bean
    CommandLineRunner seedData(UserRepository userRepo,
                               BookRepository bookRepo,
                               PasswordEncoder encoder) {
        return args -> {
            // ── Users — one per role ──────────────────────────────────────

            User admin = userRepo.save(User.builder()
                .fullName("Admin User")
                .email("admin@library.com")
                .passwordHash(encoder.encode("admin123!"))
                .roles(Set.of(Role.ROLE_ADMIN))
                .enabled(true).build());

            User teacher = userRepo.save(User.builder()
                .fullName("Prof. Amina Osei")
                .email("teacher@library.com")
                .passwordHash(encoder.encode("teacher123!"))
                .roles(Set.of(Role.ROLE_TEACHER))
                .enabled(true).build());

            User student = userRepo.save(User.builder()
                .fullName("Brian Kamau")
                .email("student@library.com")
                .passwordHash(encoder.encode("student123!"))
                .roles(Set.of(Role.ROLE_STUDENT))
                .enabled(true).build());

            userRepo.save(User.builder()
                .fullName("External Contributor")
                .email("collab@library.com")
                .passwordHash(encoder.encode("collab123!"))
                .roles(Set.of(Role.ROLE_COLLABORATOR))
                .enabled(true).build());

            // ── Books ─────────────────────────────────────────────────────

            bookRepo.save(Book.builder()
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("978-0132350884")
                .description("A handbook of agile software craftsmanship.")
                .genre("Software Engineering")
                .publishYear(2008)
                .totalCopies(3)
                .availableCopies(3)
                .status(BookStatus.AVAILABLE).build());

            bookRepo.save(Book.builder()
                .title("Designing Data-Intensive Applications")
                .author("Martin Kleppmann")
                .isbn("978-1449373320")
                .description("The big ideas behind reliable, scalable, and maintainable systems.")
                .genre("Software Engineering")
                .publishYear(2017)
                .totalCopies(2)
                .availableCopies(2)
                .status(BookStatus.AVAILABLE).build());

            bookRepo.save(Book.builder()
                .title("The Pragmatic Programmer")
                .author("Andrew Hunt")
                .isbn("978-0135957059")
                .description("Your journey to mastery.")
                .genre("Software Engineering")
                .publishYear(2019)
                .totalCopies(1)
                .availableCopies(1)
                .status(BookStatus.AVAILABLE).build());

            bookRepo.save(Book.builder()
                .title("Spring in Action")
                .author("Craig Walls")
                .isbn("978-1617294945")
                .description("Covers Spring Boot, Spring MVC, Spring Security.")
                .genre("Java / Spring")
                .publishYear(2022)
                .totalCopies(4)
                .availableCopies(4)
                .status(BookStatus.AVAILABLE).build());

            log.info("""

            ╔══════════════════════════════════════════════════════════╗
            ║           LIBRARY API READY — DEMO CREDENTIALS           ║
            ╠══════════════════════════════════════════════════════════╣
            ║  Role         Email                   Password           ║
            ║  ADMIN        admin@library.com        admin123!          ║
            ║  TEACHER      teacher@library.com      teacher123!        ║
            ║  STUDENT      student@library.com      student123!        ║
            ║  COLLABORATOR collab@library.com       collab123!         ║
            ╠══════════════════════════════════════════════════════════╣
            ║  Swagger UI:  http://localhost:8080/swagger-ui.html       ║
            ║  H2 Console:  http://localhost:8080/h2-console            ║
            ║  Health:      http://localhost:8080/actuator/health       ║
            ╚══════════════════════════════════════════════════════════╝
            """);
        };
    }
}
