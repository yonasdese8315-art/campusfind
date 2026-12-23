package com.campusfind.location.repository;

import com.campusfind.location.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LocationRepository extends JpaRepository<Location, Integer> {
    List<Location> findByActiveTrueOrderByLocationCategoryAscBuildingNameAsc();

    List<Location> findAllByOrderByActiveDescLocationCategoryAscBuildingNameAsc();

    List<Location> findByLocationCategoryAndActiveTrueOrderByBuildingNameAsc(String locationCategory);

    boolean existsByBuildingNameIgnoreCaseAndRoomNumberIgnoreCase(String buildingName, String roomNumber);
}
