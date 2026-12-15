package com.tpfinal.iw3.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.tpfinal.iw3.auth.custom.CustomAuthenticationManager;
import com.tpfinal.iw3.auth.filters.JWTAuthorizationFilter;
import com.tpfinal.iw3.auth.model.business.interfaces.IUserBusiness;
import com.tpfinal.iw3.auth.model.persistence.UserRepository;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    // ========================================
    // ENCRIPTACIÓN DE CONTRASEÑAS
    // ========================================

    @Bean
    PasswordEncoder bCryptPasswordEncoder() {

        return new BCryptPasswordEncoder();

    }

    // ========================================
    // AUTENTICACIÓN
    // ========================================

    @Bean
    AuthenticationManager authenticationManager(
            PasswordEncoder encoder,
            IUserBusiness usuarios) {

        return new CustomAuthenticationManager(
                encoder,
                usuarios
        );

    }

    // ========================================
    // CORS
    // ========================================

    @Bean
    WebMvcConfigurer corsConfigurer() {

        return new WebMvcConfigurer() {

            @Override
            public void addCorsMappings(
                    CorsRegistry registry) {

                registry.addMapping("/**")

                        .allowedOrigins(
                            "http://localhost:5174"
                        )

                        .allowedMethods("*")

                        .allowedHeaders("*");

            }

        };

    }

    // ========================================
    // SEGURIDAD DE ENDPOINTS
    // ========================================

    @Bean
    SecurityFilterChain filterChain(

            HttpSecurity http,

            AuthenticationManager manager,

            UserRepository usuarios

    ) throws Exception {

        http.cors(cors -> {});

        http.csrf(
                AbstractHttpConfigurer::disable
        );

        http.sessionManagement(session ->

            session.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
            )

        );

        http.exceptionHandling(error ->

            error.authenticationEntryPoint(
                (req, res, ex) -> res.setStatus(401)
            )

        );

        http.authorizeHttpRequests(auth -> auth

            .dispatcherTypeMatchers(
                jakarta.servlet.DispatcherType.ERROR
            ).permitAll()

            // =================================
            // LOGIN
            // =================================

            .requestMatchers(
                HttpMethod.POST,
                "/api/v1/auth/login"
            ).permitAll()

            // =================================
            // WEBSOCKET
            // =================================

            .requestMatchers(
                HttpMethod.GET,
                "/ws"
            ).permitAll()

            // =================================
            // SWAGGER
            // =================================

            .requestMatchers(

                "/v3/api-docs/**",

                "/swagger-ui.html",

                "/swagger-ui/**",

                "/ui/**",

                "/demo/**"

            ).permitAll()

            // =================================
            // ADMINISTRACIÓN DE USUARIOS
            // =================================

            .requestMatchers(

                "/api/v1/usuarios/**",

                "/api/v1/auth/encode-password"

            ).hasRole("ADMIN")

            // =================================
            // CLI1 - CREACIÓN DE ÓRDENES
            // =================================

            .requestMatchers(

                HttpMethod.POST,

                "/api/v1/integration/cli1/ordenes/externa"

            ).hasAnyRole(

                "ADMIN",

                "OPERADOR",

                "CLI1"

            )

            // =================================
            // CLI2 - SISTEMA DE BALANZA
            // =================================

            .requestMatchers(

                HttpMethod.POST,

                "/api/v1/integration/cli2/ordenes/pesaje-inicial",

                "/api/v1/integration/cli2/ordenes/pesaje-final"

            ).hasAnyRole(

                "ADMIN",

                "CLI2"

            )

            // =================================
            // CLI3 - INSTRUMENTO DE CARGA
            // =================================

            .requestMatchers(

                HttpMethod.POST,

                "/api/v1/integration/cli3/ordenes/validate",

                "/api/v1/integration/cli3/ordenes/detalle",

                "/api/v1/integration/cli3/ordenes/close"

            ).hasAnyRole(

                "ADMIN",

                "CLI3"

            )

            .requestMatchers(
                "/api/v1/integration/**"
            ).denyAll()

            // =================================
            // CONSULTA DE PRODUCTOS
            // =================================

            .requestMatchers(

                HttpMethod.GET,

                "/api/v1/productos/**"

            ).hasAnyRole(

                "ADMIN",

                "OPERADOR"

            )

            // =================================
            // GESTIÓN DE PRODUCTOS Y ALARMAS
            // =================================

            .requestMatchers(

                "/api/v1/productos/**",

                "/api/v1/alarmas/*/aceptacion"

            ).hasRole("ADMIN")

            // =================================
            // RESTO DEL SISTEMA INTERNO
            // =================================

            .anyRequest().hasAnyRole(

                "ADMIN",

                "OPERADOR"

            )

        );

        http.addFilter(

            new JWTAuthorizationFilter(
                manager,
                usuarios
            )

        );

        return http.build();

    }

}