package com.example.employeemanagement.config;

import com.example.employeemanagement.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/employees/export/csv")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers("/solr/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/**")
                        .hasAnyRole("EMPLOYEE", "MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/employees/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/employees/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/employees/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/departments/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/departments/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/departments/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/titles/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/titles/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/addresses/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/addresses/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/addresses/**")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/admin/cache/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/employees/batchupload")
                        .hasAnyRole("MANAGER", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/employees/batchupload/**")
                        .hasAnyRole("EMPLOYEE", "MANAGER", "ADMIN")

                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}