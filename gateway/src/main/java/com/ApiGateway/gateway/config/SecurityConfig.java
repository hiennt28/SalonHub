package com.ApiGateway.gateway.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.util.*;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity serverHttpSecurity) {
        serverHttpSecurity
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers("/auth/**").permitAll()
                // QUAN TRỌNG: Sửa đường dẫn này để khớp với thực tế gọi từ Frontend
                .pathMatchers("/ws/**").permitAll() 
                
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/salons/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/categories/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/service-offering/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/reviews/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.POST, "/api/reviews/**").hasRole("CUSTOMER")
                .pathMatchers(org.springframework.http.HttpMethod.PUT, "/api/reviews/**").hasRole("CUSTOMER")
                .pathMatchers(org.springframework.http.HttpMethod.DELETE, "/api/reviews/**").hasRole("CUSTOMER")
                .pathMatchers(org.springframework.http.HttpMethod.POST, "/api/salons/**").hasRole("SALON_OWNER")
                .pathMatchers(org.springframework.http.HttpMethod.PATCH, "/api/salons/**").hasRole("SALON_OWNER")

                .pathMatchers("/api/categories/salon-owner/**", "/api/notifications/salon-owner/**", 
                              "/api/service-offering/salon-owner/**", "/api/salons/owner/**").hasRole("SALON_OWNER")
                
                .pathMatchers("/api/bookings/**", "/api/payments/**").hasAnyRole("CUSTOMER", "SALON_OWNER", "ADMIN")
                .anyExchange().authenticated()
            )
            .oauth2ResourceServer(oAuth2ResourceServerSpec -> oAuth2ResourceServerSpec
                .jwt(jwtSpec -> jwtSpec.jwtAuthenticationConverter(grantedAuthoritiesExtractor())));

        serverHttpSecurity.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()));

        return serverHttpSecurity.build();
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Xóa dấu gạch chéo cuối cùng ở URL để tránh lỗi CORS strict
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:3000", "http://localhost:5170"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Collections.singletonList("*"));
        configuration.setExposedHeaders(Collections.singletonList("Authorization"));
        configuration.setAllowCredentials(true); 
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> grantedAuthoritiesExtractor() {
        JwtAuthenticationConverter jwtAuthenticationConverter =
                new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter
                (new PrefixGrantedAuthoritiesConverter());
        return new ReactiveJwtAuthenticationConverterAdapter(jwtAuthenticationConverter);
    }

}

