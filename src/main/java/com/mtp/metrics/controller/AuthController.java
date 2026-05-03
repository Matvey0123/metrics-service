package com.mtp.metrics.controller;

import com.mtp.metrics.api.AuthApi;
import com.mtp.metrics.api.model.AuthRequest;
import com.mtp.metrics.api.model.AuthResponse;
import com.mtp.metrics.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController implements AuthApi {

    private final JwtService jwtService;

    @Override
    public ResponseEntity<AuthResponse> createToken(AuthRequest authRequest) {
        var clientId = authRequest.getClientID();
        var token = jwtService.buildToken(clientId);
        var response = new AuthResponse();
        response.setJwt(token);
        return ResponseEntity.ok(response);
    }
}
