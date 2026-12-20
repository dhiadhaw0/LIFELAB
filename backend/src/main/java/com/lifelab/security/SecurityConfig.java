package com.lifelab.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.config.AppProperties;
import com.lifelab.config.AuthProperties;
import com.lifelab.config.RateLimitProperties;
import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless, deny-by-default. Authentication = HttpOnly JWT cookie; CSRF = double-submit cookie.
 * See docs/auth.md for the full strategy.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            AuthProperties authProps,
            RateLimitProperties rateLimitProps,
            ObjectMapper objectMapper,
            Clock clock,
            ProblemAuthenticationEntryPoint entryPoint,
            ProblemAccessDeniedHandler deniedHandler) throws Exception {

        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookieCustomizer(c -> c.sameSite("Lax").secure(authProps.cookieSecure()).path("/"));

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepo)
                        // Plain (non-XOR) handler: the SPA copies the cookie value into X-XSRF-TOKEN.
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler))
                .addFilterBefore(
                        new RateLimitFilter(rateLimitProps, new RateLimiter(clock), objectMapper),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/v1/auth/change-password").authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        // Visibility (public vs private) is enforced per file in FileService; private files 404.
                        .requestMatchers(HttpMethod.GET, "/api/v1/files/*").permitAll()
                        // Published articles are public; the service answers 404 for everything else.
                        // The id pattern keeps /posts/stats, /posts/tags etc. behind authentication.
                        .requestMatchers(HttpMethod.GET, "/api/v1/posts/{id:[0-9a-fA-F\\-]{36}}").permitAll()
                        // Likewise for public experiences (Explore); the service answers 404 unless it is public or yours.
                        .requestMatchers(HttpMethod.GET, "/api/v1/experiences/{id:[0-9a-fA-F\\-]{36}}").permitAll()
                        // Public profiles and what their owners made public, and the comments on public content. The
                        // services answer 404 for anything that is not public; the viewer is optional.
                        .requestMatchers(HttpMethod.GET, "/api/v1/profiles/{id:[0-9a-fA-F\\-]{36}}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/profiles/{id:[0-9a-fA-F\\-]{36}}/content").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/comments", "/api/v1/likes").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    /** Cost 12 (~250 ms): a deliberate brake on offline guessing. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(props.cors().allowedOrigins());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Content-Type", "Accept", "X-XSRF-TOKEN"));
        cfg.setAllowCredentials(true);
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cfg);
        return source;
    }
}
