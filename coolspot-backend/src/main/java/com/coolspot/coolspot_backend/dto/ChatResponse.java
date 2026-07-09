package com.coolspot.coolspot_backend.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter @Setter
public class ChatResponse {
    private String answer;
    private List<ShelterResponse> shelters;
    private String primaryShelterId; // 답변에서 주로 언급된 쉼터 ID

    public ChatResponse(String answer, List<ShelterResponse> shelters, String primaryShelterId) {
        this.answer = answer;
        this.shelters = shelters;
        this.primaryShelterId = primaryShelterId;
    }
}