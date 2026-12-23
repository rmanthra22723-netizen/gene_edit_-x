# Helix — Genomic Intelligence (Supabase + Web + Android Studio)

Helix is powered by a **shared Supabase backend** (`https://qgclpcrjcwzdircjubev.supabase.co`) using **Supabase Auth** and **PostgreSQL + Row Level Security (RLS)** for both the Web Application and Android Studio Project.

```text
mantra (1)/
├── supabase/
│   ├── schema.sql        # Run this in Supabase SQL Editor (tables, triggers, RLS, seed data)
│   └── config.json       # Project ref, URL, and dashboard links
├── web/                  # Helix Web Application (direct Supabase Auth & PostgREST)
│   ├── config.js         # Set SUPABASE_ANON_KEY here (or paste in-app)
│   ├── index.html        # Splash + Auth + Supabase indicator + Config modal + Workspace
│   ├── style.css
│   ├── app.js
│   └── assets/
├── android/              # Android Studio Project (Kotlin + Retrofit -> Supabase REST/Auth)
│   └── app/src/main/java/com/helix/genomics/
│       ├── data/GenomicsAnalyzer.kt
│       ├── data/api/ApiClient.kt, HelixApiService.kt, ApiModels.kt
│       ├── data/prefs/SessionManager.kt
│       └── ui/ (Splash, Auth + SupabaseConfigDialog, Main tabs, Profile)
├── backend/              # Optional legacy local Flask + SQLite backend (kept as fallback)
└── start_all.bat         # Serves web/ on http://localhost:8000 and opens browser
```

---

## 1. Set Up Your Supabase Project (One Time)

1. Open your **Supabase SQL Editor**:
   <https://supabase.com/dashboard/project/qgclpcrjcwzdircjubev/sql>
2. Copy the entire contents of [`supabase/schema.sql`](supabase/schema.sql), paste it into a new query, and click **Run**.
   - Creates `public.profiles`, `public.disorders`, `public.research_notes`, and `public.analyses`.
   - Adds `on_auth_user_created` trigger so every registered user gets a `profiles` row automatically.
   - Enables **Row Level Security (RLS)** so users only see/create/delete their own analyses and profile.
   - Creates `public.get_overview()` RPC helper and seeds the 5 disorders + 3 research notes.
3. Copy your **anon public** (or **`sb_publishable_...`**) key from **Project Settings → API**:
   <https://supabase.com/dashboard/project/qgclpcrjcwzdircjubev/settings/api>
4. *(Optional for password recovery links in Web)* In **Authentication → URL Configuration**, add `http://localhost:8000` to **Redirect URLs**.

> **Security Note:** Only use your public **`anon`** / **`publishable`** key in Web & Android apps. **Never** put your `service_role` / secret key in client code.

---

## 2. Supabase Key Status

Your project URL and public publishable key (`sb_publishable_...`) are already pre-configured in:
- **Web:** [`web/config.js`](web/config.js)
- **Android:** [`android/local.properties`](android/local.properties) (`SUPABASE_URL` and `SUPABASE_ANON_KEY`)
- **Metadata:** [`supabase/config.json`](supabase/config.json)

You can also override them anytime in-app via **Configure key** / **SUPABASE** pill (Web) or **SUPABASE ✓** (Android).

> **Tip for testing signup:** Email confirmation is currently **enabled** on your Supabase project (`mailer_autoconfirm: false`). Either check your email to confirm after registering, or temporarily turn off **Confirm email** under **Authentication → Sign In / Providers → Email** in the Supabase Dashboard.

---

## 3. Run the Apps

### Web Application
Double-click [`start_all.bat`](start_all.bat) (or run `py -m http.server 8000 -d web`) and open <http://localhost:8000>.

### Android Studio Application
Open `C:\Users\dell\Downloads\mantra (1)\android` in **Android Studio**, let Gradle Sync finish, and click **Run** on an emulator or physical phone.

Because both apps talk directly to `https://qgclpcrjcwzdircjubev.supabase.co` over HTTPS, **you do not need to run a local Flask server** — any account created on Web works on Android immediately, and every saved sequence analysis syncs between both!

---

## 4. Supabase Backend Indicators

Both applications clearly indicate the active Supabase backend:
- **Splash Screen:** Shows `Connecting to Supabase (qgclpcrjcwzdircjubev.supabase.co)`.
- **Auth Screen:** Displays the live Supabase status banner (emerald dot = connected, amber = key required, coral = unreachable) with a **Configure key** button.
- **Authenticated Workspace:** Shows the **SUPABASE** pill in the top bar (web), **Supabase connected** status button in the sidebar footer (web), **SUPABASE** eyebrow indicator in the Android app bar, and Supabase project host inside Profile dialogs.

## 5. Automated Testing

The GitHub Actions workflow runs Selenium, Appium, local Flask backend security tests, and k6 load tests. Each suite has at least 300 named test cases. On the workflow run page, download the artifacts named `selenium-results`, `analysis-report-samples`, `appium-results`, `backend-security-results`, and `k6-load-results`. `analysis-report-samples` contains demo Excel and HTML reports created from the app's own export buttons; it does not contain user-submitted sequences.

The backend tests use a temporary local SQLite database. k6 targets only the local test server, and the Android CI build uses a fake, unreachable Supabase URL with no key so the UI tests cannot contact the configured project. See [`tests/README.md`](tests/README.md) for suite details.
