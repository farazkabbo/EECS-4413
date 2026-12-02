# Deliverable 3 report sections

## A. Design rationale and quality attributes

Fritz EV uses a three-tier architecture to keep presentation, business rules, and persistence responsibilities separate. The React single-page application is the presentation tier. It calls the Spring Boot REST API through a shared API client, keeping HTTP, JSON, CSRF, and session handling consistent. Spring MVC controllers validate and translate requests, service interfaces and implementations own use-case logic, and Spring Data JPA DAOs isolate database access. This structure lets the presentation change without embedding business rules in the browser, and lets services be tested independently from the UI.

The backend follows MVC at its web boundary and uses repository/DAO abstractions for persistence. External capabilities are represented by adapters, including the LLM client interface. H2 supplies repeatable local development and test data; the Supabase PostgreSQL profile supports deployment. Parameterized repository queries and JPA Specifications are used for catalogue filtering rather than concatenating user-provided values into SQL.

Key quality attributes:

* **Maintainability:** use-case services, controllers, DAOs, DTOs, and React pages have distinct responsibilities. Interfaces around services and external adapters reduce coupling and make implementations replaceable.
* **Testability:** Spring MockMvc tests cover API validation and use-case behavior; the frontend production build checks that React modules bundle successfully. Local H2 seed data makes backend scenarios repeatable.
* **Security:** passwords are handled by the account subsystem, write requests use CSRF protection, session cookies are used for account state, review submission checks verified ownership, and request validation rejects invalid values. The cloud setup keeps database credentials in deployment environment variables.
* **Reliability:** centralized exception handling produces consistent error responses; inventory, order, booking, and review rules are enforced server-side. The API health endpoint supports deployment checks.
* **Usability:** the React UI exposes catalogue filtering and sorting, vehicle comparisons, calculators, recommendations, reviews, and chat without requiring users to understand backend routes. Calculator results show cost, savings, emissions, and assumptions.
* **Performance and scalability:** stateless catalogue and calculator operations can be scaled at the API tier, while database filtering and sorting are performed server-side. The recommendation endpoint limits result count to avoid returning an unbounded list.

The recommendation score is deterministic and explainable: it combines commute-range fit (40 points), required seating (25), budget fit (25), and preferred body shape (10), then returns the highest-scoring available vehicles with short reasons. Price uses the active deal price when present. Home-charging availability is shown in the explanation, but does not change the score because the vehicle records do not contain charging-access metadata.

## E. Chatbot description

The React chat widget is mounted in the shared application layout and sends a customer's message to Mohammed's `POST /api/chat` endpoint. The backend builds a prompt containing the available-vehicle catalogue summary and the customer's question, then calls the `LlmClient` adapter. The browser displays the response, optional link, loading state, and API errors. Messages are limited to 1,000 characters, and the backend does not claim to make bookings, purchases, or account changes.

**Current integration limitation:** the repository's `StubLlmClient` is active. It returns a fixed "not connected yet" message; there is no hosted LLM provider or model configured. The React widget and API request/response path can be exercised, but conversational catalogue answers require Mohammed to connect a real provider and configure credentials outside source control.

## Repository stub audit

* **Completed in this change:** recommendation scoring and the React recommendations form/results; React chat widget and its catalogue-context API service path; review display/submission on vehicle details; savings and CO₂ results remain connected to the existing UC-20 endpoint.
* **Still scaffolded or deployment-dependent:** `StubLlmClient` must be replaced/configured for real chatbot answers; `TestDrivePage` and `AdminDashboardPage` still use the shared Coming Soon component; vehicle-card image assets are still marked as future work.
* **Live-site verification:** the Render URLs documented in `docs/deployment.md` returned HTTP 404 during this work. Local API checks and builds can be run, but deployed filter/sort checks require the current frontend and API URLs from the project owner.
