package com.studentos.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationRateLimitFilter authenticationRateLimitFilter;
    private final SecurityExceptionHandler securityExceptionHandler;
    private final boolean hstsEnabled;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          AuthenticationRateLimitFilter authenticationRateLimitFilter,
                          SecurityExceptionHandler securityExceptionHandler,
                          @Value("${app.security.hsts-enabled:false}") boolean hstsEnabled) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationRateLimitFilter = authenticationRateLimitFilter;
        this.securityExceptionHandler = securityExceptionHandler;
        this.hstsEnabled = hstsEnabled;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(
                                org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
                                        + "img-src 'self' data: https:; font-src 'self' data:; connect-src 'self' https:; "
                                        + "object-src 'none'; base-uri 'self'; frame-ancestors 'none'"))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(hstsEnabled ? 31536000 : 0)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(securityExceptionHandler)
                        .accessDeniedHandler(securityExceptionHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password",
                                "/api/auth/email/send-otp",
                                "/api/auth/email/verify-otp",
                                "/api/auth/phone/send-otp",
                                "/api/auth/phone/verify-otp",
                                "/api/auth/phone/send-login-otp",
                                "/api/auth/phone/verify-login-otp",
                                "/api/auth/email/send-login-otp",
                                "/api/auth/email/verify-login-otp",
                                "/api/auth/refresh"
                        ).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/auth/me", "/api/auth/logout", "/api/auth/change-password", "/api/auth/sessions", "/api/auth/sessions/**", "/api/auth/deactivate", "/api/account/deactivate").authenticated()
                        .requestMatchers("/api/placement/admin/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "PLACEMENT_ADMIN")
                        .requestMatchers("/api/admin/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "MODERATOR", "PLACEMENT_ADMIN", "CONTENT_MODERATOR")
                        .requestMatchers(
                                "/api/competitions/**",
                                "/api/interview-command-center/**",
                                "/api/student/**",
                                "/api/profile/**",
                                "/api/dashboard/**",
                                "/api/classroom/**",
                                "/api/roadmap/**",
                                "/api/coding/**",
                                "/api/resume/**",
                                "/api/ai/**",
                                "/api/interviews/**",
                                "/api/placement/**",
                                "/api/opportunities/**",
                                "/api/community/**",
                                "/api/communities/**",
                                "/api/posts/**",
                                "/api/questions/**",
                                "/api/answers/**",
                                "/api/reports/**",
                                "/api/applications/**",
                                "/api/news/**",
                                "/api/ai-assistant/**",
                                "/api/recommendations/**",
                                "/api/personalization/**",
                                "/api/activity/**",
                                "/api/notifications/**",
                                "/api/study-plan/**",
                                "/api/academic/**",
                                "/api/career/**",
                                "/api/projects/**"
                        ).authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(authenticationRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(value -> !value.isBlank()).toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Request-ID"));
        configuration.setExposedHeaders(List.of("X-Request-ID", "Retry-After"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
