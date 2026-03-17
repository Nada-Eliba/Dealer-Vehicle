package com.example.dealervehicleinventory.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.dealervehicleinventory.exception.CrossTenantAccessException;
import com.example.dealervehicleinventory.model.Dealer;
import com.example.dealervehicleinventory.model.Vehicle;
import com.example.dealervehicleinventory.repository.VehicleRepository;
import com.example.dealervehicleinventory.util.TenantContext;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class VehicleService {

    @Autowired
    private VehicleRepository vehicleRepository;

    public Vehicle createVehicle(Vehicle vehicle) {
        vehicle.setTenantId(TenantContext.getCurrentTenant());
        return vehicleRepository.save(vehicle);
    }

    public Optional<Vehicle> getVehicleById(UUID id) {
        return vehicleRepository.findById(id);
    }

    public Page<Vehicle> getVehicles(String model, String status, BigDecimal priceMin, BigDecimal priceMax, int page, int size, String sort) {
        String tenantId = TenantContext.getCurrentTenant();

        // Fall back to in-memory filtering when a repository method isn't available.
        // Load all vehicles (requires VehicleRepository to expose findAll()) and apply filters here.
        List<Vehicle> all = vehicleRepository.findAll();
        List<Vehicle> filtered = all.stream()
                .filter(v -> tenantId == null || tenantId.equals(v.getTenantId()))
                .filter(v -> model == null || v.getModel() == null || v.getModel().toLowerCase().contains(model.toLowerCase()))
                .filter(v -> status == null || v.getStatus() == null || v.getStatus().name().equalsIgnoreCase(status))
                .filter(v -> priceMin == null || v.getPrice() == null || v.getPrice().compareTo(priceMin) >= 0)
                .filter(v -> priceMax == null || v.getPrice() == null || v.getPrice().compareTo(priceMax) <= 0)
                .collect(Collectors.toList());

        int start = page * size;
        if (start >= filtered.size()) {
            return new PageImpl<>(Collections.emptyList(), PageRequest.of(page, size), filtered.size());
        }
        int end = Math.min(start + size, filtered.size());
        List<Vehicle> content = filtered.subList(start, end);

        // Preserve requested sort in the PageRequest if provided; if sort is null or empty, default pageable without sort.
        PageRequest pageable = (sort == null || sort.isEmpty()) ? PageRequest.of(page, size) : PageRequest.of(page, size, Sort.by(sort));
        return new PageImpl<>(content, pageable, filtered.size());
    }

    public Vehicle updateVehicle(UUID id, Vehicle vehicle) {
        if (!vehicleRepository.existsById(id)) {
            throw new CrossTenantAccessException("Vehicle not found");
        }
        vehicle.setId(id);
        vehicle.setTenantId(TenantContext.getCurrentTenant());
        return vehicleRepository.save(vehicle);
    }

    public void deleteVehicle(UUID id) {
        vehicleRepository.deleteById(id);
    }

    public List<Vehicle> getPremiumVehicles() {
        String tenantId = TenantContext.getCurrentTenant();
        List<Vehicle> all = vehicleRepository.findAll();
        return all.stream()
                .filter(v -> tenantId == null || tenantId.equals(v.getTenantId()))
                .filter(v -> v.getStatus() != null 
                    && (String.valueOf(Dealer.SubscriptionType.PREMIUM)).equalsIgnoreCase(v.getStatus().name()))
                .collect(Collectors.toList());
    }
}