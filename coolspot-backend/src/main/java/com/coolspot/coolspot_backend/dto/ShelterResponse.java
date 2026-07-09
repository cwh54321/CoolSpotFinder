package com.coolspot.coolspot_backend.dto;

import com.coolspot.coolspot_backend.entity.Shelter;
import lombok.Getter;

@Getter
public class ShelterResponse {
    private String id;
    private String name;
    private String category;
    private String address;
    private Float lat;
    private Float lng;
    private String phone;
    private String hours;
    private String capacity;
    private Double dist;

    public ShelterResponse(Shelter s, Double dist) {
        this.id = s.getShelterId();
        this.name = s.getShelterName();
        this.category = s.getCategory();
        this.address = s.getAddress();
        this.lat = s.getLatitude();
        this.lng = s.getLongitude();
        this.phone = s.getPhone();
        this.hours = s.getOpenHours();
        this.capacity = s.getCapacity() != null ? s.getCapacity().toString() : "-";
        this.dist = dist;
    }
}