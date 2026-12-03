package com.friopar.back.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.envers.Audited;

@Entity
@Audited
@Table(name = "admin_users")
public class AdminUser {

    @Id
    private String email;

    private String name;

    @Column(name = "added_at")
    private Instant addedAt;

    protected AdminUser() {}

    public AdminUser(String email, String name) {
        this.email = email.toLowerCase();
        this.name = name;
        this.addedAt = Instant.now();
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public Instant getAddedAt() {
        return addedAt;
    }
}
