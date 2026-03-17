package com.example.dealervehicleinventory.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/")
public class RootController {

    @GetMapping
    public Map<String, String> root() {
        Map<String, String> map = new HashMap<>();
        map.put("message", "Dealer Vehicle Inventory API");
        map.put("dealers", "/dealers");
        map.put("vehicles", "/vehicles");
        map.put("admin", "/admin/dealers/countBySubscription");
        return map;
    }
}
