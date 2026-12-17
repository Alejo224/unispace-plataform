package com.microservice.booking_service.dto;

import java.util.Map;

public record ErrorResponse(int status, String message, Map<String, String> fieldErrors) {}
