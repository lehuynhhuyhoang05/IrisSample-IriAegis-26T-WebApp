package vn.iriaegis.auth;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import vn.iriaegis.studentportal.StudentAuth;

@Configuration
class SecurityConfig {
    @Bean
    SecretKey jwtKey(@Value("${iriaegis.auth.jwt-key}") String encoded) {
        byte[] key = Base64.getDecoder().decode(encoded);
        if (key.length < 32) throw new IllegalArgumentException("IRIAEGIS_JWT_KEY must encode at least 32 bytes");
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder tokenEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder tokenDecoder(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(Sessions.ISSUER)));
        return decoder;
    }

    @Bean
    @Order(1)
    SecurityFilterChain studentSecurity(HttpSecurity http, StudentAuth studentAuth) {
        var bearer = new DefaultBearerTokenResolver();
        return http.securityMatcher("/api/v1/student/**", "/api/v1/checkin/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/student/auth/login").permitAll()
                        .requestMatchers("/api/v1/checkin/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resource -> resource
                        .bearerTokenResolver(request -> request.getServletPath().startsWith("/api/v1/checkin/")
                                ? null : bearer.resolve(request))
                        .jwt(jwt -> jwt.decoder(studentAuth::decodeAccess))
                        .authenticationEntryPoint((request, response, error) -> unauthorized(response)))
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, error) -> unauthorized(response)))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiSecurity(HttpSecurity http, Sessions sessions) {
        var bearer = new DefaultBearerTokenResolver();
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/api/v1/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password",
                                "/api/v1/liveness/challenge").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resource -> resource
                        .bearerTokenResolver(request -> "/api/v1/auth/refresh".equals(request.getServletPath())
                                || "/api/v1/liveness/challenge".equals(request.getServletPath())
                                ? null : bearer.resolve(request))
                        .jwt(jwt -> jwt.decoder(sessions::decodeAccess))
                        .authenticationEntryPoint((request, response, error) -> unauthorized(response)))
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, error) -> unauthorized(response)))
                .build();
    }

    private void unauthorized(HttpServletResponse response) throws java.io.IOException {
        response.setStatus(401);
        response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"error":{"code":"INVALID_TOKEN","message":"Token is invalid or expired."}}
                """);
    }
}
