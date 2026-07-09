package com.coolspot.coolspot_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
public class Shelter {
    @Id
    private String shelterId;
    private String shelterName;
    private String category;
    private String address;
    private Float latitude;
    private Float longitude;
    private String phone;
    private String openHours;
    private Integer capacity;
    private LocalDateTime updatedAt;
}