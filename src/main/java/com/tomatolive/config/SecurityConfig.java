package com.tomatolive.config;

import com.tomatolive.auth.security.JwtAuthenticationFilter;
import com.tomatolive.auth.service.JwtTokenService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AppProperties appProperties,
            JwtTokenService jwtTokenService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver
    ) throws Exception {
        AuthenticationEntryPoint entryPoint = (req, res, authEx) ->
                exceptionResolver.resolveException(req, res, null, authEx);

        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtTokenService, entryPoint);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                            "/docs",
                            "/docs/**",
                            "/swagger-ui/**",
                            "/v3/api-docs/**",
                            "/api/auth/register",
                            "/api/auth/login",
                            "/api/payments/webhook",
                            "/actuator/health"
                    ).permitAll();

                    if (appProperties.eval() != null && appProperties.eval().hooksEnabled()) {
                        auth.requestMatchers("/api/eval/actors").permitAll();
                    }

                    auth.requestMatchers(HttpMethod.POST, "/api/orders").hasAnyRole("CUSTOMER", "ADMIN")
                            .requestMatchers(HttpMethod.POST, "/api/orders/*/status")
                            .hasAnyRole("CUSTOMER", "RESTAURANT", "RIDER", "ADMIN")
                            .requestMatchers(HttpMethod.GET, "/api/orders/*").authenticated()
                            .requestMatchers(HttpMethod.GET, "/api/orders/*/track").authenticated()
                            .requestMatchers(HttpMethod.POST, "/api/riders/*/location").hasAnyRole("RIDER", "ADMIN")
                            .requestMatchers(HttpMethod.GET, "/api/riders/*/offers").hasAnyRole("RIDER", "ADMIN")
                            .requestMatchers(HttpMethod.POST, "/api/riders/*/offers/*/accept")
                            .hasAnyRole("RIDER", "ADMIN")
                            .requestMatchers(HttpMethod.POST, "/api/support/ask").authenticated()
                            .requestMatchers("/api/**").authenticated()
                            .anyRequest().authenticated();
                })
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler((req, res, accessEx) ->
                                exceptionResolver.resolveException(req, res, null, accessEx))
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
