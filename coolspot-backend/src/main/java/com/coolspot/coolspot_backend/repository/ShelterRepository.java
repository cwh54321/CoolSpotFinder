package com.coolspot.coolspot_backend.repository;

import com.coolspot.coolspot_backend.entity.Shelter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface ShelterRepository extends JpaRepository<Shelter, String> {

    Optional<Shelter> findByShelterNameAndAddress(String shelterName, String address);

    List<Shelter> findByAddressContaining(String keyword);

    @Query(value =
            "SELECT * FROM (" +
                    "  SELECT *, " +
                    "  (6371000 * acos(cos(radians(:lat)) * cos(radians(latitude)) * " +
                    "  cos(radians(longitude) - radians(:lng)) + sin(radians(:lat)) * " +
                    "  sin(radians(latitude)))) AS distance " +
                    "  FROM shelter" +
                    ") sub " +
                    "WHERE distance <= :radius " +
                    "ORDER BY distance ASC",
            nativeQuery = true)
    List<Shelter> findNearby(@Param("lat") double lat, @Param("lng") double lng, @Param("radius") double radius);
}