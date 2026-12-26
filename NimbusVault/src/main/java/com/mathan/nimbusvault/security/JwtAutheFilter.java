
package com.mathan.nimbusvault.security;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.service.CustomUserDetailsService;
import com.mathan.nimbusvault.service.JwtService;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAutheFilter extends OncePerRequestFilter {

    private static final Logger log =
            LoggerFactory.getLogger(JwtAutheFilter.class);

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String requestId = UUID.randomUUID().toString();

        MDC.put("requestId", requestId);
        response.setHeader("X-Request-ID", requestId);

        try {

            String authHeader = request.getHeader("Authorization");

            if (authHeader != null && authHeader.startsWith("Bearer ")) {

                String token = authHeader.substring(7);

                try {

                    String email = jwtService.extractEmail(token);

                    if (email != null &&
                            SecurityContextHolder.getContext()
                                    .getAuthentication() == null) {

                        UserDetails userDetails =
                                userDetailsService.loadUserByUsername(email);

                        if (jwtService.isTokenValid(
                                token, userDetails.getUsername())
                                && userDetails.isEnabled()) {

                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            userDetails,
                                            null,
                                            userDetails.getAuthorities());

                            authentication.setDetails(
                                    new WebAuthenticationDetailsSource()
                                            .buildDetails(request));

                            SecurityContextHolder.getContext()
                                    .setAuthentication(authentication);
                        }
                    }

                } catch (JwtException |
                         IllegalArgumentException |
                         UsernameNotFoundException e) {

                    SecurityContextHolder.clearContext();
                }
            }

            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            String userId = "ANONYMOUS";

            if (authentication != null && authentication.isAuthenticated()) {

                try {

                    userId = userRepository
                            .findByEmail(authentication.getName())
                            .map(user -> user.getId().toString())
                            .orElse("UNKNOWN");

                } catch (RuntimeException e) {

                    log.warn(
                            "Unable to retrieve user ID for request {}",
                            requestId);

                    userId = "UNKNOWN";
                }
            }

            MDC.put("userId", userId);

            filterChain.doFilter(request, response);

        } finally {

            log.info(
                    "Request completed | requestId={} | userId={} | method={} | uri={} | status={}",
                    MDC.get("requestId"),
                    MDC.get("userId"),
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus());

            MDC.clear();
        }
    }
}
