package com.samad.skillMapr_api.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/test")
@Tag(name = "Test", description = "Simple test endpoint")
public class TestController {

    @GetMapping("/hello")
    @Operation(summary = "Simple hello endpoint", description = "Returns a hello message")
    @ApiResponse(responseCode = "200", description = "Success")
    public String hello() {
        return "Hello from SkillMapr API!";
    }
}
