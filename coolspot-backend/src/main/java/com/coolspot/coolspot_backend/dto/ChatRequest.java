package com.coolspot.coolspot_backend.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ChatRequest {
    private String question;
    private Double lat;
    private Double lng;
}