# Pulpit pracownika z obiegiem wniosków i obsługą zastępstw

Projekt zaliczeniowy z przedmiotu **Zaawansowane Programowanie Obiektowe (2026/2027)** — aplikacja webowa (REST API + SPA) do obsługi obiegu wniosków pracowniczych z automatycznym przekierowywaniem do zastępców i eskalacją w hierarchii.

## Stos technologiczny

- **Backend:** Java 25 LTS, Spring Boot 4.2.0 (Spring Framework 7, Spring Data JPA / Hibernate 7), Gradle 9.9.4 (Kotlin DSL), Flyway, Bean Validation
- **Baza danych:** PostgreSQL 17 (`postgres:17-alpine`, Docker Compose w dev, Testcontainers 2.x w testach)
- **Frontend:** Angular 22.3 + Angular Material 22.3 + TypeScript 6 (standalone components, Signals, Reactive Forms)
- **Dokumentacja projektu:** [docs/decisions.md](docs/decisions.md), [docs/labs/](docs/labs/), [sprints.md](sprints.md)

## Struktura repozytorium

- `Project/backend/` — aplikacja Spring Boot 4 (`pl.zpo.dashboard`, układ `package-by-feature`: `org`, `availability`, `workflow`, `templates`, `security`, `common`) oraz `compose.yaml`
- `Project/frontend/` — aplikacja Angular + Angular Material z proxy `/api/** -> http://localhost:8080`
- `docs/` — decyzje architektoniczne (`decisions.md`) i instrukcje laboratoriów (`labs/`)
- `Domukentacja/spec_java/` — specyfikacja wymagań Etapu I

## Wymagania wstępne

- **JDK 25 LTS** (sprawdź: `java -version`)
- **Docker Desktop** (uruchomiony — wymagany przez PostgreSQL w dev oraz Testcontainers w testach)
- **Node.js 22 LTS lub 24 LTS** (wymagany przez Angular 22; na Windows najwygodniej przez `nvm`)

## Jak uruchomić (Windows / PowerShell)

### 1. Baza danych PostgreSQL (dev)

Baza wystawiana jest na porcie `5433` hosta (mapowanie `5433:5432`):

```powershell
cd Project\backend
docker compose up -d
docker compose ps
```

### 2. Testy backendu (Testcontainers)

Testy uruchamiają niezależny kontener `postgres:17-alpine` przez Testcontainers (nie używają bazy z kroku 1, ale wymagają działającego Docker Desktop):

```powershell
cd Project\backend
.\gradlew test
```

### 3. Backend (Spring Boot na porcie 8080)

```powershell
cd Project\backend
.\gradlew bootRun
```

Weryfikacja ręczna: otwórz `http://localhost:8080/api/health` (oczekiwany JSON ze statusem `"UP"`).

### 4. Frontend (Angular na porcie 4200 z proxy `/api`)

W osobnym oknie terminala:

```powershell
cd Project\frontend
npm install
npm start
```

Otwórz w przeglądarce `http://localhost:4200`. Żądania pod `/api/**` są automatycznie przekierowywane przez `src/proxy.conf.json` na `http://localhost:8080`.
