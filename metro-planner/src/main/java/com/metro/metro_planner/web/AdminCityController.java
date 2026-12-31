package com.metro.metro_planner.web;

import com.metro.metro_planner.service.AdminCrudService;
import com.metro.metro_planner.web.dto.AdminVersionDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/cities/{cityId}")
public class AdminCityController {

    private final AdminCrudService svc;

    public AdminCityController(AdminCrudService svc) {
        this.svc = svc;
    }

    @GetMapping("/versions")
    public List<AdminVersionDto> versions(@PathVariable Long cityId) {
        return svc.adminListVersionsForCity(cityId);
    }
}