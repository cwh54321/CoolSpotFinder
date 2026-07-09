package com.coolspot.coolspot_backend.controller;

import com.coolspot.coolspot_backend.entity.Shelter;
import com.coolspot.coolspot_backend.repository.ShelterRepository;
import com.coolspot.coolspot_backend.dto.ShelterResponse;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import java.io.StringReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;

@RestController
@CrossOrigin(origins = "*")
public class ShelterController {

    private final ShelterRepository shelterRepository;
    private final RestTemplate restTemplate;

    @Value("${seoul.api.key}")
    private String seoulApiKey;

    public ShelterController(ShelterRepository shelterRepository, RestTemplate restTemplate) {
        this.shelterRepository = shelterRepository;
        this.restTemplate = restTemplate;
    }

    // ===== 일반 사용자용 API (누구나 호출 가능) =====

    @GetMapping("/shelters")
    public ResponseEntity<?> getNearbyShelters(
            @RequestParam Double lat,
            @RequestParam Double lng,
            @RequestParam(defaultValue = "2000") Double radius) {

        List<Shelter> shelters = shelterRepository.findNearby(lat, lng, radius);
        List<ShelterResponse> result = shelters.stream()
                .map(s -> new ShelterResponse(s, haversine(lat, lng, s.getLatitude(), s.getLongitude())))
                .toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/shelters/{shelterId}")
    public ResponseEntity<?> getShelterDetail(@PathVariable String shelterId) {
        return shelterRepository.findById(shelterId)
                .map(s -> ResponseEntity.ok(new ShelterResponse(s, null)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // ===== 관리자용 API =====

    @PostMapping("/admin/shelters/upload")
    @Transactional
    public ResponseEntity<?> uploadCsv(@RequestParam("file") MultipartFile file) {
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), "UTF-8"))) {
            List<String[]> rows = reader.readAll();

            if (rows.isEmpty()) {
                return errorResponse("CSV 형식이 올바르지 않습니다");
            }

            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length < 6) {
                    return errorResponse("CSV 형식이 올바르지 않습니다");
                }
                try {
                    Float.parseFloat(row[2]);
                    Float.parseFloat(row[3]);
                } catch (NumberFormatException e) {
                    return errorResponse("CSV 형식이 올바르지 않습니다");
                }
            }

            int inserted = 0;
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);

                String name = row[0];
                String address = row[1];

                Shelter shelter = shelterRepository
                        .findByShelterNameAndAddress(name, address)
                        .orElse(new Shelter());

                if (shelter.getShelterId() == null) {
                    shelter.setShelterId(UUID.randomUUID().toString());
                }

                shelter.setShelterName(name);
                shelter.setAddress(address);
                shelter.setLatitude(Float.parseFloat(row[2]));
                shelter.setLongitude(Float.parseFloat(row[3]));
                shelter.setOpenHours(row[4]);
                shelter.setPhone(row[5]);
                shelter.setUpdatedAt(LocalDateTime.now());

                shelterRepository.save(shelter);
                inserted++;
            }

            Map<String, Object> result = new HashMap<>();
            result.put("message", "적재 완료");
            result.put("insertedCount", inserted);
            return ResponseEntity.ok(result);

        } catch (CsvException e) {
            return errorResponse("CSV 형식이 올바르지 않습니다");
        } catch (IOException e) {
            return errorResponse("파일을 읽을 수 없습니다");
        }
    }
    @PostMapping("/admin/shelters/sync-seoul-api")
    @Transactional
    public ResponseEntity<?> syncFromSeoulApi(@RequestParam(defaultValue = "1") int start,
                                              @RequestParam(defaultValue = "100") int end) {
        String url = String.format(
                "http://openapi.seoul.go.kr:8088/%s/xml/TbGtnHwcwP/%d/%d/",
                seoulApiKey, start, end
        );

        try {
            String xml = restTemplate.getForObject(url, String.class);

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xml)));

            NodeList rows = doc.getElementsByTagName("row");
            int inserted = 0;

            for (int i = 0; i < rows.getLength(); i++) {
                Element row = (Element) rows.item(i);

                String name = getTagValue(row, "R_AREA_NM");
                String address = getTagValue(row, "R_DETL_ADD");
                if (address == null || address.isEmpty()) {
                    address = getTagValue(row, "LOTNO_ADDR");
                }
                String latStr = getTagValue(row, "LAT");
                String lonStr = getTagValue(row, "LON");
                String rmrk = getTagValue(row, "RMRK");
                String category = getTagValue(row, "FACILITY_TYPE1");
                String capacityStr = getTagValue(row, "USE_PRNB");

                if (name == null || latStr == null || lonStr == null) continue;

                Shelter shelter = shelterRepository
                        .findByShelterNameAndAddress(name, address)
                        .orElse(new Shelter());

                if (shelter.getShelterId() == null) {
                    shelter.setShelterId(UUID.randomUUID().toString());
                }

                shelter.setShelterName(name);
                shelter.setAddress(address);
                shelter.setLatitude(Float.parseFloat(latStr));
                shelter.setLongitude(Float.parseFloat(lonStr));
                shelter.setOpenHours(rmrk != null ? rmrk : "-");
                shelter.setPhone("");
                shelter.setCategory(category);
                shelter.setCapacity(capacityStr != null && !capacityStr.isEmpty() ? Integer.parseInt(capacityStr) : null);
                shelter.setUpdatedAt(LocalDateTime.now());

                shelterRepository.save(shelter);
                inserted++;
            }

            Map<String, Object> result = new HashMap<>();
            result.put("message", "서울시 API 연동 적재 완료");
            result.put("insertedCount", inserted);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return errorResponse("서울시 API 연동에 실패했습니다: " + e.getMessage());
        }
    }

    private String getTagValue(Element element, String tag) {
        NodeList nodeList = element.getElementsByTagName(tag);
        if (nodeList.getLength() == 0) return null;
        Node node = nodeList.item(0).getFirstChild();
        return node != null ? node.getNodeValue() : null;
    }

    // ===== 공통 헬퍼 =====

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng/2) * Math.sin(dLng/2);
        return 2 * R * Math.asin(Math.sqrt(a));
    }

    private ResponseEntity<?> errorResponse(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error_code", "INVALID_CSV_FORMAT");
        error.put("message", message);
        return ResponseEntity.badRequest().body(error);
    }
}
