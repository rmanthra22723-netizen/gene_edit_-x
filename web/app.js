/* Helix Web Application — integrated directly with Supabase Auth & PostgreSQL REST API. */

const STORAGE_KEYS = {
  SESSION: "helix_supabase_session",
  URL: "helix_supabase_url",
  ANON_KEY: "helix_supabase_anon_key",
};

const DEFAULT_SUPABASE_URL = "https://qgclpcrjcwzdircjubev.supabase.co";

function getSupabaseConfig() {
  const fileCfg = window.HELIX_CONFIG || {};
  const url = (localStorage.getItem(STORAGE_KEYS.URL) || fileCfg.SUPABASE_URL || DEFAULT_SUPABASE_URL)
    .trim()
    .replace(/\/+$/, "");
  const anonKey = (localStorage.getItem(STORAGE_KEYS.ANON_KEY) || fileCfg.SUPABASE_ANON_KEY || "").trim();
  return { url, anonKey };
}

function loadSavedSession() {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.SESSION);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

const state = {
  session: loadSavedSession(), // { access_token, refresh_token, user }
  profile: null,
  disorders: [],
  research: null,
  overview: null,
  lastAnalysis: null,
};

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => toast.classList.add("hidden"), 2900);
}

function computeInitials(name, email) {
  const source = (name || email || "HX").trim();
  const parts = source.split(/\s+/).filter(Boolean);
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  return source.slice(0, 2).toUpperCase();
}

function cleanSequence(sequence) {
  return (sequence || "").replace(/>.*$/gm, "").replace(/[^ATCGatcg]/g, "").toUpperCase();
}

function formatTime(isoString) {
  if (!isoString) return "";
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleString([], {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function downloadTextFile(filename, content, mimeType) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

function getAnalysisExportRows(analysis) {
  return [
    ["Field", "Value"],
    ["Analysis ID", analysis.id ?? ""],
    ["Date", analysis.created_at ?? ""],
    ["Condition", analysis.disorder_name ?? ""],
    ["Gene", analysis.gene ?? ""],
    ["Locus", analysis.locus ?? ""],
    ["Variant class", analysis.variant_class ?? ""],
    ["Mutation", analysis.mutation ?? ""],
    ["Reference precision", analysis.precision ?? ""],
    ["Stability estimate", analysis.stability ?? ""],
    ["Off-target risk", analysis.risk ?? ""],
    ["Status", analysis.status ?? ""],
    ["Variant detected", analysis.is_variant ? "Yes" : "No"],
    ["Reference matched", analysis.is_match ? "Yes" : "No"],
    ["Match start", analysis.match_start ?? ""],
    ["Match end", analysis.match_end ?? ""],
    ["Target condition", analysis.target_condition === "auto" ? "Auto detected" : (analysis.target_condition ?? "")],
    ["Base count", analysis.base_count ?? ""],
    ["Sequence", analysis.sequence ?? ""],
  ];
}

function getAnalysisExportFilename(analysis, extension) {
  const id = String(analysis.id ?? "result").replace(/[^a-z0-9_-]/gi, "-");
  return `helix-analysis-${id}.${extension}`;
}

function downloadAnalysisAsExcel(analysis) {
  const rows = getAnalysisExportRows(analysis);
  const tableRows = rows.map(row =>
    `<tr>${row.map((value, index) =>
      `<${index === 0 ? "th" : "td"}>${escapeHtml(value)}</${index === 0 ? "th" : "td"}>`
    ).join("")}</tr>`
  ).join("");
  const workbook = `<!DOCTYPE html>
<html><head><meta charset="UTF-8"><title>Helix Genomic Analysis</title>
<style>
table { border-collapse: collapse; font-family: Arial, sans-serif; }
th, td { border: 1px solid #aab6c1; padding: 8px; text-align: left; vertical-align: top; }
th { background: #173b4b; color: #ffffff; }
tr:nth-child(even) td { background: #edf5f3; }
</style></head><body>
<h1>Helix Genomic Analysis</h1>
<table>${tableRows}</table>
<p>Educational research interface. Confirm findings with qualified genomic professionals.</p>
</body></html>`;
  downloadTextFile(getAnalysisExportFilename(analysis, "xls"), workbook, "application/vnd.ms-excel;charset=utf-8");
  showToast("Excel report downloaded.");
}

function downloadAnalysisAsHtml(analysis) {
  const rows = getAnalysisExportRows(analysis).slice(1);
  const tableRows = rows.map(([field, value]) =>
    `<tr><th scope="row">${escapeHtml(field)}</th><td>${escapeHtml(value)}</td></tr>`
  ).join("");
  const report = `<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Helix Genomic Analysis - ${escapeHtml(analysis.disorder_name ?? "Result")}</title>
<style>
body { margin: 0; background: #eef3f2; color: #173b4b; font-family: Arial, sans-serif; }
main { max-width: 760px; margin: 32px auto; background: white; border: 1px solid #d7e0df; border-radius: 12px; padding: 28px; }
h1 { margin-top: 0; }
table { width: 100%; border-collapse: collapse; }
th, td { border-bottom: 1px solid #dde7e5; padding: 10px 12px; text-align: left; vertical-align: top; }
th { width: 32%; background: #f4f8f7; }
.disclaimer { margin-top: 24px; color: #617084; font-size: 13px; }
</style></head><body><main>
<h1>Helix Genomic Analysis</h1>
<table>${tableRows}</table>
<p class="disclaimer">Educational research interface. Confirm findings with qualified genomic professionals.</p>
</main></body></html>`;
  downloadTextFile(getAnalysisExportFilename(analysis, "html"), report, "text/html;charset=utf-8");
  showToast("HTML report downloaded.");
}

function validatePassword(password) {
  if (!password || password.length < 8) {
    return "Password must be at least 8 characters long.";
  }
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    return "Password must include at least one letter and one number.";
  }
  return null;
}

/* ---------------- Supabase Status UI ---------------- */

function updateSupabaseIndicators(status, message) {
  const { url } = getSupabaseConfig();
  const host = url.replace(/^https?:\/\//, "");
  const authDot = document.getElementById("authSupabaseDot");
  const sideDot = document.getElementById("sidebarSupabaseDot");
  const topDot = document.getElementById("topbarSupabaseDot");
  const authStatus = document.getElementById("authServerStatus");
  const sideText = document.getElementById("backendStatusText");
  const warning = document.getElementById("keyWarningBanner");

  [authDot, sideDot, topDot].forEach(dot => {
    if (!dot) return;
    dot.classList.remove("online", "error");
    if (status === "online") dot.classList.add("online");
    if (status === "error") dot.classList.add("error");
  });

  if (authStatus) authStatus.textContent = message || host;
  if (sideText) {
    const { anonKey } = getSupabaseConfig();
    sideText.textContent = status === "online"
      ? "Supabase connected"
      : status === "missing_key"
        ? (anonKey ? "Run schema.sql" : "Supabase key needed")
        : "Supabase offline";
  }
  if (warning) {
    warning.classList.toggle("hidden", status !== "missing_key");
    if (status === "missing_key") {
      const { anonKey } = getSupabaseConfig();
      if (anonKey) {
        warning.innerHTML = `<strong>Database Schema Not Initialized</strong>
          <p>Supabase Auth is connected! Run <code>supabase/schema.sql</code> in your <a class="inline-link strong" href="https://supabase.com/dashboard/project/qgclpcrjcwzdircjubev/sql" target="_blank" rel="noreferrer">Supabase SQL Editor</a> to create the tables and seed the variant library.</p>`;
      } else {
        warning.innerHTML = `<strong>Supabase Anon Key Required</strong>
          <p>Paste your project's <code>anon</code> / <code>publishable</code> key to connect to <code>qgclpcrjcwzdircjubev.supabase.co</code>.</p>
          <button class="inline-link strong" type="button" id="openKeyBannerButton">Add Supabase Key →</button>`;
        warning.querySelector("#openKeyBannerButton")?.addEventListener("click", openSupabaseModal);
      }
    }
  }
}

/* ---------------- Supabase HTTP Client ---------------- */

function saveSession(sessionObj) {
  state.session = sessionObj;
  localStorage.setItem(STORAGE_KEYS.SESSION, JSON.stringify(sessionObj));
}

function clearSession() {
  state.session = null;
  state.profile = null;
  state.overview = null;
  state.lastAnalysis = null;
  localStorage.removeItem(STORAGE_KEYS.SESSION);
}

function extractErrorMessage(data, status) {
  if (!data) return `Supabase request failed (${status})`;
  if (typeof data === "string") return data;
  return data.msg || data.error_description || data.message || data.error || `Supabase request failed (${status})`;
}

async function supabaseFetch(path, options = {}, configOverride = null) {
  const cfg = configOverride || getSupabaseConfig();
  if (!cfg.url) {
    throw new Error("Supabase URL is not configured.");
  }
  if (!cfg.anonKey) {
    updateSupabaseIndicators("missing_key", "Anon key required — click Configure");
    throw new Error("Please configure your Supabase anon/publishable key first.");
  }

  const useAuthToken = options.useAuth !== false && state.session?.access_token;
  const headers = {
    apikey: cfg.anonKey,
    Authorization: `Bearer ${useAuthToken ? state.session.access_token : cfg.anonKey}`,
    "Content-Type": "application/json",
    ...(options.headers || {}),
  };

  const response = await fetch(`${cfg.url}${path}`, {
    method: options.method || "GET",
    headers,
    body: options.body,
  });

  let data = null;
  const text = await response.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  // Attempt silent refresh once on expired token
  if (response.status === 401 && useAuthToken && !options._retried && state.session?.refresh_token) {
    const refreshed = await refreshSupabaseSession();
    if (refreshed) {
      return supabaseFetch(path, { ...options, _retried: true }, configOverride);
    }
    clearSession();
    showAuthShell("login");
    showAuthAlert("Your Supabase session expired. Please sign in again.", "error");
    throw new Error("Session expired.");
  }

  if (!response.ok) {
    throw new Error(extractErrorMessage(data, response.status));
  }
  return data;
}

async function refreshSupabaseSession() {
  if (!state.session?.refresh_token) return false;
  try {
    const cfg = getSupabaseConfig();
    const res = await fetch(`${cfg.url}/auth/v1/token?grant_type=refresh_token`, {
      method: "POST",
      headers: {
        apikey: cfg.anonKey,
        Authorization: `Bearer ${cfg.anonKey}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ refresh_token: state.session.refresh_token }),
    });
    if (!res.ok) return false;
    const data = await res.json();
    if (!data?.access_token) return false;
    saveSession({
      access_token: data.access_token,
      refresh_token: data.refresh_token || state.session.refresh_token,
      user: data.user || state.session.user,
    });
    return true;
  } catch {
    return false;
  }
}

async function checkSupabaseConnection(configOverride = null) {
  const cfg = configOverride || getSupabaseConfig();
  if (!cfg.anonKey) {
    updateSupabaseIndicators("missing_key", `${cfg.url.replace(/^https?:\/\//, "")} · key required`);
    return { ok: false, reason: "missing_key" };
  }
  const host = cfg.url.replace(/^https?:\/\//, "");
  try {
    await supabaseFetch("/auth/v1/settings", { useAuth: false }, cfg);
  } catch (err) {
    const msg = err.message || "Connection failed";
    updateSupabaseIndicators("error", msg.slice(0, 52));
    return { ok: false, reason: msg };
  }
  try {
    await supabaseFetch("/rest/v1/disorders?select=id&limit=1", { useAuth: false }, cfg);
    updateSupabaseIndicators("online", `${host} · connected`);
    return { ok: true };
  } catch (err) {
    const msg = err.message || "";
    if (msg.includes("Could not find the table") || msg.includes("PGRST205")) {
      updateSupabaseIndicators("missing_key", `${host} · run supabase/schema.sql`);
      return { ok: false, reason: "Auth connected! Now run supabase/schema.sql in Supabase SQL Editor to create tables." };
    }
    updateSupabaseIndicators("error", msg.slice(0, 52));
    return { ok: false, reason: msg };
  }
}

/* ---------------- Genomics Engine ---------------- */

function analyzeDnaSequence(rawSequence, targetCondition = "auto") {
  const cleaned = cleanSequence(rawSequence);
  let matched = null;

  if (targetCondition && targetCondition !== "auto") {
    matched = state.disorders.find(
      item => item.id === targetCondition && cleaned.includes(item.pattern)
    ) || null;
  }
  if (!matched) {
    matched = state.disorders.find(item => cleaned.includes(item.pattern)) || null;
  }

  if (matched) {
    const matchStart = cleaned.indexOf(matched.pattern);
    return {
      user_id: state.session.user.id,
      disorder_id: matched.id,
      disorder_name: matched.name,
      gene: matched.gene,
      locus: matched.locus,
      variant_class: matched.label,
      pattern: matched.pattern,
      accent: matched.accent,
      tint: matched.tint,
      mutation: matched.mutation,
      precision: matched.precision,
      stability: matched.stability,
      risk: matched.risk,
      status: matched.status,
      is_variant: matched.id !== "healthy",
      is_match: true,
      match_start: matchStart,
      match_end: matchStart + matched.pattern.length,
      target_condition: targetCondition || "auto",
      sequence: cleaned,
      base_count: cleaned.length,
    };
  }

  return {
    user_id: state.session.user.id,
    disorder_id: "unknown",
    disorder_name: "No reference match",
    gene: "Unknown",
    locus: "Unknown",
    variant_class: "Unknown",
    pattern: "",
    accent: "#728095",
    tint: "#edf1f3",
    mutation: "No pathogenic pattern identified",
    precision: "—",
    stability: "—",
    risk: "Unknown",
    status: "No match",
    is_variant: false,
    is_match: false,
    match_start: -1,
    match_end: -1,
    target_condition: targetCondition || "auto",
    sequence: cleaned,
    base_count: cleaned.length,
  };
}

/* ---------------- Auth UI Helpers ---------------- */

function showAuthAlert(message, type = "error") {
  const el = document.getElementById("authAlert");
  el.textContent = message;
  el.className = `auth-alert ${type}`;
}

function clearAuthAlert() {
  const el = document.getElementById("authAlert");
  el.className = "auth-alert hidden";
  el.textContent = "";
}

function showProfileAlert(message, type = "error") {
  const el = document.getElementById("profileAlert");
  el.textContent = message;
  el.className = `auth-alert ${type}`;
}

function clearProfileAlert() {
  const el = document.getElementById("profileAlert");
  el.className = "auth-alert hidden";
  el.textContent = "";
}

function showSupabaseAlert(message, type = "error") {
  const el = document.getElementById("supabaseAlert");
  el.textContent = message;
  el.className = `auth-alert ${type}`;
}

function clearSupabaseAlert() {
  const el = document.getElementById("supabaseAlert");
  el.className = "auth-alert hidden";
  el.textContent = "";
}

function switchAuthForm(mode) {
  clearAuthAlert();
  document.querySelectorAll(".auth-form").forEach(form => form.classList.remove("active"));
  const target = document.getElementById(`${mode}Form`);
  if (target) target.classList.add("active");
}

function showAuthShell(mode = "login") {
  const appShell = document.getElementById("appShell");
  const authShell = document.getElementById("authShell");
  appShell.classList.remove("ready");
  appShell.classList.add("hidden");
  authShell.classList.remove("hidden");
  switchAuthForm(mode);
  checkSupabaseConnection();
}

function showAppShell() {
  const authShell = document.getElementById("authShell");
  const appShell = document.getElementById("appShell");
  authShell.classList.add("hidden");
  appShell.classList.remove("hidden");
  requestAnimationFrame(() => appShell.classList.add("ready"));
}

/* ---------------- Profile & Workspace Rendering ---------------- */

async function loadUserProfile() {
  const user = state.session?.user;
  if (!user) return;
  const meta = user.user_metadata || {};

  try {
    const rows = await supabaseFetch(
      `/rest/v1/profiles?id=eq.${encodeURIComponent(user.id)}&select=*`
    );
    if (Array.isArray(rows) && rows.length > 0) {
      state.profile = rows[0];
    } else {
      state.profile = {
        id: user.id,
        full_name: meta.full_name || user.email?.split("@")[0] || "Helix User",
        email: user.email || "",
        organization: meta.organization || "Genomics lab",
        role: meta.role || "Researcher",
      };
    }
  } catch {
    state.profile = {
      id: user.id,
      full_name: meta.full_name || user.email?.split("@")[0] || "Helix User",
      email: user.email || "",
      organization: meta.organization || "Genomics lab",
      role: meta.role || "Researcher",
    };
  }
  renderUserIdentity();
}

function renderUserIdentity() {
  const p = state.profile;
  if (!p) return;
  const initials = computeInitials(p.full_name, p.email);

  document.getElementById("userAvatar").textContent = initials;
  document.getElementById("userName").textContent = p.full_name;
  document.getElementById("userOrg").textContent = p.organization || "Genomics lab";

  document.getElementById("modalAvatar").textContent = initials;
  document.getElementById("modalUserName").textContent = p.full_name;
  document.getElementById("modalUserEmail").textContent = p.email;
  document.getElementById("profileFullName").value = p.full_name;
  document.getElementById("profileOrg").value = p.organization || "Genomics lab";
  document.getElementById("profileRole").value = p.role || "Researcher";
}

function populateConditionSelectAndChips() {
  const select = document.getElementById("diseaseSelect");
  const previous = select.value || "auto";
  select.innerHTML = `<option value="auto">Auto detect</option>` + state.disorders
    .map(d => `<option value="${escapeHtml(d.id)}">${escapeHtml(d.name)}</option>`)
    .join("");
  if ([...select.options].some(o => o.value === previous)) {
    select.value = previous;
  }

  const exampleRow = document.getElementById("exampleRow");
  const chips = state.disorders.slice(0, 4).map(d => `
    <button type="button" class="example-chip" data-example="${escapeHtml(d.id)}">${escapeHtml(d.name.replace(" variant", ""))}</button>
  `).join("");
  exampleRow.innerHTML = `<span>Try an example</span>${chips}`;
  exampleRow.querySelectorAll(".example-chip").forEach(button => {
    button.addEventListener("click", () => {
      const disorder = state.disorders.find(item => item.id === button.dataset.example);
      if (!disorder) return;
      document.getElementById("sequenceInput").value = disorder.example_sequence;
      document.getElementById("diseaseSelect").value = disorder.id;
      updateCharacterCount();
    });
  });
}

function renderDiseaseGrid() {
  const grid = document.getElementById("diseaseGrid");
  grid.innerHTML = state.disorders.map(item => `
    <article class="disease-card" data-disorder="${escapeHtml(item.id)}" style="--card-accent:${escapeHtml(item.accent)};--card-tint:${escapeHtml(item.tint)}">
      <div class="disease-icon">${escapeHtml(item.icon_letter || item.name.charAt(0))}</div>
      <h3>${escapeHtml(item.name)}</h3>
      <p>${escapeHtml(item.gene)} · ${escapeHtml(item.locus)}<br>${escapeHtml(item.label)}</p>
      <span class="gene-tag">${escapeHtml(item.gene)}</span>
    </article>
  `).join("");

  grid.querySelectorAll(".disease-card").forEach(card => {
    card.addEventListener("click", () => {
      const disorder = state.disorders.find(item => item.id === card.dataset.disorder);
      if (!disorder) return;
      document.getElementById("diseaseSelect").value = disorder.id;
      document.getElementById("sequenceInput").value = disorder.example_sequence;
      updateCharacterCount();
      switchView("analysis");
    });
  });
}

function renderVariantTable(filter = "") {
  const table = document.getElementById("variantTable");
  const query = filter.trim().toLowerCase();
  const filtered = state.disorders.filter(item =>
    `${item.name} ${item.gene} ${item.locus} ${item.label}`.toLowerCase().includes(query)
  );
  if (!filtered.length) {
    table.innerHTML = `<div class="empty-state" style="padding:0 16px;">No variants match "${escapeHtml(filter)}".</div>`;
    return;
  }

  table.innerHTML = `
    <div class="library-row header">
      <span></span><span>Condition</span><span>Gene</span><span>Locus</span><span>Variant class</span><span>Action</span>
    </div>
    ${filtered.map(item => `
      <div class="library-row" style="--row-accent:${escapeHtml(item.accent)};--row-tint:${escapeHtml(item.tint)}">
        <div class="table-icon">${escapeHtml(item.icon_letter || item.name.charAt(0))}</div>
        <div><strong>${escapeHtml(item.name)}</strong><br><small>${escapeHtml(item.pattern.slice(0, 14))}${item.pattern.length > 14 ? "…" : ""}</small></div>
        <span>${escapeHtml(item.gene)}</span>
        <span>${escapeHtml(item.locus)}</span>
        <span>${escapeHtml(item.label)}</span>
        <button class="table-action" type="button" data-table-disorder="${escapeHtml(item.id)}" aria-label="Analyze ${escapeHtml(item.name)}">→</button>
      </div>
    `).join("")}
  `;

  table.querySelectorAll("[data-table-disorder]").forEach(button => {
    button.addEventListener("click", () => {
      const disorder = state.disorders.find(item => item.id === button.dataset.tableDisorder);
      if (!disorder) return;
      document.getElementById("diseaseSelect").value = disorder.id;
      document.getElementById("sequenceInput").value = disorder.example_sequence;
      updateCharacterCount();
      switchView("analysis");
    });
  });
}

function renderResearch() {
  const layout = document.getElementById("researchLayout");
  if (!state.research) return;
  const notesHtml = state.research.notes.map(note => `
    <article class="research-note">
      <span class="note-index">${escapeHtml(note.index_label || note.index)}</span>
      <h3>${escapeHtml(note.title)}</h3>
      <p>${escapeHtml(note.body)}</p>
    </article>
  `).join("");

  layout.innerHTML = `
    <article class="research-feature">
      <p class="card-kicker">CURATED RESEARCH</p>
      <h2>Precision editing,<br>measured responsibly.</h2>
      <p>${escapeHtml(state.research.subtitle)}</p>
    </article>
    ${notesHtml}
  `;
}

function renderOverview() {
  const data = state.overview || {
    total_analyses: 0,
    variants_detected: 0,
    healthy_matches: 0,
    recent_analyses: [],
  };

  document.getElementById("overviewCount").textContent = data.total_analyses;
  document.getElementById("pathogenicCount").textContent = data.variants_detected;
  document.getElementById("healthyCount").textContent = data.healthy_matches;

  const recent = document.getElementById("recentList");
  if (!data.recent_analyses.length) {
    recent.innerHTML = `<div class="empty-state">No analyses yet. Run your first sequence to sync with Supabase.</div>`;
    return;
  }

  recent.innerHTML = data.recent_analyses.map(item => `
    <div class="recent-row">
      <span class="recent-row-icon ${item.is_variant ? "variant" : ""}">${item.is_match ? (item.is_variant ? "!" : "✓") : "?"}</span>
      <div class="recent-row-main" data-open-id="${item.id}">
        <strong>${escapeHtml(item.disorder_name)}</strong><br>
        <small>${escapeHtml(item.gene)} · ${item.base_count} bases</small>
      </div>
      <small>${escapeHtml(item.variant_class)}</small>
      <small>${escapeHtml(formatTime(item.created_at))}</small>
      <span class="recent-status ${item.is_variant ? "variant" : ""}">${escapeHtml(item.status)}</span>
      <button class="row-delete-btn" type="button" data-delete-id="${item.id}" title="Delete analysis" aria-label="Delete analysis">×</button>
    </div>
  `).join("");

  recent.querySelectorAll("[data-open-id]").forEach(el => {
    el.addEventListener("click", () => {
      const id = Number(el.dataset.openId);
      const found = data.recent_analyses.find(item => item.id === id);
      if (found) {
        renderAnalysisResult(found);
        document.getElementById("sequenceInput").value = found.sequence;
        document.getElementById("diseaseSelect").value = found.target_condition || "auto";
        updateCharacterCount();
        switchView("analysis");
      }
    });
  });

  recent.querySelectorAll("[data-delete-id]").forEach(btn => {
    btn.addEventListener("click", async () => {
      const id = Number(btn.dataset.deleteId);
      try {
        await supabaseFetch(`/rest/v1/analyses?id=eq.${id}`, { method: "DELETE" });
        await refreshOverview();
        showToast("Analysis deleted from Supabase.");
      } catch (err) {
        showToast(err.message);
      }
    });
  });
}

function highlightSequence(analysis) {
  const visible = (analysis.sequence || "").slice(0, 260);
  if (!analysis.is_match || analysis.match_start < 0 || analysis.match_end <= analysis.match_start) {
    return [...visible].map(base => `<span class="base-normal">${base}</span>`).join("");
  }

  const start = Math.min(analysis.match_start, visible.length);
  const end = Math.min(analysis.match_end, visible.length);
  const before = [...visible.slice(0, start)].map(base => `<span class="base-normal">${base}</span>`).join("");
  const cls = analysis.disorder_id === "healthy" ? "base-healthy" : "base-mutated";
  const matched = [...visible.slice(start, end)].map(base => `<span class="${cls}">${base}</span>`).join("");
  const after = [...visible.slice(end)].map(base => `<span class="base-normal">${base}</span>`).join("");
  return before + matched + after;
}

function renderAnalysisResult(analysis) {
  state.lastAnalysis = analysis;
  const emptyReport = document.getElementById("emptyReport");
  if (emptyReport) emptyReport.classList.add("hidden");

  document.getElementById("analysisOutput").innerHTML = `
    <div class="result-reveal">
      <div class="result-header">
        <div>
          <p class="card-kicker">ANALYSIS RESULT · SUPABASE #${analysis.id}</p>
          <h2>${escapeHtml(analysis.disorder_name)}</h2>
        </div>
        <span class="result-status ${analysis.is_variant ? "variant" : ""}">${escapeHtml(analysis.status)}</span>
      </div>
      <div class="genomic-facts">
        <div class="fact"><small>Gene locus</small><strong>${escapeHtml(analysis.gene)} · ${escapeHtml(analysis.locus)}</strong></div>
        <div class="fact"><small>Mutation</small><strong>${escapeHtml(analysis.mutation)}</strong></div>
        <div class="fact"><small>Off-target risk</small><strong>${escapeHtml(analysis.risk)}</strong></div>
      </div>
      <div class="sequence-map">
        <div class="sequence-map-title"><strong>Sequence map</strong><span>${analysis.base_count} bases</span></div>
        <div class="base-row">${highlightSequence(analysis)}</div>
      </div>
      <div class="genomic-facts">
        <div class="fact"><small>Reference precision</small><strong>${escapeHtml(analysis.precision)}</strong></div>
        <div class="fact"><small>Stability estimate</small><strong>${escapeHtml(analysis.stability)}</strong></div>
        <div class="fact"><small>Target</small><strong>${analysis.target_condition === "auto" ? "Auto detected" : "Selected condition"}</strong></div>
      </div>
      <div class="result-actions">
        <button type="button" id="copySummaryButton">Synced to Supabase ✓</button>
        <button type="button" id="excelExportButton">Excel (.xls)</button>
        <button type="button" id="htmlExportButton">HTML</button>
      </div>
    </div>
  `;

  document.getElementById("copySummaryButton").addEventListener("click", () => {
    const summary = `${analysis.disorder_name} (${analysis.gene} · ${analysis.locus}) — ${analysis.status}`;
    navigator.clipboard?.writeText(summary).catch(() => {});
    showToast("Result summary copied. Saved in Supabase.");
  });

  document.getElementById("excelExportButton").addEventListener("click", () => downloadAnalysisAsExcel(analysis));
  document.getElementById("htmlExportButton").addEventListener("click", () => downloadAnalysisAsHtml(analysis));
}

function switchView(viewName) {
  document.querySelectorAll(".view").forEach(view => view.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach(button => button.classList.remove("active"));

  const view = document.getElementById(`${viewName}View`);
  if (view) view.classList.add("active");
  const nav = document.querySelector(`.nav-item[data-view="${viewName}"]`);
  if (nav) nav.classList.add("active");

  const titles = {
    overview: ["GENOMIC WORKSPACE · SUPABASE", "Overview"],
    analysis: ["SEQUENCE LAB · SUPABASE", "Sequence analysis"],
    variants: ["REFERENCE DATABASE · SUPABASE", "Variant library"],
    research: ["KNOWLEDGE CENTER · SUPABASE", "Research"],
  };
  document.getElementById("pageEyebrow").textContent = titles[viewName][0];
  document.getElementById("pageTitle").textContent = titles[viewName][1];
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function updateCharacterCount() {
  const count = cleanSequence(document.getElementById("sequenceInput").value).length;
  document.getElementById("characterCount").textContent = `${count} bases`;
}

/* ---------------- Data Loading ---------------- */

async function refreshOverview() {
  const rows = await supabaseFetch("/rest/v1/analyses?select=*&order=created_at.desc,id.desc&limit=100");
  const list = Array.isArray(rows) ? rows : [];
  state.overview = {
    total_analyses: list.length,
    variants_detected: list.filter(a => a.is_match && a.is_variant).length,
    healthy_matches: list.filter(a => a.is_match && a.disorder_id === "healthy").length,
    unmatched_count: list.filter(a => !a.is_match).length,
    recent_analyses: list.slice(0, 6),
  };
  renderOverview();
}

async function loadWorkspaceData() {
  const [disorders, notes] = await Promise.all([
    supabaseFetch("/rest/v1/disorders?select=*&order=sort_order.asc"),
    supabaseFetch("/rest/v1/research_notes?select=*&order=id.asc"),
  ]);
  state.disorders = Array.isArray(disorders) ? disorders : [];
  state.research = {
    headline: "Precision editing, measured responsibly.",
    subtitle: "Review emerging genomic therapies and the evidence questions that remain.",
    notes: Array.isArray(notes) ? notes : [],
  };
  await Promise.all([loadUserProfile(), refreshOverview()]);

  populateConditionSelectAndChips();
  renderDiseaseGrid();
  renderVariantTable(document.getElementById("variantSearch").value || "");
  renderResearch();
  updateSupabaseIndicators("online", `${getSupabaseConfig().url.replace(/^https?:\/\//, "")} · connected`);
}

async function analyzeSequence() {
  const input = document.getElementById("sequenceInput");
  const errEl = document.getElementById("analysisError");
  errEl.classList.add("hidden");

  const sequence = cleanSequence(input.value);
  if (sequence.length < 20) {
    errEl.textContent = "Please enter at least 20 valid DNA bases (A, T, C, G).";
    errEl.classList.remove("hidden");
    input.focus();
    return;
  }

  const button = document.getElementById("analyzeButton");
  button.classList.add("loading");
  button.querySelector("span:nth-child(2)").textContent = "Analyzing & saving…";

  const reportCard = document.getElementById("reportCard");
  reportCard.querySelector(".analysis-loading")?.remove();
  reportCard.insertAdjacentHTML("beforeend", `
    <div class="analysis-loading" aria-live="polite">
      <div class="loading-orbit">
        <div class="loading-strands"><i></i><i></i></div>
      </div>
      <h3>Scanning genomic pattern</h3>
      <p>Saving result directly to Supabase PostgreSQL</p>
      <div class="loading-track"><span></span></div>
    </div>
  `);

  const targetCondition = document.getElementById("diseaseSelect").value;
  try {
    const payload = analyzeDnaSequence(sequence, targetCondition);
    const [insertedRows] = await Promise.all([
      supabaseFetch("/rest/v1/analyses", {
        method: "POST",
        headers: { Prefer: "return=representation" },
        body: JSON.stringify(payload),
      }),
      new Promise(resolve => setTimeout(resolve, 900)),
    ]);

    const saved = Array.isArray(insertedRows) ? insertedRows[0] : insertedRows;
    renderAnalysisResult(saved);
    await refreshOverview();
    showToast("Sequence analyzed & saved to Supabase.");
  } catch (err) {
    errEl.textContent = err.message;
    errEl.classList.remove("hidden");
  } finally {
    reportCard.querySelector(".analysis-loading")?.remove();
    button.classList.remove("loading");
    button.querySelector("span:nth-child(2)").textContent = "Analyze sequence";
  }
}

async function performLogout() {
  try {
    if (state.session?.access_token) {
      await supabaseFetch("/auth/v1/logout", { method: "POST" });
    }
  } catch {
    // Always clear local session even if remote token was already expired.
  }
  closeProfileModal();
  clearSession();
  document.getElementById("analysisOutput").innerHTML = "";
  document.getElementById("emptyReport")?.classList.remove("hidden");
  showAuthShell("login");
  showAuthAlert("You have been signed out from Supabase.", "success");
}

function openProfileModal() {
  clearProfileAlert();
  renderUserIdentity();
  document.getElementById("profileModal").classList.remove("hidden");
}

function closeProfileModal() {
  document.getElementById("profileModal").classList.add("hidden");
}

function openSupabaseModal() {
  clearSupabaseAlert();
  const cfg = getSupabaseConfig();
  document.getElementById("supabaseUrlInput").value = cfg.url;
  document.getElementById("supabaseKeyInput").value = cfg.anonKey;
  document.getElementById("supabaseModal").classList.remove("hidden");
}

function closeSupabaseModal() {
  document.getElementById("supabaseModal").classList.add("hidden");
}

/* ---------------- Recovery Link Detection ---------------- */

function parseRecoveryHash() {
  const hash = window.location.hash || "";
  if (!hash.startsWith("#")) return null;
  const params = new URLSearchParams(hash.slice(1));
  const accessToken = params.get("access_token");
  const refreshToken = params.get("refresh_token");
  const type = params.get("type");
  if (accessToken && type === "recovery") {
    return { access_token: accessToken, refresh_token: refreshToken || "" };
  }
  return null;
}

/* ---------------- Event Listeners ---------------- */

function bindEvents() {
  document.querySelectorAll("[data-auth-switch]").forEach(btn => {
    btn.addEventListener("click", () => switchAuthForm(btn.dataset.authSwitch));
  });

  document.querySelectorAll("[data-toggle-pw]").forEach(btn => {
    btn.addEventListener("click", () => {
      const input = document.getElementById(btn.dataset.togglePw);
      const isPassword = input.type === "password";
      input.type = isPassword ? "text" : "password";
      btn.textContent = isPassword ? "Hide" : "Show";
    });
  });

  // Supabase config modal triggers
  document.getElementById("authConfigButton").addEventListener("click", openSupabaseModal);
  document.getElementById("openKeyBannerButton").addEventListener("click", openSupabaseModal);
  document.getElementById("sidebarSupabaseButton").addEventListener("click", openSupabaseModal);
  document.getElementById("topbarSupabasePill").addEventListener("click", openSupabaseModal);
  document.getElementById("closeSupabaseModal").addEventListener("click", closeSupabaseModal);
  document.getElementById("supabaseModal").addEventListener("click", event => {
    if (event.target.id === "supabaseModal") closeSupabaseModal();
  });

  document.getElementById("supabaseConfigForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearSupabaseAlert();
    const url = document.getElementById("supabaseUrlInput").value.trim().replace(/\/+$/, "");
    const anonKey = document.getElementById("supabaseKeyInput").value.trim();

    if (!url.startsWith("https://") && !url.startsWith("http://")) {
      showSupabaseAlert("Enter a valid Supabase URL starting with https://", "error");
      return;
    }
    if (!anonKey) {
      showSupabaseAlert("Please paste your Supabase anon or publishable key.", "error");
      return;
    }

    const btn = event.target.querySelector(".auth-submit");
    btn.disabled = true;
    btn.textContent = "Testing connection…";
    try {
      const check = await checkSupabaseConnection({ url, anonKey });
      if (!check.ok) {
        showSupabaseAlert(`Connection failed: ${check.reason}`, "error");
        return;
      }
      localStorage.setItem(STORAGE_KEYS.URL, url);
      localStorage.setItem(STORAGE_KEYS.ANON_KEY, anonKey);
      updateSupabaseIndicators("online", `${url.replace(/^https?:\/\//, "")} · connected`);
      showSupabaseAlert("Connected to Supabase successfully!", "success");
      showToast("Supabase backend connected.");
      setTimeout(closeSupabaseModal, 700);
    } finally {
      btn.disabled = false;
      btn.textContent = "Test & save connection";
    }
  });

  document.getElementById("clearSupabaseOverrideBtn").addEventListener("click", () => {
    localStorage.removeItem(STORAGE_KEYS.URL);
    localStorage.removeItem(STORAGE_KEYS.ANON_KEY);
    const cfg = getSupabaseConfig();
    document.getElementById("supabaseUrlInput").value = cfg.url;
    document.getElementById("supabaseKeyInput").value = cfg.anonKey;
    checkSupabaseConnection();
    showSupabaseAlert("Reset to config.js defaults.", "success");
  });

  // Login submit
  document.getElementById("loginForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearAuthAlert();
    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;
    if (!email || !password) {
      showAuthAlert("Please enter both email and password.", "error");
      return;
    }

    const btn = event.target.querySelector(".auth-submit");
    btn.disabled = true;
    try {
      const res = await supabaseFetch("/auth/v1/token?grant_type=password", {
        method: "POST",
        useAuth: false,
        body: JSON.stringify({ email, password }),
      });
      saveSession({
        access_token: res.access_token,
        refresh_token: res.refresh_token,
        user: res.user,
      });
      await loadWorkspaceData();
      showAppShell();
      switchView("overview");
      showToast(`Welcome back, ${state.profile?.full_name || res.user.email}.`);
    } catch (err) {
      showAuthAlert(err.message, "error");
    } finally {
      btn.disabled = false;
    }
  });

  // Register submit
  document.getElementById("registerForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearAuthAlert();
    const fullName = document.getElementById("registerName").value.trim();
    const organization = document.getElementById("registerOrg").value.trim() || "Genomics lab";
    const email = document.getElementById("registerEmail").value.trim();
    const password = document.getElementById("registerPassword").value;
    const confirm = document.getElementById("registerConfirm").value;

    if (fullName.length < 2) {
      showAuthAlert("Please enter your full name.", "error");
      return;
    }
    const pwErr = validatePassword(password);
    if (pwErr) {
      showAuthAlert(pwErr, "error");
      return;
    }
    if (password !== confirm) {
      showAuthAlert("Passwords do not match.", "error");
      return;
    }

    const btn = event.target.querySelector(".auth-submit");
    btn.disabled = true;
    try {
      const res = await supabaseFetch("/auth/v1/signup", {
        method: "POST",
        useAuth: false,
        body: JSON.stringify({
          email,
          password,
          data: { full_name: fullName, organization, role: "Researcher" },
        }),
      });
      if (res.access_token && res.user) {
        saveSession({
          access_token: res.access_token,
          refresh_token: res.refresh_token,
          user: res.user,
        });
        await loadWorkspaceData();
        showAppShell();
        switchView("overview");
        showToast("Account created & signed in via Supabase.");
      } else {
        switchAuthForm("login");
        document.getElementById("loginEmail").value = email;
        showAuthAlert(
          "Account created! Check your email to confirm your address before signing in.",
          "success"
        );
      }
    } catch (err) {
      showAuthAlert(err.message, "error");
    } finally {
      btn.disabled = false;
    }
  });

  // Forgot password submit
  document.getElementById("forgotForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearAuthAlert();
    const email = document.getElementById("forgotEmail").value.trim();
    if (!email) {
      showAuthAlert("Please enter your account email.", "error");
      return;
    }

    const btn = event.target.querySelector(".auth-submit");
    btn.disabled = true;
    try {
      await supabaseFetch("/auth/v1/recover", {
        method: "POST",
        useAuth: false,
        body: JSON.stringify({ email }),
      });
      showAuthAlert(
        "If an account exists for that email, Supabase sent a password recovery link. Open the link to set a new password.",
        "success"
      );
    } catch (err) {
      showAuthAlert(err.message, "error");
    } finally {
      btn.disabled = false;
    }
  });

  // Complete password recovery submit
  document.getElementById("resetForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearAuthAlert();
    const newPassword = document.getElementById("resetPassword").value;
    const confirm = document.getElementById("resetConfirm").value;
    const pwErr = validatePassword(newPassword);
    if (pwErr) {
      showAuthAlert(pwErr, "error");
      return;
    }
    if (newPassword !== confirm) {
      showAuthAlert("Passwords do not match.", "error");
      return;
    }

    const btn = event.target.querySelector(".auth-submit");
    btn.disabled = true;
    try {
      await supabaseFetch("/auth/v1/user", {
        method: "PUT",
        body: JSON.stringify({ password: newPassword }),
      });
      history.replaceState(null, "", window.location.pathname + window.location.search);
      switchAuthForm("login");
      showAuthAlert("Password updated successfully! Please sign in with your new password.", "success");
    } catch (err) {
      showAuthAlert(err.message, "error");
    } finally {
      btn.disabled = false;
    }
  });

  // Main navigation & actions
  document.querySelectorAll(".nav-item").forEach(button => {
    button.addEventListener("click", () => switchView(button.dataset.view));
  });
  document.querySelectorAll("[data-view-link]").forEach(button => {
    button.addEventListener("click", () => switchView(button.dataset.viewLink));
  });
  document.querySelectorAll("[data-open-analysis]").forEach(button => {
    button.addEventListener("click", () => switchView("analysis"));
  });
  document.getElementById("newAnalysisButton").addEventListener("click", () => switchView("analysis"));
  document.getElementById("analyzeButton").addEventListener("click", analyzeSequence);
  document.getElementById("sequenceInput").addEventListener("input", updateCharacterCount);
  document.getElementById("clearButton").addEventListener("click", () => {
    document.getElementById("sequenceInput").value = "";
    document.getElementById("diseaseSelect").value = "auto";
    document.getElementById("analysisError").classList.add("hidden");
    updateCharacterCount();
    document.getElementById("sequenceInput").focus();
  });
  document.getElementById("variantSearch").addEventListener("input", event => renderVariantTable(event.target.value));
  document.getElementById("themeButton").addEventListener("click", () => document.body.classList.toggle("light-theme"));
  document.getElementById("syncButton").addEventListener("click", async () => {
    try {
      await loadWorkspaceData();
      showToast("Synced with Supabase backend.");
    } catch (err) {
      showToast(err.message);
    }
  });

  // Logout triggers
  document.getElementById("sidebarLogoutButton").addEventListener("click", performLogout);
  document.getElementById("topLogoutButton").addEventListener("click", performLogout);
  document.getElementById("modalLogoutButton").addEventListener("click", performLogout);

  // Profile modal
  document.getElementById("profileButton").addEventListener("click", openProfileModal);
  document.getElementById("closeProfileModal").addEventListener("click", closeProfileModal);
  document.getElementById("profileModal").addEventListener("click", event => {
    if (event.target.id === "profileModal") closeProfileModal();
  });

  document.getElementById("profileForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearProfileAlert();
    const userId = state.session?.user?.id;
    const fullName = document.getElementById("profileFullName").value.trim();
    const organization = document.getElementById("profileOrg").value.trim() || "Genomics lab";
    const role = document.getElementById("profileRole").value.trim() || "Researcher";

    try {
      const updated = await supabaseFetch(`/rest/v1/profiles`, {
        method: "POST",
        headers: { Prefer: "resolution=merge-duplicates,return=representation" },
        body: JSON.stringify({
          id: userId,
          email: state.session?.user?.email || "",
          full_name: fullName,
          organization,
          role,
        }),
      });
      state.profile = Array.isArray(updated) ? updated[0] : updated;
      renderUserIdentity();
      showProfileAlert("Profile saved to Supabase.", "success");
    } catch (err) {
      showProfileAlert(err.message, "error");
    }
  });

  document.getElementById("changePwForm").addEventListener("submit", async event => {
    event.preventDefault();
    clearProfileAlert();
    const newPassword = document.getElementById("newPwInput").value;
    const pwErr = validatePassword(newPassword);
    if (pwErr) {
      showProfileAlert(pwErr, "error");
      return;
    }
    try {
      await supabaseFetch("/auth/v1/user", {
        method: "PUT",
        body: JSON.stringify({ password: newPassword }),
      });
      document.getElementById("newPwInput").value = "";
      showProfileAlert("Password updated in Supabase Auth.", "success");
    } catch (err) {
      showProfileAlert(err.message, "error");
    }
  });
}

/* ---------------- Boot / Splash Flow ---------------- */

async function bootstrapApp() {
  bindEvents();
  const loader = document.getElementById("pageLoader");
  const loaderStatus = document.getElementById("loaderStatus");
  const minDelay = new Promise(resolve => setTimeout(resolve, 900));

  try {
    const recovery = parseRecoveryHash();
    if (recovery) {
      saveSession({ access_token: recovery.access_token, refresh_token: recovery.refresh_token, user: null });
      const user = await supabaseFetch("/auth/v1/user");
      saveSession({ access_token: recovery.access_token, refresh_token: recovery.refresh_token, user });
      await minDelay;
      showAuthShell("reset");
      return;
    }

    const cfg = getSupabaseConfig();
    if (!cfg.anonKey) {
      await minDelay;
      showAuthShell("login");
      return;
    }

    if (state.session?.access_token) {
      loaderStatus.textContent = "Verifying Supabase session…";
      const user = await supabaseFetch("/auth/v1/user");
      saveSession({ ...state.session, user });
      loaderStatus.textContent = "Loading workspace from Supabase…";
      await loadWorkspaceData();
      await minDelay;
      showAppShell();
      switchView("overview");
    } else {
      await minDelay;
      showAuthShell("login");
    }
  } catch {
    clearSession();
    await minDelay;
    showAuthShell("login");
  } finally {
    loader.classList.add("done");
    document.body.classList.remove("loading-app");
  }
}

window.addEventListener("load", bootstrapApp);
