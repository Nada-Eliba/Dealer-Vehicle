package com.example.dealervehicleinventory.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.dealervehicleinventory.model.Vehicle;

import java.util.List;
import java.util.UUID;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {
    List<Vehicle> findByTenantIdAndModelContainingAndStatus(String tenantId, String model, String status);
    List<Vehicle> findByTenantIdAndPriceBetween(String tenantId, Double priceMin, Double priceMax);
    List<Vehicle> findByTenantIdAndDealerId(String tenantId, UUID dealerId);
}