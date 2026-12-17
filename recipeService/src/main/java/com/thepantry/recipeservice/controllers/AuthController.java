package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.application.users.AuthDto;
import com.thepantry.recipeservice.application.users.CredentialsRequest;
import com.thepantry.recipeservice.application.users.login.LoginHandler;
import com.thepantry.recipeservice.application.users.registerUser.RegisterUserHandler;
import com.thepantry.recipeservice.controllers.dtos.responses.SuccessResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final RegisterUserHandler registerUserHandler;
    private final LoginHandler loginHandler;

    public AuthController(RegisterUserHandler registerUserHandler, LoginHandler loginHandler) {
        this.registerUserHandler = registerUserHandler;
        this.loginHandler = loginHandler;
    }

    @PostMapping("/register")
    public ResponseEntity<SuccessResponse<AuthDto>> register(@RequestBody CredentialsRequest request) {
        AuthDto result = registerUserHandler.handle(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new SuccessResponse<>(result));
    }

    @PostMapping("/login")
    public ResponseEntity<SuccessResponse<AuthDto>> login(@RequestBody CredentialsRequest request) {
        return ResponseEntity.ok(new SuccessResponse<>(loginHandler.handle(request)));
    }
}
