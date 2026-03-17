# Dealer Vehicle Inventory Service

## Overview
The Dealer Vehicle Inventory Service is a multi-tenant application designed to manage dealers and their vehicles. It provides a RESTful API for creating, retrieving, updating, and deleting dealer and vehicle records, while ensuring tenant isolation and security.

## Features
- Multi-tenancy support with tenant identification through the `X-Tenant-Id` header.
- Dealer management with subscription types (BASIC, PREMIUM).
- Vehicle management with status tracking (AVAILABLE, SOLD).
- Admin functionalities for counting dealers by subscription type.

## Data Model
### Dealer
- **id**: UUID
- **tenant_id**: String
- **name**: String
- **email**: String
- **subscriptionType**: Enum {BASIC, PREMIUM}

### Vehicle
- **id**: UUID
- **tenant_id**: String
- **dealerId**: UUID (Foreign Key)
- **model**: String
- **price**: Decimal
- **status**: Enum {AVAILABLE, SOLD}

## API Endpoints
### Dealers
- **POST** `/dealers`: Create a new dealer.
- **GET** `/dealers/{id}`: Retrieve a dealer by ID.
- **GET** `/dealers`: Retrieve a list of dealers (supports pagination and sorting).
- **PATCH** `/dealers/{id}`: Update a dealer's information.
- **DELETE** `/dealers/{id}`: Delete a dealer.

### Vehicles
- **POST** `/vehicles`: Create a new vehicle.
- **GET** `/vehicles/{id}`: Retrieve a vehicle by ID.
- **GET** `/vehicles`: Retrieve a list of vehicles (supports filters: model, status, priceMin/priceMax; pagination and sorting).
- **PATCH** `/vehicles/{id}`: Update a vehicle's information.
- **DELETE** `/vehicles/{id}`: Delete a vehicle.

### Query
- **GET** `/vehicles?subscription=PREMIUM`: Retrieve vehicles from dealers with PREMIUM subscription type (tenant-scoped).

### Admin (GLOBAL_ADMIN only)
- **GET** `/admin/dealers/countBySubscription`: Retrieve counts of dealers by subscription type (BASIC, PREMIUM).

## Acceptance Checks
- Missing `X-Tenant-Id` results in a 400 Bad Request.
- Cross-tenant access is blocked with a 403 Forbidden response.
- The `subscription=PREMIUM` query only returns vehicles for PREMIUM dealers within the caller’s tenant.
- Admin counts endpoint requires GLOBAL_ADMIN privileges.

## Setup Instructions
1. Clone the repository.
2. Navigate to the project directory.
3. Build the project using Maven: `mvn clean install`.
4. Run the application: `mvn spring-boot:run`.
5. Access the API at `http://localhost:8080`.

## Usage Guidelines
- Ensure to include the `X-Tenant-Id` header in all requests to identify the tenant.
- Use appropriate HTTP methods for each endpoint as specified.
- Follow the data model structure when creating or updating records.

## License
This project is licensed under the MIT License. See the LICENSE file for more details.