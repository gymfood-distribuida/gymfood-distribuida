package com.gymfood.auth.domain.port.in;

public record LoginCommand(String email, String password) {}
