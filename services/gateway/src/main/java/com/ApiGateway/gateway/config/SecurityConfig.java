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
                // 1. CÁC ĐƯỜNG DẪN MỞ HOÀN TOÀN (PUBLIC)
                .pathMatchers("/auth/**").permitAll()
                .pathMatchers("/api/notifications/ws/**").permitAll()
                // Cho phép GET (xem) danh sách salon và chi tiết salon mà không cần đăng nhập
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/salons/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/categories/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/service-offering/**").permitAll()
                .pathMatchers(org.springframework.http.HttpMethod.GET, "/api/reviews/**").permitAll()

                // 2. CÁC ĐƯỜNG DẪN DÀNH RIÊNG CHO CHỦ SALON (SALON_OWNER)
                .pathMatchers(
                    "/api/categories/salon-owner/**",
                    "/api/notifications/salon-owner/**",
                    "/api/service-offering/salon-owner/**",
                    "/api/salons/owner/**" // Thêm đường dẫn lấy salon của chủ
                ).hasRole("SALON_OWNER")

                // 3. CÁC ĐƯỜNG DẪN CẦN ĐĂNG NHẬP MỚI ĐƯỢC LÀM (POST, PUT, DELETE hoặc Booking)
                .pathMatchers("/api/bookings/**").hasAnyRole("CUSTOMER", "SALON_OWNER", "ADMIN")
                .pathMatchers("/api/payments/**").hasAnyRole("CUSTOMER", "SALON_OWNER", "ADMIN")

                // Tất cả các request còn lại (ví dụ POST/PUT vào /api/salons) phải có quyền Admin hoặc Owner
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
        configuration.setAllowedOrigins(Arrays.asList(
                        "http://localhost:3000/",
                        "http://localhost:5170"
                )
        );
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS","PATCH"));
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
