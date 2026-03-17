package com.example.dealervehicleinventory.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.dealervehicleinventory.dto.VehicleDto;
import com.example.dealervehicleinventory.model.Vehicle;
import com.example.dealervehicleinventory.service.VehicleService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    @Autowired
    private VehicleService vehicleService;

    @PostMapping
    public ResponseEntity<Vehicle> createVehicle(@RequestBody Vehicle vehicle) {
        Vehicle createdVehicle = vehicleService.createVehicle(vehicle);
        return new ResponseEntity<>(createdVehicle, HttpStatus.CREATED);
    }
    @GetMapping("/{id}")
    public ResponseEntity<Vehicle> getVehicleById(@PathVariable UUID id) {
        Optional<Vehicle> vehicleOpt = vehicleService.getVehicleById(id);
        return vehicleOpt
                .map(vehicle -> new ResponseEntity<>(vehicle, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public ResponseEntity<List<Vehicle>> getVehicles(
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Double priceMin,
            @RequestParam(required = false) Double priceMax,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        BigDecimal priceMinBd = priceMin != null ? BigDecimal.valueOf(priceMin) : null;
        BigDecimal priceMaxBd = priceMax != null ? BigDecimal.valueOf(priceMax) : null;
        Page<Vehicle> vehiclesPage = vehicleService.getVehicles(model, status, priceMinBd, priceMaxBd, page, size, null);
        List<Vehicle> vehicles = vehiclesPage.getContent();
        return new ResponseEntity<>(vehicles, HttpStatus.OK);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Vehicle> updateVehicle(@PathVariable UUID id, @RequestBody VehicleDto vehicleDto) {
        Optional<Vehicle> existingOpt = vehicleService.getVehicleById(id);
        if (!existingOpt.isPresent()) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        Vehicle existing = existingOpt.get();
        // copy non-null properties from DTO to the existing entity
        org.springframework.beans.BeanUtils.copyProperties(vehicleDto, existing, getNullPropertyNames(vehicleDto));
        Vehicle updatedVehicle = vehicleService.updateVehicle(id, existing);
        return new ResponseEntity<>(updatedVehicle, HttpStatus.OK);
    }

    private String[] getNullPropertyNames(Object source) {
        final org.springframework.beans.BeanWrapper src = new org.springframework.beans.BeanWrapperImpl(source);
        java.beans.PropertyDescriptor[] pds = src.getPropertyDescriptors();
        java.util.Set<String> emptyNames = new java.util.HashSet<>();
        for (java.beans.PropertyDescriptor pd : pds) {
            Object srcValue = src.getPropertyValue(pd.getName());
            if (srcValue == null) emptyNames.add(pd.getName());
        }
        String[] result = new String[emptyNames.size()];
        return emptyNames.toArray(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable UUID id) {
        vehicleService.deleteVehicle(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping(params = "subscription")
    public ResponseEntity<List<Vehicle>> getPremiumVehicles() {
        Page<Vehicle> vehiclesPage = vehicleService.getVehicles(null, "PREMIUM", null, null, 0, 10, null);
        List<Vehicle> vehicles = vehiclesPage.getContent();
        return new ResponseEntity<>(vehicles, HttpStatus.OK);
    }
}