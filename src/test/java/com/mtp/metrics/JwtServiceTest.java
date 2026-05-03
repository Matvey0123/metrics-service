package com.mtp.metrics;

import com.mtp.metrics.security.JwtProperties;
import com.mtp.metrics.security.JwtService;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void shouldBuildTokenAndExtractClientId() {
        //given
        var properties = new JwtProperties();
        properties.setIssuer("metrics-service");
        properties.setSecret("test-secret-key-for-jwt-test-secret-key-for-jwt");
        properties.setTtlSeconds(300);
        var secretKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
        var jwtService = new JwtService(properties, secretKey);
        //when
        var token = jwtService.buildToken("client-1");
        //then
        assertThat(token).isNotBlank();
        assertThat(jwtService.extractClientId(token)).isEqualTo("client-1");
    }
}
