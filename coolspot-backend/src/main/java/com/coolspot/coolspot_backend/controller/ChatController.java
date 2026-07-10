package com.coolspot.coolspot_backend.controller;

import com.coolspot.coolspot_backend.dto.ChatRequest;
import com.coolspot.coolspot_backend.dto.ChatResponse;
import com.coolspot.coolspot_backend.dto.ShelterResponse;
import com.coolspot.coolspot_backend.entity.Shelter;
import com.coolspot.coolspot_backend.repository.ShelterRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/chat")
public class ChatController {

    private final ShelterRepository shelterRepository;
    private final RestTemplate restTemplate;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public ChatController(ShelterRepository shelterRepository, RestTemplate restTemplate) {
        this.shelterRepository = shelterRepository;
        this.restTemplate = restTemplate;
    }

    @PostMapping
    public ResponseEntity<?> chat(@RequestBody ChatRequest request) {
        String question = request.getQuestion();

        List<Shelter> nearbyShelters;
        String region = extractRegionFromText(question);

        if (region != null) {
            nearbyShelters = shelterRepository.findByAddressContaining(region);
        } else if (request.getLat() != null && request.getLng() != null) {
            nearbyShelters = shelterRepository.findNearby(request.getLat(), request.getLng(), 2000.0);
        } else {
            Map<String, String> result = new HashMap<>();
            result.put("answer", "위치를 알려주시거나 지역명을 함께 말씀해주세요");
            return ResponseEntity.ok(result);
        }

        if (nearbyShelters.isEmpty()) {
            Map<String, String> result = new HashMap<>();
            result.put("answer", "주변에 등록된 쉼터가 없습니다");
            return ResponseEntity.ok(result);
        }

        StringBuilder sheltersInfo = new StringBuilder();
        for (Shelter s : nearbyShelters) {
            String distText = "";
            if (request.getLat() != null && request.getLng() != null) {
                double dist = haversine(request.getLat(), request.getLng(), s.getLatitude(), s.getLongitude());
                distText = String.format(", 약 %.0fm 거리", dist);
            }
            sheltersInfo.append(String.format("- %s (운영시간: %s%s)\n", s.getShelterName(), s.getOpenHours(), distText));
        }

        String prompt = String.format(
                "사용자 질문: \"%s\"\n\n" +
                        "아래는 근처 쉼터 목록입니다:\n%s\n" +
                        "위 정보를 바탕으로 사용자에게 친절한 한국어로 답변해줘. " +
                        "쉼터명, 대략적인 거리, 운영시간을 포함해서 2~3문장으로 간결하게 답변해.",
                question, sheltersInfo.toString()
        );

        try {
            String answer = callGemini(prompt);
            List<ShelterResponse> shelterResponses = nearbyShelters.stream()
                    .map(s -> {
                        Double dist = (request.getLat() != null && request.getLng() != null)
                                ? haversine(request.getLat(), request.getLng(), s.getLatitude(), s.getLongitude())
                                : null;
                        return new ShelterResponse(s, dist);
                    })
                    .toList();
            String primaryId = nearbyShelters.get(0).getShelterId();
            return ResponseEntity.ok(new ChatResponse(answer, shelterResponses, primaryId));
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, String> error = new HashMap<>();
            error.put("error_code", "LLM_TIMEOUT_OR_ERROR");
            error.put("message", "잠시 후 다시 시도해주세요");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
        }
    }

    private String callGemini(String prompt) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=" + geminiApiKey;
        Map<String, Object> part = new HashMap<>();
        part.put("text", prompt);

        Map<String, Object> content = new HashMap<>();
        content.put("parts", List.of(part));

        Map<String, Object> body = new HashMap<>();
        body.put("contents", List.of(content));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

        List candidates = (List) response.getBody().get("candidates");
        Map firstCandidate = (Map) candidates.get(0);
        Map contentResult = (Map) firstCandidate.get("content");
        List parts = (List) contentResult.get("parts");
        Map firstPart = (Map) parts.get(0);
        return (String) firstPart.get("text");
    }

    private String extractRegionFromText(String text) {
        String[] regions = {"종로구", "중구", "용산구", "성동구", "광진구", "동대문구",
                "중랑구", "성북구", "강북구", "도봉구", "노원구", "은평구",
                "서대문구", "마포구", "양천구", "강서구", "구로구", "금천구",
                "영등포구", "동작구", "관악구", "서초구", "강남구", "송파구", "강동구"};
        for (String r : regions) {
            if (text.contains(r)) return r;
        }
        return null;
    }

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng/2) * Math.sin(dLng/2);
        return 2 * R * Math.asin(Math.sqrt(a));
    }
}