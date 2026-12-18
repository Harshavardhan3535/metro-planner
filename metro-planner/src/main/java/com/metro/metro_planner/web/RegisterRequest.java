package com.metro.metro_planner.web;

public record RegisterRequest(
        @jakarta.validation.constraints.Email String email,
        @jakarta.validation.constraints.Size(min = 6) String password
) {}