# Keycloak Setup Guide

## Development (Docker Compose)

Keycloak is automatically provisioned with the realm export (`deploy/keycloak/realm-export.json`).

### Verify Import

1. Navigate to http://localhost:8080/admin/master/console
2. Login with default admin credentials (from docker-compose.yml)
3. Select "kobatrust" realm from dropdown
4. Verify:
   - 3 roles exist: TREASURER, MEMBER, ADMIN
   - 4 users exist: treasurer1, member1, member2, admin
   - 3 clients exist: web-frontend, mobile-app, gateway-service

## OAuth2 Token Flow

### For Web Frontend

```bash
# Authorization Code Flow
curl -X POST http://localhost:8080/realms/kobatrust/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=web-frontend&grant_type=password&username=member1&password=Member123!"
```

### For Gateway Service

```bash
# Client Credentials Flow
curl -X POST http://localhost:8080/realms/kobatrust/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -u gateway-service:gateway-secret-dev-only-change-in-prod \
  -d "grant_type=client_credentials"
```

## Production Considerations

- Change all passwords
- Use strong secret for gateway-service
- Configure SMTP for email verification
- Enable HTTPS/TLS
- Set up proper redirectUris for production domains
- Review security policy and MFA requirements

## Role-Based Access Control (RBAC)

| Role | Capabilities |
|------|--------------|
| **TREASURER** | Create loans, post transactions, reconcile variance, approve negative-pool overrides, view all data |
| **MEMBER** | View own profile, view own transactions, request loans, repay loans |
| **ADMIN** | Full access including user management and realm configuration |
