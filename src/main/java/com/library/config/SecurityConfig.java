package com.library.config;

import com.library.security.filter.JwtAuthFilter;
import com.library.security.handler.Http401EntryPoint;
import com.library.security.handler.Http403AccessDeniedHandler;
import com.library.security.service.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * ═══════════════════════════════════════════════════════════════
 *  SECURITY CONFIGURATION
 * ═══════════════════════════════════════════════════════════════
 *
 *  @EnableMethodSecurity lives HERE — on a @Configuration class.
 *  NOT on a controller. Not on the service. Here.
 *
 *  Default posture: DENY ALL.
 *  Explicitly permit only what should be public.
 *  Everything else requires authentication.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)   // ← Correct placement
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsServiceImpl userDetailsService;
    private final Http401EntryPoint http401EntryPoint;
    private final Http403AccessDeniedHandler http403AccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)         // Stateless JWT — CSRF not needed
            .sessionManagement(s -> s
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth
                // Public endpoints — no token required
                .requestMatchers("/api/v1/auth/register",
                                 "/api/v1/auth/login").permitAll()

                // Dev tools — lock these down in production
                .requestMatchers("/h2-console/**",
                                 "/swagger-ui/**",
                                 "/swagger-ui.html",
                                 "/v3/api-docs/**").permitAll()

                // Actuator health — public; metrics require auth
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")

                // Everything else: authenticated
                // Fine-grained role checks are on each controller via @PreAuthorize
                .anyRequest().authenticated()
            )

            // Custom 401/403 responses — consistent JSON shape
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(http401EntryPoint)
                .accessDeniedHandler(http403AccessDeniedHandler))

            // JWT filter runs before Spring's username/password filter
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)

            .build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt with cost factor 12 — strong enough for production
        return new BCryptPasswordEncoder(12);
    }
}
