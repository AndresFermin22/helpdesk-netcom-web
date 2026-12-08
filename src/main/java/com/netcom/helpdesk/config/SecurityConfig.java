package com.netcom.helpdesk.config;

import com.netcom.helpdesk.security.CustomAuthFailureHandler;
import com.netcom.helpdesk.security.CustomAuthSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomAuthSuccessHandler authSuccessHandler;
    private final CustomAuthFailureHandler authFailureHandler;

    public SecurityConfig(
            CustomAuthSuccessHandler authSuccessHandler,
            CustomAuthFailureHandler authFailureHandler) {
        this.authSuccessHandler = authSuccessHandler;
        this.authFailureHandler = authFailureHandler;
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Cadena 1: API REST Stateless para el Agente Local de Inventario (/api/agente/**).
     * Exige HTTP Basic Auth con rol ADMINISTRADOR_TI o INGENIERO_SOPORTE (401 sin credenciales, 403 si solicitante).
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiAgenteSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/agente/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .anyRequest().hasAnyRole("ADMINISTRADOR_TI", "INGENIERO_SOPORTE")
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    /**
     * Cadena 2: Portal Web Thymeleaf con sesiones HTTP y CSRF activo.
     */
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository) throws Exception {
        http
            .securityContext(sc -> sc
                .securityContextRepository(securityContextRepository)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/login",
                        "/recuperar-acceso",
                        "/restablecer-clave",
                        "/css/**",
                        "/img/**",
                        "/error"
                ).permitAll()
                // RF-07 y RF-10: Ingeniero de Soporte y Administrador de TI aprueban/rechazan recuperaciones
                .requestMatchers("/admin/recuperaciones/**")
                    .hasAnyRole("ADMINISTRADOR_TI", "INGENIERO_SOPORTE")
                // RF-08: Demás módulos administrativos exclusivos de Administrador de TI
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR_TI")
                // RF-08 y RF-54..RF-57: Dashboard gerencial de KPIs exclusivo del Administrador de TI
                .requestMatchers("/ti/dashboard/**").hasRole("ADMINISTRADOR_TI")
                // RF-07, RF-08, RF-52 y RF-53: Bandeja TI, Inventario y Exportación de Reportes
                .requestMatchers("/ti/**").hasAnyRole("ADMINISTRADOR_TI", "INGENIERO_SOPORTE")
                .requestMatchers(
                        "/mis-tickets/**",
                        "/tickets/**",
                        "/notificaciones/**",
                        "/evidencias/**",
                        "/perfil",
                        "/perfil/**",
                        "/cambiar-clave",
                        "/acceso-denegado",
                        "/"
                ).authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(authSuccessHandler)
                .failureHandler(authFailureHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            )
            .sessionManagement(session -> session
                .invalidSessionUrl("/login?expired")
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/acceso-denegado")
            );

        return http.build();
    }
}
