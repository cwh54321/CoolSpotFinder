package com.coolspot.coolspot_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
public class Admin {
    @Id
    private String adminId;
    private String email;
    private String passwordHash;
    private LocalDateTime createdAt;
}