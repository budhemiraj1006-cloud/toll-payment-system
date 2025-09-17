# User Dashboard System

## Overview
The User Dashboard system provides a comprehensive interface for authenticated users to view their toll payment statistics, manage vehicles, and monitor their account activity.

## Architecture

### Package Structure
```
src/main/java/com/example/toll_plaza_system/
├── controller/userdashboard/
│   ├── UserDashboardController.java
│   └── README.md
└── service/userdashboard/
    └── UserDashboardService.java
```

### Components

#### 1. UserDashboardController
**Location**: `controller/userdashboard/UserDashboardController.java`

**Primary Endpoints**:
- `GET /user/dashboard` - Main dashboard page (returns Thymeleaf template)
- `GET /user/dashboard-simple` - Simplified dashboard page
- `GET /user/dashboard/stats` - Basic statistics (JSON API)
- `GET /user/dashboard/recent-activity` - Recent transactions (JSON API)
- `GET /user/dashboard/vehicles` - User vehicles (JSON API)
- `GET /user/dashboard/insights` - AI insights and recommendations (JSON API)
- `GET /user/dashboard/activity-summary` - 30-day activity summary (JSON API)
- `GET /user/dashboard/comprehensive-stats` - Complete statistics (JSON API)
- `GET /user/dashboard/health` - Health check endpoint

#### 2. UserDashboardService
**Location**: `service/userdashboard/UserDashboardService.java`

**Primary Methods**:
- `generateDashboardStatistics(User user)` - Comprehensive statistics generation
- `getUserActivitySummary(User user, int days)` - Activity analysis
- `getDashboardInsights(User user)` - Generate user insights and recommendations

## Features

### 1. Authentication & Security
- All endpoints require authentication
- Automatic redirect to login page for unauthenticated users
- Security context integration with Spring Security

### 2. Dashboard Views
- **Full Dashboard**: Comprehensive view with statistics, vehicles, and recent transactions
- **Simple Dashboard**: Streamlined view for basic information
- Responsive design with Indian-themed styling

### 3. Statistics & Analytics
- Total trips and spending analysis
- Monthly and weekly spending trends
- Average trip costs
- Vehicle usage patterns
- Time-based activity analysis

### 4. API Endpoints
All API endpoints return JSON data and support AJAX requests:

#### Statistics API (`/user/dashboard/stats`)
```json
{
  "totalTrips": 48,
  "totalVehicles": 2,
  "walletBalance": 1250.00,
  "monthlySpending": 450.00,
  "totalSpending": 2400.00,
  "avgTripCost": 50.00,
  "recentActivityCount": 5,
  "lastUpdated": "2024-09-10T20:30:00"
}
```

#### Insights API (`/user/dashboard/insights`)
```json
{
  "walletInsight": "Your wallet balance is adequate for regular usage.",
  "usageInsight": "You're making mostly local trips with lower toll costs.",
  "vehicleInsight": "You have 2 registered vehicles. Great for managing multiple trips.",
  "savingsInsight": "Using our digital toll system saves you time and provides transaction records.",
  "status": "success"
}
```

#### Activity Summary API (`/user/dashboard/activity-summary`)
```json
{
  "totalTransactions": 12,
  "totalAmount": 600.00,
  "averagePerDay": 20.00,
  "mostActiveDay": "MONDAY",
  "period": "30 days",
  "status": "success"
}
```

## Integration

### Templates
The system integrates with Thymeleaf templates located at:
- `src/main/resources/templates/user/dashboard.html`
- `src/main/resources/templates/user/dashboard-simple.html`

### Dependencies
- **Entities**: User, Vehicle, Transaction
- **Repositories**: UserRepository, VehicleRepository
- **Services**: TransactionService, UserDashboardService
- **Security**: Spring Security for authentication

### Database Integration
- Reads from user, vehicle, and transaction tables
- No direct database writes (read-only for dashboard)
- Supports pagination for large transaction histories

## Usage Examples

### Accessing the Dashboard
```bash
# Full dashboard (requires authentication)
GET /user/dashboard

# Simple dashboard
GET /user/dashboard-simple
```

### AJAX Data Loading
```javascript
// Load dashboard statistics
fetch('/user/dashboard/stats')
  .then(response => response.json())
  .then(data => {
    document.getElementById('total-trips').textContent = data.totalTrips;
    document.getElementById('wallet-balance').textContent = data.walletBalance;
  });

// Load insights
fetch('/user/dashboard/insights')
  .then(response => response.json())
  .then(data => {
    console.log('Wallet insight:', data.walletInsight);
  });
```

## Error Handling
- **401 Unauthorized**: User not authenticated
- **500 Internal Server Error**: System errors with detailed error messages
- Graceful degradation with default values when statistics calculation fails

## Performance Considerations
- Statistics are calculated on-demand (consider caching for high-traffic scenarios)
- Recent transactions limited to configurable number (default: 5-10)
- Efficient database queries using JPA repositories

## Security Features
- Authentication required for all endpoints
- User context isolation (users can only see their own data)
- SQL injection protection through JPA/Hibernate
- XSS protection through Thymeleaf templating

## Future Enhancements
- Real-time dashboard updates using WebSocket
- Dashboard customization and user preferences
- Advanced analytics and predictive insights
- Export functionality for reports
- Dashboard widget system for modular components

## Testing
All endpoints return appropriate HTTP status codes:
- `200 OK` for successful requests
- `401 Unauthorized` for authentication failures
- `500 Internal Server Error` for system errors

Test authentication:
```bash
curl -I http://localhost:8080/user/dashboard/health
# Expected: HTTP/1.1 401 Unauthorized
```

## Configuration
No special configuration required. The system uses:
- Default Spring Boot configuration
- Existing database configuration
- Standard Spring Security setup
