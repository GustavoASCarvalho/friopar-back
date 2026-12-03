package com.friopar.back.googleauth;

public record GoogleAuthResponse(String token, String name, String email, String picture, boolean admin) {}
