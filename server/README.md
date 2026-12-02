# Laundry Booking API

NestJS REST API for booking laundry slots across student dormitories. The project uses PostgreSQL, Prisma ORM 7, JWT authentication, database-backed admin RBAC, and Swagger documentation.

## Requirements

- Node.js 22 or newer
- Docker with Docker Compose, or a PostgreSQL server
- npm

## Setup

1. Copy `.env.example` to `.env` and set a strong `JWT_SECRET` and an administrator password.
2. Start PostgreSQL:

   ```bash
   docker compose up -d postgres
   ```

3. Install dependencies and create the Prisma Client:

   ```bash
   npm install
   npm run db:generate
   ```

4. Create/update the database tables and insert the sample data:

   ```bash
   npm run db:push
   npm run db:seed
   ```

5. Start the API:

   ```bash
   npm run start:dev
   ```

Swagger UI is available at `http://localhost:3000/api/docs` and the OpenAPI JSON is available at `http://localhost:3000/api/docs-json`.

The project intentionally uses `prisma db push`; it does not use Prisma Migrate or require migration files. `npm run db:setup` runs `db push`, client generation, and seeding in one command.

## Seed data

The seed creates dormitories 1–9, with different laundry-machine counts and slot durations. Slot durations include 3, 4, 6, 8, and 12 hours. Every duration divides a 24-hour day evenly. It also creates rooms with `SINGLE` or `DOUBLE` capacity and an administrator account.

Default local administrator credentials are `admin@example.com` and `ChangeMe123!`. Override them with `ADMIN_EMAIL` and `ADMIN_PASSWORD` before seeding. Change the defaults before exposing the API outside a local development environment.

## Authentication and access control

Register residents with `POST /api/auth/register` using an existing room ID. Users receive the `USER` role automatically and cannot assign themselves a role. Sign in with `POST /api/auth/login`; the response contains `accessToken`. Send it as `Authorization: Bearer <token>` to protected endpoints.

JWT payloads contain only `userId` and `email`. The administrator guard queries PostgreSQL for the current user and role on each admin request, so a role change takes effect without waiting for a token to expire. Admin-only endpoints use both `JwtAuthGuard` and `AdminGuard`.

Room capacity is enforced by the application: one resident for a `SINGLE` room and two for a `DOUBLE` room. A resident can book laundry only in the dormitory assigned to their room. Bookings use an atomic conditional update to prevent two residents from successfully booking the same slot. Slot dates and times are generated and represented in UTC.

## Main endpoints

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a resident in an existing room |
| POST | `/api/auth/login` | Public | Sign in and receive a JWT |
| GET | `/api/auth/me` | Authenticated | Get the current profile |
| GET | `/api/dormitories` | Public | List dormitories and resource counts |
| POST/PATCH/DELETE | `/api/dormitories` | Admin | Manage dormitories |
| GET | `/api/rooms` | Public | List rooms, optionally filter by `dormitoryId` |
| POST/PATCH/DELETE | `/api/rooms` | Admin | Manage rooms |
| GET | `/api/laundry-machines` | Public | List machines, optionally filter by `dormitoryId` |
| POST/PATCH/DELETE | `/api/laundry-machines` | Admin | Manage machines |
| PATCH | `/api/laundry-machines/:id/status` | Admin | Set machine working status |
| GET | `/api/laundry-slots?dormitoryId=1&date=2026-10-20` | Public | Generate and list daily slots for working machines |
| POST | `/api/laundry-slots/:id/book` | Authenticated | Book a free slot |
| DELETE | `/api/laundry-slots/:id/booking` | Authenticated | Cancel your own booking |
| GET | `/api/users` | Admin | List users without password hashes |
| PATCH | `/api/users/:id/role` | Admin | Change a user's role |
| PATCH | `/api/users/:id/room` | Admin | Assign a user to a room |

## Database naming

Prisma uses camelCase field names and PascalCase model names in application code. `@map` and `@@map` map columns and tables to `snake_case` names in PostgreSQL, including mapped enum type names.
