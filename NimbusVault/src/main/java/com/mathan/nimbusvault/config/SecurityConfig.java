
package com.mathan.nimbusvault.config;

import java.util.List;

import com.mathan.nimbusvault.security.JwtAutheFilter;
import com.mathan.nimbusvault.security.CustomAuthenticationEntryPoint;
import com.mathan.nimbusvault.security.CustomAccessDeniedHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAutheFilter jwtAutheFilter;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtAutheFilter jwtAutheFilter,
            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler) {

        this.jwtAutheFilter = jwtAutheFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // Allow React frontend
        configuration.setAllowedOrigins(
                List.of("http://localhost:5173")
        );

        // Allow required HTTP methods
        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        // Allow request headers
        configuration.setAllowedHeaders(
                List.of("*")
        );

        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            // Enable CORS
            .cors(cors ->
                    cors.configurationSource(corsConfigurationSource())
            )

            // Disable CSRF for stateless REST APIs
            .csrf(AbstractHttpConfigurer::disable)

            // Exception handling
            .exceptionHandling(exception -> exception
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
            )

            // Authorization rules
            .authorizeHttpRequests(auth -> auth

                    // Allow CORS preflight requests
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                    // Public endpoints
                    .requestMatchers(
                            "/swagger-ui.html",
                            "/swagger-ui/**",
                            "/v3/api-docs/**",
                            "/v3/api-docs.yaml",
                            "/swagger-resources/**",
                            "/webjars/**",
                            "/google-login.html",
                            "/api/v1/public/shares/**",

                            // Authentication endpoints
                            "/api/v1/auth/register",
                            "/api/v1/auth/login",
                            "/api/v1/auth/refresh-token",
                            "/api/v1/auth/verify-email",

                            // Password recovery endpoints
                            "/api/v1/auth/forgot-password",
                            "/api/v1/auth/forgot-password/**",
                            "/api/v1/auth/verify-password-reset-link",
                            "/api/v1/auth/reset-password",

                            // Mobile and email verification
                            "/api/v1/auth/verify-mobile-otp",
                            "/api/v1/auth/resend-mobile-otp",
                            "/api/v1/auth/resend-email-verification",

                            // Google authentication
                            "/api/v1/auth/google"
                    ).permitAll()

                    // All other endpoints require authentication
                    .anyRequest().authenticated()
            )

            // Stateless session management
            .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // Add JWT filter
            .addFilterBefore(
                    jwtAutheFilter,
                    UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
