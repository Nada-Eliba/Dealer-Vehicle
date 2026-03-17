package com.example.dealervehicleinventory.exception;

public class TenantMissingException extends RuntimeException {
    public TenantMissingException(String message) {
        super("X-Tenant-Id header is missing");
    }
}