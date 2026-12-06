# Fritz EV Online Store (EECS 4413, Fall 2026)

Web store for new and pre-owned electric vehicles.
Team: Tamjeed, Zaaid, Mohammed, Ronak.

Live site: https://eecs-4413.vercel.app/vehicles | Backend API: https://fritz-ev-api.onrender.com | Design: [Figma](https://www.figma.com/design/qcv0daGnau3Luha1300vS5)

| Layer | Tech |
|---|---|
| Back end | Java 21, Spring Boot 4.1 (Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation), Maven wrapper |
| Database | Supabase (PostgreSQL) in the cloud, H2 in-memory (PostgreSQL mode) locally, no setup needed |
| Front end | React 19 + Vite + Tailwind CSS 4 (`frontend/`). D2's no-CSS pages are in `backend/src/main/resources/static/` |
| Deployment | Vercel (React front end, proxies /api), Docker on Render (API), Supabase (database). See [docs/deployment.md](docs/deployment.md) |

## Run it locally

Prerequisites: **JDK 21+** and **Node 20+**. Maven doesn't need to be installed, because the wrapper is included.

```bash
# 1. Back end  ->  http://localhost:8080
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 2. Front end ->  http://localhost:5173   (second terminal)
cd frontend
npm install
npm run dev
```

The back end starts an in-memory database and loads `schema.sql` and `data.sql` on every start, so each run begins with fresh demo data.

* D2 plain-HTML catalogue and calculator pages: http://localhost:8080/catalog
* The supplementary `backend/src/main/resources/catalog-seed.sql` is a merge fragment for Mohammed; it is not loaded automatically. The existing `data.sql` already seeds 14 vehicles and their options for local development.
* Basic D2 pages (plain HTML): http://localhost:8080/
* H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:fritzev`, user `sa`, no password)
* Health check: http://localhost:8080/actuator/health
* Cloud: the free Render tier sleeps after about 15 minutes idle, so open the site once before a demo (first load takes 30 to 60 s).

Demo accounts:

| User | Password | Notes |
|---|---|---|
| `admin` | `Admin123!` | ADMIN, can run the reports |
| `alice` | `Password123!` | verified EV owner, can write reviews |
| `bob` | `Password123!` | **not** verified, used for the review rejection test |
| `carol` | `Password123!` | verified EV owner |

Mock payment (for demos): attempts 1 and 2 are approved, the 3rd is denied ("Credit Card Authorization Failed."), then the pattern repeats. A denied payment leaves the cart, stock and orders unchanged.

To run against Supabase instead of H2, see [docs/deployment.md](docs/deployment.md).

### Settings (environment variables)

| Variable | Default | What it does |
|---|---|---|
| `ANTHROPIC_API_KEY` | not set | Claude API key for the chatbot. Without it the chatbot replies with the offline stub. Never commit it |
| `LLM_MODEL` | `claude-opus-5-5` | Claude model the chatbot uses |
| `PAYMENT_PROVIDER` | `mock` | `mock` = the course's mock gateway (approve, approve, deny); `none` = every payment fails |
| `TAX_RATE` / `TAX_LABEL` | `0.13` / `HST` | Sales tax added to the cart and charged at checkout (Ontario HST). `0` turns tax off |
| `CHECKOUT_ENABLED` | `true` | Cloud profile only: turns checkout off when `false` |
| `TEST_DRIVE_ON_DEMAND_DAYS` | `14` in the cloud, off locally | Days ahead in which test-drive slots are created the first time a day is opened |
| `TZ` | host default | `America/Toronto` in the cloud, so slot times follow store time |


## Run the tests

**JUnit + MockMvc** (starts an in-memory H2 database, no setup):

```bash
cd backend && ./mvnw test
```

Test classes: `MohammedApiTests` (catalogue, SQL injection, admin guard), `MohammedSecurityTests` (XSS payloads),
`TamjeedCatalogTests` (filters, compare, configurator, loan, savings), `CatalogSeedSqlTests`,
`ZaaidIntegrationTests` / `ZaaidServiceTests` (cart, checkout, reviews, accounts, payment sequence),
`RonakApiTests` (test drives, double booking, event tracking, admin-only reports and dashboard).

**Curl scripts** (need the back end running on a freshly started server, because they book a slot):

```bash
cd backend && ./mvnw spring-boot:run        # terminal 1
bash tests/curl/api-tests.sh                # terminal 2: status codes
bash tests/curl/verify-values.sh            # terminal 2: response values
BASE_URL=https://fritz-ev-api.onrender.com bash tests/curl/api-tests.sh   # against the cloud deployment
```

The scripts print PASS/FAIL per request and exit non-zero if anything fails. Front end check: `cd frontend && npm run build`.

## Repository layout

```
backend/                                  Spring Boot REST API
  src/main/java/ca/yorku/eecs4413/fritzev/
    controller/        M3  REST controllers, one per component. SessionAuth = login/admin guard
      dto/                 request/response records with validation annotations
    service/           M4-M14 business logic, one sub-package per component (interface + Impl)
      account/ catalog/ configurator/ cart/ order/ finance/
      recommendation/ testdrive/ review/ chatbot/ analytics/
    integration/       M15 payment adapter, M16 LLM adapter
    dao/               M17 Data Access Layer (Spring Data JPA repositories)
    domain/            JPA entities + enums (shared domain model)
    exception/         error types + GlobalExceptionHandler (every error -> JSON)
    config/            CORS, BCrypt password encoder, Spring Security (CSRF)
  src/main/resources/
    schema.sql         M18 tables (portable: PostgreSQL + H2)
    data.sql           seed data
    application*.yml   dev (H2) and supabase profiles
    static/            D2 plain-HTML pages (no CSS)
    templates/         D2 Thymeleaf pages (catalogue, compare, configure, loan, savings)
  src/test/java/       JUnit tests
  Dockerfile
frontend/                                 React + Tailwind (D3 UI)
  src/api/             one file per back-end area; all fetch calls go through client.js
  src/pages/           one page per route (stubs show the owner)
  src/components/      layout/, ui/, vehicles/
  src/context/         AuthContext (signed-in user)
  src/hooks/           useApi (loading and error state)
tests/curl/            curl test scripts       tests/postman/  Postman collection
docs/                  deployment guide, AI-use log
render.yaml            Render Blueprint for the API
frontend/vercel.json   Vercel config for the front end (proxies /api to Render)
```

## How to add a feature (everyone)

1. Find your stub. Every unfinished method throws `NotImplementedYetException`, which the API returns as **HTTP 501** with your name in the message. Search the code for `TODO(<your name>)`.
2. Write the logic in `service/<component>/<Name>ServiceImpl.java`. The DAOs you need are already injected.
3. Controllers and DTOs already exist. Only change them if the API contract has to change, and tell the team if you do.
4. Report errors by throwing from `exception/` (`ResourceNotFoundException`, `BadRequestException`, `ConflictException`, `ForbiddenException`, `UnauthorizedException`). Don't build error responses by hand.
5. Never return JPA entities from a controller. Map them to a DTO, because lazy relations break JSON serialisation.
6. Schema changes go in `schema.sql` **and** the entity (Hibernate checks they match on start-up). Seed data goes in `data.sql`.
7. Add your curl checks to `tests/curl/api-tests.sh` and JUnit tests to `backend/src/test/java`.
8. Work on a branch (`feature/<name>-<thing>`) and open a PR. Run `./mvnw test` and `npm run build` before you push.
9. If AI wrote any code, log it in [docs/ai-usage-log.md](docs/ai-usage-log.md). The repository records the written 30% course rule and the separate instructor exception reported by the student, pending authentic evidence.

## Who owns what

| Owner | Back end | Front end |
|---|---|---|
| **Mohammed** | Stack, repo, schema + seed data, DAOs, REST controllers + validation, hot deals, deployment. LLM chatbot in D3 | Hot deals pages, chat widget |
| **Zaaid** | `AccountServiceImpl`, `CartServiceImpl`, `CheckoutServiceImpl`, `MockPaymentGateway`, `ReviewServiceImpl.submitReview` | Login, register, cart, checkout pages, review form, `AuthContext` |
| **Tamjeed** | `ConfiguratorServiceImpl`, `FinanceServiceImpl` (loan + UC-20), `CatalogServiceImpl.compareVehicles`. Recommendations in D3 | Catalogue, details, compare, calculators, recommendations pages |
| **Ronak** | `TestDriveServiceImpl`, `AnalyticsServiceImpl` (reports + dashboard), curl/Postman tests, README test section | Test-drive and admin dashboard pages |

## API overview

| Method | Path | UC | Status |
|---|---|---|---|
| GET | `/api/vehicles?brand&shape&category&minYear&maxYear&noAccidents&sort&dir` | 04, 05 | done |
| GET | `/api/vehicles/{id}` | 06 | done |
| GET | `/api/vehicles/hot-deals?limit` | hot deals | done |
| GET | `/api/vehicles/compare?ids=1,2`, `/brands`, `/shapes` | 07,  filter UI | done |
| GET | `/api/vehicles/{id}/options`, POST `/api/vehicles/{id}/configuration` | 08 | done |
| POST | `/api/calculators/loan` | 09 | done |
| POST | `/api/vehicles/{id}/savings` | 20 | done |
| POST | `/api/recommendations` | 10 | implemented (smart matching on range, seats, budget, shape) |
| GET | `/api/vehicles/{id}/test-drive-slots?type&date`, POST/DELETE `/api/test-drives`, GET `/api/test-drives/mine` | 11 | implemented (cloud creates slots on demand for 14 days) |
| GET / POST / PATCH / DELETE | `/api/cart`, `/api/cart/items/{itemId}` | 12, 13 | implemented |
| POST | `/api/checkout/start`, PUT `/{id}/shipping`, POST `/{id}/place-order` | 14 | implemented |
| GET / POST | `/api/vehicles/{id}/reviews` | 15 | implemented |
| POST | `/api/auth/register`, `/login`, `/logout`, GET `/api/auth/me`, GET `/api/auth/csrf` | 01-03 | implemented |
| POST | `/api/chat` | 16 | implemented (Claude when `ANTHROPIC_API_KEY` is set, offline stub otherwise) |
| POST | `/api/events` | 18 | implemented |
| GET | `/api/admin/reports/sales`, `/usage`, `/api/admin/dashboard` | 17-19 | implemented (admin only) |

Errors always come back as `{"status","error","message","path","fieldErrors"}`.