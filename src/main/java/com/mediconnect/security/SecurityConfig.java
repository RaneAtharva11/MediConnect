package com.mediconnect.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http, CustomUserDetailsService accounts,
                            CorsConfigurationSource corsConfigurationSource) throws Exception {
        return http
                .cors(c -> c.configurationSource(corsConfigurationSource))
                // Bearer headers only. No session cookies or browser-managed login.
                .csrf(c -> c.disable())
                .logout(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        // Browsers cannot add an Authorization header to the upgrade.
                        // The socket accepts only the two-token JOIN frame until authorized.
                        .requestMatchers(HttpMethod.GET, "/ws/signaling").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/auth/register/patient", "/api/v1/auth/register/doctor").permitAll()
                        .requestMatchers("/api/v1/patients/me/**").hasRole("PATIENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/patients/*/documents").hasRole("DOCTOR")
                        .requestMatchers("/api/v1/doctors/me/**").hasRole("DOCTOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/appointments", "/api/v1/appointments/*/cancel").hasRole("PATIENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/appointments/*/complete", "/api/v1/appointments/*/no-show").hasRole("DOCTOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(accounts::authenticate)))
                .build();
    }
}
