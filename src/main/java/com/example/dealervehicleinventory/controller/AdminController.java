package com.example.dealervehicleinventory.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.dealervehicleinventory.exception.CrossTenantAccessException;
import com.example.dealervehicleinventory.model.Dealer;
import com.example.dealervehicleinventory.service.DealerService;

import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final DealerService dealerService;

    @Autowired
    public AdminController(DealerService dealerService) {
        this.dealerService = dealerService;
    }

    @GetMapping("/dealers/countBySubscription")
    @PreAuthorize("hasRole($SecurityConfig.GLOBAL_ADMIN_ROLE)")
    public ResponseEntity<Map<Dealer.SubscriptionType, Long>> countDealersBySubscription() {
        Map<Dealer.SubscriptionType, Long> counts = dealerService.getDealersCountBySubscription();
        return ResponseEntity.ok(counts);
    }
}