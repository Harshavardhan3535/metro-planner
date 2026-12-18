package com.metro.metro_planner.web;

public record AuthResponse(String token, String email, String role) {}