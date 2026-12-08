package com.netcom.helpdesk.config;

import com.netcom.helpdesk.security.CambioClaveObligatorioInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CambioClaveObligatorioInterceptor cambioClaveObligatorioInterceptor;

    public WebMvcConfig(CambioClaveObligatorioInterceptor cambioClaveObligatorioInterceptor) {
        this.cambioClaveObligatorioInterceptor = cambioClaveObligatorioInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(cambioClaveObligatorioInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/api/agente/**",
                        "/login",
                        "/cambiar-clave",
                        "/logout",
                        "/recuperar-acceso",
                        "/restablecer-clave",
                        "/css/**",
                        "/img/**",
                        "/error"
                );
    }
}
