package com.example.dealervehicleinventory.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.dealervehicleinventory.dto.DealerDto;
import com.example.dealervehicleinventory.model.Dealer;
import com.example.dealervehicleinventory.service.DealerService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/dealers")
public class DealerController {

    @Autowired
    private DealerService dealerService;

    @PostMapping
    public ResponseEntity<Dealer> createDealer(@RequestBody DealerDto dealerDto) {
        Dealer createdDealer = dealerService.createDealer(dealerDto);
        return new ResponseEntity<>(createdDealer, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Dealer> getDealerById(@PathVariable UUID id) {
        return dealerService.getDealerById(id)
                .map(dealer -> new ResponseEntity<>(dealer, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public ResponseEntity<List<Dealer>> getAllDealers(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        List<Dealer> dealers = dealerService.getAllDealers();
        return new ResponseEntity<>(dealers, HttpStatus.OK);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Dealer> updateDealer(@PathVariable UUID id, @RequestBody DealerDto dealerDto) {
        Dealer updatedDealer = dealerService.updateDealer(id, dealerDto);
        return new ResponseEntity<>(updatedDealer, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDealer(@PathVariable UUID id) {
        dealerService.deleteDealer(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}