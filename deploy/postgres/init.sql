-- Initialize databases for each service
CREATE DATABASE ledger OWNER kobatrust;
CREATE DATABASE identity OWNER kobatrust;
CREATE DATABASE loan OWNER kobatrust;
CREATE DATABASE reconciliation OWNER kobatrust;
CREATE DATABASE analytics OWNER kobatrust;
CREATE DATABASE keycloak OWNER kobatrust;

-- All services use single 'kobatrust' database with schemas
-- Schema creation will be handled by Flyway migrations per service
