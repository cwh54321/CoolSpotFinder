package com.coolspot.coolspot_backend.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/geocode")
public class GeocodeController {

    private final RestTemplate restTemplate;

    @Value("${kakao.api.key}")
    private String kakaoApiKey;

    public GeocodeController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public ResponseEntity<?> geocode(@RequestParam String address) {
        String url = "https://dapi.kakao.com/v2/local/search/address.json?query="
                + address;

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "KakaoAK " + kakaoApiKey);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, Map.class);

            List<Map> documents = (List<Map>) response.getBody().get("documents");

            if (documents == null || documents.isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error_code", "ADDRESS_NOT_FOUND");
                error.put("message", "주소를 찾을 수 없습니다");
                return ResponseEntity.badRequest().body(error);
            }

            Map firstResult = documents.get(0);
            Map<String, Object> result = new HashMap<>();
            result.put("lat", Double.parseDouble((String) firstResult.get("y")));
            result.put("lng", Double.parseDouble((String) firstResult.get("x")));
            result.put("address", firstResult.get("address_name"));

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("error_code", "GEOCODE_FAILED");
            error.put("message", "주소 변환에 실패했습니다");
            return ResponseEntity.internalServerError().body(error);
        }
    }
}