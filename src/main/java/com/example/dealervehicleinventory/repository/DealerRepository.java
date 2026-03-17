package com.example.dealervehicleinventory.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.dealervehicleinventory.model.Dealer;

import java.util.UUID;

@Repository
public interface DealerRepository extends JpaRepository<Dealer, UUID> {
}