# NEXORA HR — Intelligent Workforce Operating System

> **Your People. Your Intelligence. Your Growth.**

Production-grade, enterprise-ready, multi-tenant HR SaaS built with **Java 21 + Spring Boot 3 (Modular Monolith)**, **PostgreSQL 16 (Flyway + Row-Level Security)**, **Redis**, and **React 18 + TypeScript (Strict) + Tailwind CSS**.

## Phase 1: Foundation
- **Multi-Tenancy**: `Platform → Tenant (Company) → Country Entity → Branch → Department → Team → Employee` with Hibernate `@Filter` + PostgreSQL RLS (`app.current_tenant_id`).
- **Security & Auth**: JWT access tokens + rotating refresh tokens, optional TOTP 2FA, brute-force lockout, rate limiting, AES-256-GCM field-level encryption (bank details & national ID), RFC 7807 `ProblemDetail` errors.
- **RBAC + ABAC**: Granular `module.resource.action` permissions, scope enforcement (Company / Branch / Department / Team / Self), field-level masking.
- **Employee 360 & Org Structure**: Full digital profiles, employment history, onboarding checklists, skills, digital timeline, interactive org chart, bulk CSV import/export.
- **Immutable Audit Log**: Per-tenant SHA-256 hash-chained audit trail with chain verification endpoint.
- **Design System ("Calm Intelligence")**: Light/Dark/System themes, Indigo-Violet (`#5B4BFF`) + Electric Cyan (`#06B6D4`) palette, `Ctrl/Cmd + K` command palette, WCAG 2.2 AA accessible components, i18n (`en`, `si`, `ta`).

## Quick Start (Docker Compose)
```bash
cp .env.example .env
docker compose up -d --build
```
- Frontend: `http://localhost:5173`
- Backend API: `http://localhost:8080/api/v1`
- Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- Prometheus Metrics: `http://localhost:8080/actuator/prometheus`

## Local Development (Without Docker)
See `docs/` or run:
```bash
# Backend tests (H2 PostgreSQL-compatible profile)
cd backend && mvn test

# Frontend dev server & tests
cd frontend && npm install && npm test && npm run build
```
