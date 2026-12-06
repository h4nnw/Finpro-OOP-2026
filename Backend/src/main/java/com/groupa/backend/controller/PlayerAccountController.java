package com.groupa.backend.controller;

import com.groupa.backend.dto.AccountRequest;
import com.groupa.backend.dto.AccountResponse;
import com.groupa.backend.service.PlayerAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "*")
public class PlayerAccountController {

    private final PlayerAccountService playerAccountService;

    public PlayerAccountController(PlayerAccountService playerAccountService) {
        this.playerAccountService = playerAccountService;
    }

    @PostMapping("/register")
    public ResponseEntity<AccountResponse> register(@RequestBody(required = false) AccountRequest request) {
        String username = (request != null) ? request.getUsername() : null;
        AccountResponse created = playerAccountService.register(username);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    public ResponseEntity<AccountResponse> login(@RequestBody(required = false) AccountRequest request) {
        String username = (request != null) ? request.getUsername() : null;
        return ResponseEntity.ok(playerAccountService.login(username));
    }

    @GetMapping("/{username}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable String username) {
        return ResponseEntity.ok(playerAccountService.getAccountByUsername(username));
    }
}
