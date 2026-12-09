# Dormitory App

A native Android application for university dormitory residents and administrators, with a laundry reservation system, administration notifications and new residents guide.

## Features

### Residents
- Account registration with dormitory and room selection, and JWT-based login.
- Home dashboard with upcoming reservations and resident guide progress.
- Laundry booking with a weekly calendar, live availability, machine selection and cancellation.
- Multiple-slot selection and visual grouping of adjacent reservations.
- Three-slot weekly limit (currently enforced on the client only).
- Android Calendar integration for confirmed reservations.
- Interactive new resident guide with a persistent checklist.
- Locally saved session, reservations, cached availability and language preferences.
- Read-only cached availability during network failures in an active session.
- English and Polish localization, light and dark themes.

### Administrators
- Shared login screen with automatic role-based navigation.
- Dormitory, room and washing machine management.
- Configurable laundry slot duration and machine working status.
- Weekly laundry schedule with availability overview.
- User management and room assignment.
- Root administrator: management of all dormitories and user roles.
- Server-side authorization and database updates through the REST API.

## Tech stack

- **Android:** Kotlin, Jetpack Compose, Material 3, ViewModel, StateFlow, DataStore and SharedPreferences.
- **Backend:** NestJS, TypeScript, Prisma, PostgreSQL, JWT and Swagger.

## Getting started

### 1. Prerequisites

- Android Studio with the project's required Android SDK and Platform-Tools (ADB).
- Node.js 22.12+ and npm.
- Docker Desktop running with Linux container.
- Git.

Clone the repository and switch to the integrated branch:

```powershell
git clone https://github.com/Empl0yee/mobile.git
```

### 2. Start PostgreSQL

Create a local development database:

```powershell
docker run --name dorm -e POSTGRES_PASSWORD=admin -e POSTGRES_DB=dorm -p 127.0.0.1:5432:5432 -d postgres:16
```

### 3. Configure and start the backend

From the project root (mobile/):

```powershell
cd server
npm ci
```

Ask development team for `server/.env`

Generate a random JWT secret and paste it into `.env`:

```powershell
node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
```

Initialize a **new local database** from root directory:

```powershell
npm run db:generate
npm run db:push
npm run db:seed
```

Switch to server/ directory and start the server:

```powershell
cd server
```

```powershell
npm run start:dev
```

### 4. Run the Android application

Open the repository root in Android Studio and complete Gradle Sync. The default API address in `app/src/main/java/com/example/dorm/data/server/ServerApi.kt` is:

```kotlin
const val BASE_URL = "http://127.0.0.1:3000/api/"
```

For a physical Android phone, enable USB debugging, connect it via USB and authorize the computer. For an emulator, create or launch an Android Virtual Device in Device Manager.

With the devices connected, use a separate terminal (ADB must be available):

```powershell
adb devices
adb -d reverse tcp:3000 tcp:3000  # Physical USB device
adb -e reverse tcp:3000 tcp:3000  # Emulator
```

Select a device in Android Studio and run the **Debug** build.


### 5. Subsequent runs

Start Docker Desktop, run `docker start dorm`, then run `npm run start:dev` in `server/`. Start the emulator and/or connect the phone, repeat the corresponding ADB reverse commands after reconnecting, and open the application.

There is no need to reinstall dependencies, regenerate the JWT secret or reseed the database on every run.

