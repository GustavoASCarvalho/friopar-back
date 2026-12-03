package com.friopar.back.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AddAdminUserRequest(@NotBlank @Email String email, String name) {}
