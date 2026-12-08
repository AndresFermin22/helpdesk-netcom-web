package com.netcom.helpdesk.config;

import com.netcom.helpdesk.security.CustomAuthFailureHandler;
import com.netcom.helpdesk.security.CustomAuthSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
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

    @Bean
    public SecurityFilterChain securityFilterChain(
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
