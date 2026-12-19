package com.metro.metro_planner.web;

import com.metro.metro_planner.repository.CityRepository;
import com.metro.metro_planner.web.dto.CityDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cities")
public class CityController {

    private final CityRepository cityRepo;

    public CityController(CityRepository cityRepo) {
        this.cityRepo = cityRepo;
    }

    @GetMapping
    public List<CityDto> listCities() {
        return cityRepo.findAll().stream()
                .map(c -> new CityDto(c.getId(), c.getName()))
                .toList();
    }
}