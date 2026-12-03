# Cloud deployment (Vercel + Render + Supabase)

```
Browser --HTTPS--> Vercel (React front end, frontend/)
                     |  /api/** is proxied (rewrite in frontend/vercel.json)
                     v
                   Render web service (Docker, Spring Boot, backend/) --JDBC/TLS--> Supabase PostgreSQL
```

The browser only talks to the Vercel domain, so the session and CSRF cookies are first-party and login works in every browser.

## 1. Database: Supabase

1. Open the project: https://supabase.com/dashboard/project/krzzrvhuwbqxrntbluhu (`fritz-ev`).
2. **New database only** - **SQL Editor**: run `backend/src/main/resources/schema.sql`, then `data.sql`.
   This drops and recreates every table, so on a database that already has data run it only to reset the demo data.
   Later schema changes are Flyway migrations (`backend/src/main/resources/db/migration`); the API applies them on start-up.
3. **Connect > JDBC > Session pooler** (IPv4; the direct connection is IPv6-only and Render cannot reach it):
   * `SUPABASE_DB_URL` = `jdbc:postgresql://aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require`
   * `SUPABASE_DB_USER` = `postgres.krzzrvhuwbqxrntbluhu`
   * `SUPABASE_DB_PASSWORD` = the database password

Never commit these values. `backend/.env.example` is the template.

## 2. API: Render

1. render.com > **New > Blueprint** > repo `farazkabbo/EECS-4413`, branch `main`. `render.yaml` creates `fritz-ev-api`.
2. Fill the secrets: the three `SUPABASE_DB_*` values, `CORS_ALLOWED_ORIGINS` = your Vercel URL (set a guess now, fix it in step 4),
   and `ANTHROPIC_API_KEY` (a Claude API key from https://console.anthropic.com, for the chatbot; leave it empty to use the offline stub).
   The other settings (`TZ`, `PAYMENT_PROVIDER=mock`, `CHECKOUT_ENABLED`, `TEST_DRIVE_ON_DEMAND_DAYS`) come from `render.yaml`.
   For a service created before these were added, add `ANTHROPIC_API_KEY` by hand in **fritz-ev-api > Environment**.
3. Wait until it is **Live**, then copy its URL and check `https://<api>/actuator/health` returns `UP`.

## 3. Front end: Vercel

1. Put the real Render API URL in `frontend/vercel.json` (the `/api/:path*` destination), commit and merge to `main`.
2. vercel.com > **Add New > Project** > import `farazkabbo/EECS-4413`.
3. **Root Directory** = `frontend`. Framework preset **Vite** (build `npm run build`, output `dist`). Node.js version 22 (Project Settings > Build and Deployment).
4. Do **not** set `VITE_API_BASE_URL`: the front end calls `/api/...` on its own domain and Vercel forwards it.
5. Deploy and copy the production URL (e.g. `https://fritz-ev.vercel.app`).

## 4. Connect them

On Render, set `CORS_ALLOWED_ORIGINS` to the exact Vercel production URL (`https://`, no trailing `/`). The API redeploys.
Browsers still send an `Origin` header through the proxy, and the API rejects origins it does not know (403).
Use the production URL for the demo: preview URLs (`...-git-branch-...vercel.app`) are different origins.

## 5. Check

* `https://<vercel-url>/` loads, sign in as `alice` / `Password123!`, add to cart, check out, book a test drive.
* `BASE_URL=https://<api> bash tests/curl/api-tests.sh` (run against freshly seeded data).

Notes:
* Checkout uses the mock payment gateway: attempts 1 and 2 are approved, every third is declined. To make the next
  checkout approved, run `UPDATE payment_attempt_counter SET attempts = 0 WHERE id = 1;` in the Supabase SQL Editor.
* Test-drive slots for the next 14 days are created the first time a customer opens a day, so booking never runs empty.
* Render's free tier sleeps after ~15 minutes idle; the first request then takes 30-60 s. Open the site before a demo.
* Pushing to `main` redeploys both Vercel and Render automatically.

## Run the container locally (optional)

```bash
cd backend
docker build -t fritz-ev-api .
docker run -p 8080:8080 fritz-ev-api                  # H2 demo data
docker run -p 8080:8080 --env-file .env fritz-ev-api  # Supabase
```
