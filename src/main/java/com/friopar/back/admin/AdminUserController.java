package com.friopar.back.admin;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/admin-users")
public class AdminUserController {

    private final AdminUserRepository repository;

    public AdminUserController(AdminUserRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AdminUser> list() {
        return repository.findAll();
    }

    @PostMapping
    public List<AdminUser> add(@Valid @RequestBody AddAdminUserRequest request) {
        String email = request.email().toLowerCase();
        if (!repository.existsById(email)) {
            repository.save(new AdminUser(email, request.name()));
        }
        return repository.findAll();
    }

    @DeleteMapping("/{email}")
    public List<AdminUser> remove(@PathVariable String email) {
        if (repository.count() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Não é possível remover o último administrador.");
        }
        repository.deleteById(email.toLowerCase());
        return repository.findAll();
    }
}
