import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
import {
  getAuth,
  signInWithEmailAndPassword,
  GoogleAuthProvider,
  signInWithPopup,
  sendPasswordResetEmail,
  updatePassword,
  EmailAuthProvider,
  reauthenticateWithCredential,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
import {
  getFirestore,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  query,
  orderBy,
  limit,
  serverTimestamp,
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";

const DATABASE_ID = "ai-studio-android-mrcalcul-07dcf646-1531-4bda-b742-e738103c46a3";
const ADMIN_EMAIL = "rakibul866988747@gmail.com";
const CONFIG_STORAGE_KEY = "mr_calc_admin_fb_web_cfg";
const RATE_LIMIT_KEY = "mr_calc_admin_login_rl";
const THEME_KEY = "mr_calc_admin_theme";
const IDLE_TIMEOUT_MS = 30 * 60 * 1000;
const MAX_FREE_ATTEMPTS = 5;

const SECTIONS = [
  { id: "overview", label: "Dashboard Overview", icon: "◈" },
  { id: "app_info", label: "App Information", icon: "ℹ" },
  { id: "branding", label: "App Branding", icon: "✦" },
  { id: "versions", label: "Version Management", icon: "▲" },
  { id: "release_notes", label: "Release Notes", icon: "≡" },
  { id: "features", label: "Feature Management", icon: "⊞" },
  { id: "privacy", label: "Privacy Policy Editor", icon: "⛨" },
  { id: "terms", label: "Terms & Conditions", icon: "§" },
  { id: "licenses", label: "Open Source Licenses", icon: "⚖" },
  { id: "contact", label: "Contact Information", icon: "✉" },
  { id: "announcements", label: "Update Announcements", icon: "◎" },
  { id: "maintenance", label: "Maintenance Mode", icon: "⚠" },
  { id: "links_releases", label: "Links & Releases", icon: "↗" },
  { id: "feedback_inbox", label: "Feedback Inbox", icon: "✉" },
  { id: "db_mgmt", label: "Database Management", icon: "▤" },
  { id: "config_mgmt", label: "Config Management", icon: "⟲" },
  { id: "security", label: "Admin Security", icon: "⚿" },
  { id: "logs", label: "Activity Logs", icon: "≡" },
];

const FEATURE_META = [
  { key: "scientificEnabled", title: "Scientific Calculator", desc: "Show Scientific & Math Lab tab in Android app." },
  { key: "converterEnabled", title: "Unit & Currency Converter", desc: "Show 14-category Converter tab." },
  { key: "toolsEnabled", title: "Special Tools", desc: "Show Loan, GST, BMI, Age & Date tools tab." },
  { key: "historyEnabled", title: "Calculation History", desc: "Allow history shortcut and listing." },
  { key: "vaultEnabled", title: "File Vault Entry", desc: "Toggle Hub shortcut visibility (encrypted files remain untouched)." },
  { key: "liquidGlassControlEnabled", title: "Liquid Glass Toggle", desc: "Show Liquid Glass ON/OFF control in UI." },
  { key: "themeOptionsEnabled", title: "Theme Selector", desc: "Show Light / Dark / System selector in Settings." },
];

const URL_FIELDS = [
  "websiteUrl",
  "sourceCodeUrl",
  "githubRepoUrl",
  "githubReleasesUrl",
  "telegramSupportUrl",
  "telegramChannelUrl",
  "whatsappChannelUrl",
  "youtubeUrl",
  "bugReportUrl",
  "askQuestionUrl",
  "privacyPolicyUrl",
  "universalApkUrl",
  "arm64ApkUrl",
  "arm32ApkUrl",
  "x86_64ApkUrl",
  "x86ApkUrl",
  "sourceZipUrl",
  "updateApiUrl",
];

const DEFAULT_CONFIG = {
  configVersion: 1,
  displayAppName: "CalcX Pro",
  appDescription:
    "CalcX Pro (MR Calculator) V3 combines a BigDecimal calculator, scientific math lab with graph plotting, 14-category unit and live currency converter, 11 everyday tools, multilingual RTL support, customizable navigation, Download Center, optional feedback forms, and an AES-256-GCM encrypted local file vault.",
  developerName: "MR Calculator Team",
  developerInfo:
    "Independent Android engineering focused on precision math tools, clean design, and on-device privacy.",
  contactEmail: "support@mrcalculator.app",
  websiteUrl: "",
  aboutContent: "Built with Kotlin, Jetpack Compose, Room, DataStore, and Android Keystore.",
  supportInfo: "Use Ask a Question or Bug Report inside the app, or email support.",
  copyrightText: "© 2026 CalcX Pro / MR Calculator. All rights reserved.",
  brandingTagline: "Precision in Liquid Glass",
  latestVersionName: "3.0",
  latestVersionCode: 3,
  minSupportedVersion: "1.0",
  releaseDate: "December 2026",
  releaseNotes:
    "V3.0: CalcX Pro branding, customizable Navigation Bar (Bottom, Drawer, Floating), 5-language support with RTL (Arabic & Urdu), Download Center with GitHub Release checking, Ask a Question & Bug Report inbox, and Web Admin V3.",
  privacyPolicyVersion: "3.0",
  privacyPolicyUpdated: "December 25, 2026",
  privacyPolicyIntro:
    "CalcX Pro (MR Calculator) is built to keep your calculations, settings, and encrypted vault files on your device.",
  privacyDataNote:
    "Vault files and calculation history stay strictly on-device. Optional questions or bug reports are uploaded to Firestore only when you explicitly consent and submit them.",
  termsSummary:
    "By using CalcX Pro (MR Calculator), you agree that calculations and financial estimates are provided as informational tools and that you are solely responsible for safeguarding your File Vault password and recovery code.",
  announcementTitle: "",
  announcementMessage: "",
  announcementActive: false,
  maintenanceMode: false,
  maintenanceTitle: "Scheduled Maintenance",
  maintenanceMessage:
    "Online sync services are temporarily undergoing maintenance. Offline calculations and your encrypted File Vault remain fully available.",
  defaultThemeMode: "LIGHT",
  scientificEnabled: true,
  converterEnabled: true,
  toolsEnabled: true,
  historyEnabled: true,
  vaultEnabled: true,
  liquidGlassControlEnabled: true,
  themeOptionsEnabled: true,
  sourceCodeUrl: "",
  githubRepoUrl: "",
  githubReleasesUrl: "",
  telegramSupportUrl: "",
  telegramChannelUrl: "",
  whatsappChannelUrl: "",
  youtubeUrl: "",
  bugReportUrl: "",
  askQuestionUrl: "",
  privacyPolicyUrl: "",
  universalApkUrl: "",
  arm64ApkUrl: "",
  arm32ApkUrl: "",
  x86_64ApkUrl: "",
  x86ApkUrl: "",
  sourceZipUrl: "",
  releaseSha256: "",
  releaseFileSize: "",
  updateApiUrl: "",
  updatedBy: ADMIN_EMAIL,
};

let fbApp = null;
let auth = null;
let db = null;
let currentUser = null;
let activeSection = "overview";
let currentConfig = { ...DEFAULT_CONFIG };
let hasExistingRemoteDoc = false;
let isDirty = false;
let licensesCache = [];
let logsCache = [];
let historyCache = [];
let feedbackCache = [];
let idleTimer = null;

// ---- Helpers ----
const $ = (id) => document.getElementById(id);

function showToast(msg, duration = 3500) {
  const el = $("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), duration);
}

function setBanner(id, message) {
  const el = $(id);
  if (!message) {
    el.classList.add("hidden");
    el.textContent = "";
    return;
  }
  el.textContent = message;
  el.classList.remove("hidden");
}

function safeHref(raw) {
  const v = String(raw || "").trim();
  if (!v) return "";
  try {
    const parsed = new URL(v);
    return parsed.protocol === "https:" ? parsed.toString() : "";
  } catch {
    return "";
  }
}

function formatTs(ts) {
  if (!ts) return "—";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    return Number.isNaN(d.getTime()) ? "—" : d.toLocaleString();
  } catch {
    return "—";
  }
}

function safeId(prefix) {
  const rand = Math.random().toString(36).slice(2, 10);
  return `${prefix}_${Date.now()}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, "");
}

function el(tag, attrs = {}, text = null) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k === "className") node.className = v;
    else if (k === "onClick") node.addEventListener("click", v);
    else node.setAttribute(k, String(v));
  }
  if (text !== null) node.textContent = text;
  return node;
}

// ---- Theme ----
function applyTheme(mode) {
  document.documentElement.setAttribute("data-theme", mode);
  localStorage.setItem(THEME_KEY, mode);
  const icon = mode === "dark" ? "☀" : "☾";
  $("themeToggleBtn").textContent = icon;
  $("authThemeBtn").textContent = icon;
}

function toggleTheme() {
  const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
  applyTheme(next);
}

// ---- Login Rate Limiting (Client-side Defense in Depth alongside Firebase Auth Throttling) ----
function readRateState() {
  try {
    return JSON.parse(localStorage.getItem(RATE_LIMIT_KEY) || '{"fails":0,"until":0}');
  } catch {
    return { fails: 0, until: 0 };
  }
}

function writeRateState(fails, until) {
  localStorage.setItem(RATE_LIMIT_KEY, JSON.stringify({ fails, until }));
}

function checkRateLimit() {
  const state = readRateState();
  const remaining = Math.ceil((state.until - Date.now()) / 1000);
  return remaining > 0 ? remaining : 0;
}

function recordLoginFailure() {
  const state = readRateState();
  const fails = state.fails + 1;
  let until = 0;
  if (fails >= MAX_FREE_ATTEMPTS) {
    const secs = Math.min(30 * Math.pow(2, fails - MAX_FREE_ATTEMPTS), 600);
    until = Date.now() + secs * 1000;
  }
  writeRateState(fails, until);
  return { fails, lockSecs: until ? Math.ceil((until - Date.now()) / 1000) : 0 };
}

// ---- Idle Session Timeout ----
function resetIdleTimer() {
  clearTimeout(idleTimer);
  if (!currentUser) return;
  idleTimer = setTimeout(async () => {
    if (auth && currentUser) {
      await logActivity("SESSION_TIMEOUT", "Auto-logout after 30 minutes idle");
      await signOut(auth);
      setBanner("authNotice", "Signed out automatically after 30 minutes of inactivity.");
    }
  }, IDLE_TIMEOUT_MS);
}

["click", "keydown", "mousemove", "touchstart"].forEach((evt) =>
  window.addEventListener(evt, resetIdleTimer, { passive: true })
);

// ---- Firebase Initialization ----
async function loadFirebaseWebConfig() {
  // 1. Firebase Hosting auto-config endpoint
  try {
    const res = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (res.ok) {
      const hostingCfg = await res.json();
      if (hostingCfg && hostingCfg.apiKey && hostingCfg.projectId) {
        return hostingCfg;
      }
    }
  } catch {
    // Not on Firebase Hosting; fall back to locally supplied web config
  }

  // 2. Saved public Firebase Web App config from Setup modal
  try {
    const raw = localStorage.getItem(CONFIG_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && parsed.apiKey && parsed.projectId && parsed.appId) {
        return parsed;
      }
    }
  } catch {
    // Ignore invalid JSON
  }
  return null;
}

async function initFirebase(explicitConfig = null) {
  const cfg = explicitConfig || (await loadFirebaseWebConfig());
  if (!cfg) {
    setBanner(
      "authNotice",
      "Firebase Hosting config not detected. Click 'Firebase Connection' below to enter your public Firebase Web App config."
    );
    return false;
  }
  try {
    fbApp = initializeApp(cfg, `mr-admin-${Date.now()}`);
    auth = getAuth(fbApp);
    db = getFirestore(fbApp, DATABASE_ID);
    onAuthStateChanged(auth, handleAuthChange);
    setBanner("authError", "");
    return true;
  } catch (err) {
    setBanner("authError", `Firebase initialization error: ${err.message || err}`);
    return false;
  }
}

async function verifyAdminAuthorization(user) {
  if (!user) return false;
  const emailMatch =
    (user.email || "").toLowerCase() === ADMIN_EMAIL.toLowerCase() && user.emailVerified === true;
  if (emailMatch) return true;
  try {
    const rec = await getDoc(doc(db, "admins", user.uid));
    return rec.exists() && rec.data().enabled === true;
  } catch {
    return false;
  }
}

async function handleAuthChange(user) {
  setBanner("authError", "");
  setBanner("authSuccess", "");
  if (!user) {
    currentUser = null;
    clearTimeout(idleTimer);
    $("authView").classList.remove("hidden");
    $("dashboardView").classList.add("hidden");
    return;
  }

  const allowed = await verifyAdminAuthorization(user);
  if (!allowed) {
    await signOut(auth);
    setBanner(
      "authError",
      "Access denied. Only the verified administrator account can access this dashboard. (Ensure your email is verified in Firebase Auth.)"
    );
    return;
  }

  currentUser = user;
  writeRateState(0, 0);
  resetIdleTimer();
  $("sidebarAdminEmail").textContent = user.email || user.uid;
  $("authView").classList.add("hidden");
  $("dashboardView").classList.remove("hidden");
  await refreshAllData();
}

// ---- Navigation ----
function renderNav() {
  const nav = $("navList");
  nav.textContent = "";
  SECTIONS.forEach((s) => {
    const btn = el("button", {
      type: "button",
      className: `nav-item${activeSection === s.id ? " active" : ""}`,
      onClick: () => selectSection(s.id),
    });
    btn.appendChild(el("span", {}, s.icon));
    btn.appendChild(el("span", {}, s.label));
    nav.appendChild(btn);
  });
}

function selectSection(id) {
  activeSection = id;
  const meta = SECTIONS.find((s) => s.id === id);
  $("pageTitle").textContent = meta ? meta.label : "Dashboard";
  document.querySelectorAll("[data-section]").forEach((sec) => {
    sec.classList.toggle("hidden", sec.getAttribute("data-section") !== id);
  });
  renderNav();
  $("sidebar").classList.remove("open");
  $("sidebarBackdrop").classList.remove("open");
  if (id === "overview") renderOverview();
  if (id === "security") renderSecuritySummary();
  if (id === "feedback_inbox") renderFeedbackTable();
  if (id === "db_mgmt") renderDbInspector();
}

// ---- Form Binding ----
const TEXT_FIELDS = [
  "appDescription",
  "developerName",
  "copyrightText",
  "developerInfo",
  "aboutContent",
  "displayAppName",
  "brandingTagline",
  "defaultThemeMode",
  "latestVersionName",
  "minSupportedVersion",
  "releaseDate",
  "releaseNotes",
  "privacyPolicyVersion",
  "privacyPolicyUpdated",
  "privacyPolicyIntro",
  "privacyDataNote",
  "termsSummary",
  "contactEmail",
  "websiteUrl",
  "supportInfo",
  "announcementTitle",
  "announcementMessage",
  "maintenanceTitle",
  "maintenanceMessage",
  "sourceCodeUrl",
  "githubRepoUrl",
  "githubReleasesUrl",
  "telegramSupportUrl",
  "telegramChannelUrl",
  "whatsappChannelUrl",
  "youtubeUrl",
  "bugReportUrl",
  "askQuestionUrl",
  "privacyPolicyUrl",
  "universalApkUrl",
  "arm64ApkUrl",
  "arm32ApkUrl",
  "x86_64ApkUrl",
  "x86ApkUrl",
  "sourceZipUrl",
  "releaseSha256",
  "releaseFileSize",
  "updateApiUrl",
];

function populateFormFromConfig(cfg) {
  TEXT_FIELDS.forEach((key) => {
    const node = $(`f_${key}`);
    if (node) node.value = cfg[key] ?? "";
  });
  $("f_latestVersionCode").value = cfg.latestVersionCode ?? 3;
  $("f_announcementActive").checked = Boolean(cfg.announcementActive);
  $("f_maintenanceMode").checked = Boolean(cfg.maintenanceMode);

  // Feature switches
  const container = $("featureSwitches");
  container.textContent = "";
  FEATURE_META.forEach((feat) => {
    const row = el("div", { className: "switch-row" });
    const info = el("div");
    info.appendChild(el("strong", {}, feat.title));
    info.appendChild(el("span", {}, feat.desc));
    const sw = el("label", { className: "switch" });
    const input = el("input", { type: "checkbox", id: `feat_${feat.key}` });
    input.checked = Boolean(cfg[feat.key]);
    input.addEventListener("change", () => markDirty());
    sw.appendChild(input);
    sw.appendChild(el("span", { className: "slider" }));
    row.appendChild(info);
    row.appendChild(sw);
    container.appendChild(row);
  });

  $("previewBrandName").textContent = cfg.displayAppName || "MR Calculator";
  $("previewBrandTagline").textContent = cfg.brandingTagline || "";
  $("versionBadge").textContent = `Config v${cfg.configVersion || 1}`;
  setDirty(false);
}

function collectConfigFromForm() {
  const out = { ...currentConfig };
  TEXT_FIELDS.forEach((key) => {
    const node = $(`f_${key}`);
    if (node) out[key] = node.value.trim();
  });
  out.latestVersionCode = Math.max(1, parseInt($("f_latestVersionCode").value, 10) || 1);
  out.announcementActive = $("f_announcementActive").checked;
  out.maintenanceMode = $("f_maintenanceMode").checked;
  FEATURE_META.forEach((feat) => {
    const node = $(`feat_${feat.key}`);
    if (node) out[feat.key] = node.checked;
  });
  return out;
}

function setDirty(dirty) {
  isDirty = dirty;
  $("dirtyBanner").classList.toggle("hidden", !dirty);
  const badge = $("statusBadge");
  if (dirty) {
    badge.className = "badge badge-orange";
    badge.textContent = "Unsaved edits";
  } else {
    badge.className = "badge badge-green";
    badge.textContent = hasExistingRemoteDoc ? "Synced" : "Draft (not published yet)";
  }
}

function markDirty() {
  setDirty(true);
  $("previewBrandName").textContent = $("f_displayAppName").value || "CalcX Pro";
  $("previewBrandTagline").textContent = $("f_brandingTagline").value || "";
}

// ---- Render Views ----
function renderOverview() {
  const cfg = isDirty ? collectConfigFromForm() : currentConfig;
  const activeModules = FEATURE_META.filter((f) => cfg[f.key]).length;
  $("statConfigVer").textContent = `v${cfg.configVersion || 1}`;
  $("statAppVer").textContent = `${cfg.latestVersionName || "2.0"} (${cfg.latestVersionCode || 2})`;
  $("statActiveModules").textContent = `${activeModules}/${FEATURE_META.length}`;
  $("statLicensesCount").textContent = String(licensesCache.length);

  const summary = $("overviewSummary");
  summary.textContent = "";
  const rows = [
    ["Database ID", DATABASE_ID],
    ["Admin Account", currentUser?.email || ADMIN_EMAIL],
    ["Maintenance Mode", cfg.maintenanceMode ? "ACTIVE (Banner shown)" : "OFF"],
    ["Update Announcement", cfg.announcementActive ? `ACTIVE: ${cfg.announcementTitle || "Untitled"}` : "OFF"],
    ["Privacy Policy Version", `v${cfg.privacyPolicyVersion || "2.0"}`],
    ["Last Published", formatTs(currentConfig.updatedAt)],
  ];
  rows.forEach(([k, v]) => {
    const r = el("div", { className: "toolbar" });
    r.appendChild(el("span", { style: "color:var(--text-muted)" }, k));
    r.appendChild(el("strong", { className: k === "Database ID" ? "mono" : "" }, v));
    summary.appendChild(r);
  });
}

function renderSecuritySummary() {
  const box = $("securitySummary");
  box.textContent = "";
  const items = [
    ["Authorized Admin Email", ADMIN_EMAIL],
    ["Signed-in Account", currentUser?.email || "—"],
    ["Email Verified", currentUser?.emailVerified ? "Yes" : "No"],
    ["Public Registration", "Disabled"],
    ["Session Idle Timeout", "30 minutes"],
    ["Rate Limiting", "5 free attempts, exponential cooldown"],
    ["Database Rules", "Zero-trust RBAC + immutable history + append-only logs"],
  ];
  items.forEach(([k, v]) => {
    const r = el("div", { className: "toolbar" });
    r.appendChild(el("span", { style: "color:var(--text-muted)" }, k));
    r.appendChild(el("strong", {}, v));
    box.appendChild(r);
  });
}

function renderLicensesTable() {
  const tbody = $("licensesTableBody");
  tbody.textContent = "";
  if (licensesCache.length === 0) {
    const tr = el("tr");
    tr.appendChild(el("td", { colspan: "5", style: "color:var(--text-muted)" }, "No remote licenses added yet. Android falls back to verified bundled licenses."));
    tbody.appendChild(tr);
    return;
  }
  licensesCache.forEach((lic) => {
    const tr = el("tr");
    tr.appendChild(el("td", {}, lic.name));
    tr.appendChild(el("td", { className: "mono" }, lic.version));
    tr.appendChild(el("td", {}, lic.licenseType));
    tr.appendChild(el("td", { className: "mono" }, String(lic.sortOrder ?? 0)));
    const actions = el("td");
    actions.style.display = "flex";
    actions.style.gap = "6px";
    actions.appendChild(el("button", { type: "button", className: "btn btn-secondary btn-sm", onClick: () => openLicenseModal(lic) }, "Edit"));
    actions.appendChild(el("button", { type: "button", className: "btn btn-danger btn-sm", onClick: () => removeLicense(lic) }, "Delete"));
    tr.appendChild(actions);
    tbody.appendChild(tr);
  });
}

function renderHistoryTable() {
  const tbody = $("historyTableBody");
  tbody.textContent = "";
  if (historyCache.length === 0) {
    const tr = el("tr");
    tr.appendChild(el("td", { colspan: "5", style: "color:var(--text-muted)" }, "No published versions recorded yet."));
    tbody.appendChild(tr);
    return;
  }
  historyCache.forEach((h) => {
    const tr = el("tr");
    tr.appendChild(el("td", { className: "mono" }, `v${h.versionNumber}`));
    tr.appendChild(el("td", {}, h.changeSummary));
    tr.appendChild(el("td", { className: "mono" }, h.actorEmail));
    tr.appendChild(el("td", {}, formatTs(h.createdAt)));
    const td = el("td");
    td.appendChild(
      el("button", { type: "button", className: "btn btn-secondary btn-sm", onClick: () => rollbackToVersion(h) }, "Rollback")
    );
    tr.appendChild(td);
    tbody.appendChild(tr);
  });
}

function renderLogsTable() {
  const filter = ($("logFilterInput").value || "").trim().toLowerCase();
  const tbody = $("logsTableBody");
  tbody.textContent = "";
  const list = filter
    ? logsCache.filter(
        (l) =>
          (l.action || "").toLowerCase().includes(filter) ||
          (l.detail || "").toLowerCase().includes(filter) ||
          (l.actorEmail || "").toLowerCase().includes(filter)
      )
    : logsCache;
  if (list.length === 0) {
    const tr = el("tr");
    tr.appendChild(el("td", { colspan: "5", style: "color:var(--text-muted)" }, "No matching activity logs."));
    tbody.appendChild(tr);
    return;
  }
  list.forEach((l) => {
    const tr = el("tr");
    tr.appendChild(el("td", { className: "mono" }, l.action));
    tr.appendChild(el("td", {}, l.detail));
    tr.appendChild(el("td", { className: "mono" }, l.actorEmail));
    tr.appendChild(el("td", {}, l.source));
    tr.appendChild(el("td", {}, formatTs(l.createdAt)));
    tbody.appendChild(tr);
  });
}

// ---- Firestore Operations ----
async function refreshAllData() {
  if (!db || !currentUser) return;
  try {
    // 1. Current config
    const cfgSnap = await getDoc(doc(db, "app_config", "current"));
    if (cfgSnap.exists()) {
      hasExistingRemoteDoc = true;
      currentConfig = { ...DEFAULT_CONFIG, ...cfgSnap.data() };
    } else {
      hasExistingRemoteDoc = false;
      currentConfig = { ...DEFAULT_CONFIG };
    }
    populateFormFromConfig(currentConfig);

    // 2. Open Source Licenses
    const licSnap = await getDocs(query(collection(db, "open_source_licenses"), orderBy("sortOrder", "asc")));
    licensesCache = licSnap.docs.map((d) => ({ docId: d.id, ...d.data() }));
    renderLicensesTable();

    // 3. Version History
    const histSnap = await getDocs(
      query(collection(db, "config_history"), orderBy("versionNumber", "desc"), limit(30))
    );
    historyCache = histSnap.docs.map((d) => ({ docId: d.id, ...d.data() }));
    renderHistoryTable();

    // 4. Activity Logs
    const logsSnap = await getDocs(
      query(collection(db, "admin_activity_logs"), orderBy("createdAt", "desc"), limit(60))
    );
    logsCache = logsSnap.docs.map((d) => ({ docId: d.id, ...d.data() }));
    renderLogsTable();

    // 5. Feedback / Bug Reports Inbox
    const fbSnap = await getDocs(
      query(collection(db, "feedback_submissions"), orderBy("createdAt", "desc"), limit(100))
    );
    feedbackCache = fbSnap.docs.map((d) => ({ docId: d.id, ...d.data() }));
    renderFeedbackTable();
    renderDbInspector();

    renderOverview();
    renderSecuritySummary();
  } catch (err) {
    showToast(`Failed to load cloud data: ${err.message || err}`, 5000);
  }
}

function renderFeedbackTable() {
  const tbody = $("feedbackTableBody");
  if (!tbody) return;
  tbody.textContent = "";
  const typeF = $("fbTypeFilter")?.value || "ALL";
  const statusF = $("fbStatusFilter")?.value || "ALL";
  const list = feedbackCache.filter((f) => {
    if (typeF !== "ALL" && f.type !== typeF) return false;
    if (statusF !== "ALL" && f.status !== statusF) return false;
    return true;
  });
  if (list.length === 0) {
    const tr = el("tr");
    tr.appendChild(el("td", { colspan: "6", style: "color:var(--text-muted)" }, "No matching feedback or bug reports."));
    tbody.appendChild(tr);
    return;
  }
  list.forEach((item) => {
    const tr = el("tr");
    tr.appendChild(el("td", {}, el("span", { className: `badge ${item.type === "BUG_REPORT" ? "badge-orange" : "badge-violet"}` }, item.type === "BUG_REPORT" ? "BUG" : "Q&A")));
    const subjTd = el("td");
    subjTd.appendChild(el("strong", {}, item.subject || "(No subject)"));
    subjTd.appendChild(el("div", { className: "field-hint" }, item.message || ""));
    if (item.stepsToReproduce) {
      subjTd.appendChild(el("div", { className: "field-hint" }, `Steps: ${item.stepsToReproduce}`));
    }
    if (item.screenshotNote) {
      subjTd.appendChild(el("div", { className: "field-hint mono" }, `Ref: ${item.screenshotNote}`));
    }
    tr.appendChild(subjTd);

    const metaTd = el("td");
    metaTd.appendChild(el("div", { className: "mono" }, item.isAnonymous ? "Anonymous" : (item.contactEmail || "No email")));
    const dev = [item.appVersion && `v${item.appVersion}`, item.androidVersion && `Android ${item.androidVersion}`, item.deviceModel].filter(Boolean).join(" · ");
    if (dev) metaTd.appendChild(el("div", { className: "field-hint" }, dev));
    tr.appendChild(metaTd);

    const statusTd = el("td");
    const statusSel = el("select", { style: "padding:6px 8px; border-radius:8px; border:1px solid var(--stroke-subtle); background:var(--surface-solid); color:var(--text-primary)" });
    ["OPEN", "IN_PROGRESS", "RESOLVED"].forEach((st) => {
      const opt = el("option", { value: st }, st);
      if (item.status === st) opt.selected = true;
      statusSel.appendChild(opt);
    });
    statusSel.addEventListener("change", () => updateFeedbackStatus(item, statusSel.value));
    statusTd.appendChild(statusSel);
    tr.appendChild(statusTd);

    tr.appendChild(el("td", {}, formatTs(item.createdAt)));
    const actTd = el("td");
    actTd.appendChild(el("button", { type: "button", className: "btn btn-danger btn-sm", onClick: () => deleteFeedbackItem(item) }, "Delete"));
    tr.appendChild(actTd);
    tbody.appendChild(tr);
  });
}

async function updateFeedbackStatus(item, nextStatus) {
  if (!db || !currentUser) return;
  try {
    await updateDoc(doc(db, "feedback_submissions", item.docId), { status: nextStatus });
    item.status = nextStatus;
    await logActivity("FEEDBACK_STATUS", `Set ${item.docId} status to ${nextStatus}`);
    showToast(`Updated status to ${nextStatus}`);
    renderDbInspector();
  } catch (err) {
    showToast(`Status update failed: ${err.message || err}`, 5000);
  }
}

async function deleteFeedbackItem(item) {
  if (!confirm(`Delete feedback "${item.subject}" permanently?`)) return;
  try {
    await deleteDoc(doc(db, "feedback_submissions", item.docId));
    await logActivity("FEEDBACK_DELETED", `Deleted ${item.docId}: ${item.subject}`);
    showToast("Feedback deleted.");
    await refreshAllData();
  } catch (err) {
    showToast(`Delete failed: ${err.message || err}`, 5000);
  }
}

function renderDbInspector() {
  if ($("dbStatConfig")) $("dbStatConfig").textContent = hasExistingRemoteDoc ? "1" : "0";
  if ($("dbStatLicenses")) $("dbStatLicenses").textContent = String(licensesCache.length);
  if ($("dbStatFeedback")) $("dbStatFeedback").textContent = String(feedbackCache.length);
  if ($("dbStatAudit")) $("dbStatAudit").textContent = String(historyCache.length + logsCache.length);

  const tbody = $("dbInspectorBody");
  if (!tbody) return;
  tbody.textContent = "";
  const col = $("dbCollectionSelect")?.value || "open_source_licenses";
  const q = ($("dbSearchInput")?.value || "").trim().toLowerCase();

  let records = [];
  if (col === "open_source_licenses") records = licensesCache.map((r) => ({ id: r.docId, preview: `${r.name} ${r.version} (${r.licenseType})`, ts: r.updatedAt || r.createdAt, deletable: true, onDelete: () => removeLicense(r) }));
  else if (col === "feedback_submissions") records = feedbackCache.map((r) => ({ id: r.docId, preview: `[${r.type}/${r.status}] ${r.subject}: ${r.message}`, ts: r.createdAt, deletable: true, onDelete: () => deleteFeedbackItem(r) }));
  else if (col === "config_history") records = historyCache.map((r) => ({ id: r.docId, preview: `v${r.versionNumber} — ${r.changeSummary} (${r.actorEmail})`, ts: r.createdAt, deletable: false }));
  else if (col === "admin_activity_logs") records = logsCache.map((r) => ({ id: r.docId, preview: `${r.action} — ${r.detail} (${r.actorEmail})`, ts: r.createdAt, deletable: false }));
  else if (col === "app_config") records = hasExistingRemoteDoc ? [{ id: "current", preview: `${currentConfig.displayAppName} v${currentConfig.latestVersionName} (Config v${currentConfig.configVersion})`, ts: currentConfig.updatedAt, deletable: false }] : [];

  const filtered = q ? records.filter((r) => r.id.toLowerCase().includes(q) || r.preview.toLowerCase().includes(q)) : records;
  if (filtered.length === 0) {
    const tr = el("tr");
    tr.appendChild(el("td", { colspan: "4", style: "color:var(--text-muted)" }, "No matching records in this collection."));
    tbody.appendChild(tr);
    return;
  }
  filtered.forEach((r) => {
    const tr = el("tr");
    tr.appendChild(el("td", { className: "mono" }, r.id));
    tr.appendChild(el("td", {}, r.preview));
    tr.appendChild(el("td", {}, formatTs(r.ts)));
    const td = el("td");
    if (r.deletable) {
      td.appendChild(el("button", { type: "button", className: "btn btn-danger btn-sm", onClick: r.onDelete }, "Delete"));
    } else {
      td.appendChild(el("span", { className: "badge badge-blue" }, "Protected"));
    }
    tr.appendChild(td);
    tbody.appendChild(tr);
  });
}

function exportFullDatabaseJson() {
  const data = {
    exportedAt: new Date().toISOString(),
    databaseId: DATABASE_ID,
    appConfig: collectConfigFromForm(),
    openSourceLicenses: licensesCache.map(({ createdAt, updatedAt, ...rest }) => rest),
    feedbackSubmissions: feedbackCache.map(({ createdAt, ...rest }) => rest),
    configHistory: historyCache.map(({ createdAt, ...rest }) => rest),
    adminActivityLogs: logsCache.map(({ createdAt, ...rest }) => rest),
  };
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `calcx-pro-admin-backup-v${currentConfig.configVersion || 1}.json`;
  a.click();
  URL.revokeObjectURL(url);
}

async function logActivity(action, detail) {
  if (!db || !currentUser) return;
  try {
    const id = safeId("log");
    await setDoc(doc(db, "admin_activity_logs", id), {
      action: String(action).slice(0, 80),
      detail: String(detail).slice(0, 500),
      actorEmail: currentUser.email || ADMIN_EMAIL,
      actorUid: currentUser.uid,
      source: "WEB_ADMIN",
      createdAt: serverTimestamp(),
    });
  } catch {
    // Non-blocking audit log error
  }
}

async function publishConfig() {
  if (!db || !currentUser) return;
  const draft = collectConfigFromForm();

  if (!draft.displayAppName) {
    showToast("Display App Name is required.");
    return;
  }
  if (!draft.contactEmail || !draft.contactEmail.includes("@")) {
    showToast("Enter a valid contact email.");
    return;
  }
  for (const field of URL_FIELDS) {
    if (draft[field] && !safeHref(draft[field])) {
      showToast(`${field} must start with https://`);
      return;
    }
  }

  const nextVersion = hasExistingRemoteDoc ? (Number(currentConfig.configVersion) || 0) + 1 : 1;
  const summary =
    ($("publishSummaryInput").value || "").trim() ||
    `Published remote configuration v${nextVersion}`;

  const payload = {
    configVersion: nextVersion,
    displayAppName: draft.displayAppName,
    appDescription: draft.appDescription,
    developerName: draft.developerName || "MR Calculator Team",
    developerInfo: draft.developerInfo,
    contactEmail: draft.contactEmail,
    websiteUrl: draft.websiteUrl ? safeHref(draft.websiteUrl) : "",
    aboutContent: draft.aboutContent,
    supportInfo: draft.supportInfo,
    copyrightText: draft.copyrightText,
    brandingTagline: draft.brandingTagline,
    latestVersionName: draft.latestVersionName || "3.0",
    latestVersionCode: draft.latestVersionCode,
    minSupportedVersion: draft.minSupportedVersion || "1.0",
    releaseDate: draft.releaseDate,
    releaseNotes: draft.releaseNotes,
    privacyPolicyVersion: draft.privacyPolicyVersion || "3.0",
    privacyPolicyUpdated: draft.privacyPolicyUpdated,
    privacyPolicyIntro: draft.privacyPolicyIntro,
    privacyDataNote: draft.privacyDataNote,
    termsSummary: draft.termsSummary,
    announcementTitle: draft.announcementTitle,
    announcementMessage: draft.announcementMessage,
    announcementActive: draft.announcementActive,
    maintenanceMode: draft.maintenanceMode,
    maintenanceTitle: draft.maintenanceTitle,
    maintenanceMessage: draft.maintenanceMessage,
    defaultThemeMode: ["LIGHT", "DARK", "SYSTEM"].includes(draft.defaultThemeMode)
      ? draft.defaultThemeMode
      : "LIGHT",
    scientificEnabled: draft.scientificEnabled,
    converterEnabled: draft.converterEnabled,
    toolsEnabled: draft.toolsEnabled,
    historyEnabled: draft.historyEnabled,
    vaultEnabled: draft.vaultEnabled,
    liquidGlassControlEnabled: draft.liquidGlassControlEnabled,
    themeOptionsEnabled: draft.themeOptionsEnabled,
    sourceCodeUrl: draft.sourceCodeUrl ? safeHref(draft.sourceCodeUrl) : "",
    githubRepoUrl: draft.githubRepoUrl ? safeHref(draft.githubRepoUrl) : "",
    githubReleasesUrl: draft.githubReleasesUrl ? safeHref(draft.githubReleasesUrl) : "",
    telegramSupportUrl: draft.telegramSupportUrl ? safeHref(draft.telegramSupportUrl) : "",
    telegramChannelUrl: draft.telegramChannelUrl ? safeHref(draft.telegramChannelUrl) : "",
    whatsappChannelUrl: draft.whatsappChannelUrl ? safeHref(draft.whatsappChannelUrl) : "",
    youtubeUrl: draft.youtubeUrl ? safeHref(draft.youtubeUrl) : "",
    bugReportUrl: draft.bugReportUrl ? safeHref(draft.bugReportUrl) : "",
    askQuestionUrl: draft.askQuestionUrl ? safeHref(draft.askQuestionUrl) : "",
    privacyPolicyUrl: draft.privacyPolicyUrl ? safeHref(draft.privacyPolicyUrl) : "",
    universalApkUrl: draft.universalApkUrl ? safeHref(draft.universalApkUrl) : "",
    arm64ApkUrl: draft.arm64ApkUrl ? safeHref(draft.arm64ApkUrl) : "",
    arm32ApkUrl: draft.arm32ApkUrl ? safeHref(draft.arm32ApkUrl) : "",
    x86_64ApkUrl: draft.x86_64ApkUrl ? safeHref(draft.x86_64ApkUrl) : "",
    x86ApkUrl: draft.x86ApkUrl ? safeHref(draft.x86ApkUrl) : "",
    sourceZipUrl: draft.sourceZipUrl ? safeHref(draft.sourceZipUrl) : "",
    releaseSha256: (draft.releaseSha256 || "").slice(0, 128),
    releaseFileSize: (draft.releaseFileSize || "").slice(0, 40),
    updateApiUrl: draft.updateApiUrl ? safeHref(draft.updateApiUrl) : "",
    updatedBy: currentUser.email || ADMIN_EMAIL,
    updatedAt: serverTimestamp(),
  };

  try {
    const ref = doc(db, "app_config", "current");
    if (hasExistingRemoteDoc) {
      await updateDoc(ref, payload);
    } else {
      payload.createdAt = serverTimestamp();
      await setDoc(ref, payload);
    }

    // Save immutable snapshot for rollback
    const snapshot = { ...payload };
    delete snapshot.createdAt;
    delete snapshot.updatedAt;
    await setDoc(doc(db, "config_history", `v${nextVersion}_${Date.now()}`), {
      versionNumber: nextVersion,
      changeSummary: summary.slice(0, 300),
      actorEmail: currentUser.email || ADMIN_EMAIL,
      snapshot,
      createdAt: serverTimestamp(),
    });

    await logActivity("CONFIG_PUBLISHED", `Published v${nextVersion}: ${summary}`);
    $("publishSummaryInput").value = "";
    hasExistingRemoteDoc = true;
    currentConfig = { ...currentConfig, ...payload };
    setDirty(false);
    showToast(`Published configuration v${nextVersion}! Android apps will sync automatically.`);
    await refreshAllData();
  } catch (err) {
    showToast(`Publish failed: ${err.message || err}`, 5000);
  }
}

async function rollbackToVersion(historyEntry) {
  if (!historyEntry?.snapshot) return;
  const ok = confirm(`Restore configuration fields from v${historyEntry.versionNumber} into editor? You can review before publishing.`);
  if (!ok) return;
  populateFormFromConfig({ ...currentConfig, ...historyEntry.snapshot, configVersion: currentConfig.configVersion });
  $("publishSummaryInput").value = `Rollback to v${historyEntry.versionNumber}`;
  setDirty(true);
  showToast(`Loaded v${historyEntry.versionNumber}. Click Publish Changes to apply.`);
}

// ---- Licenses CRUD ----
function openLicenseModal(existing = null) {
  $("licenseModalTitle").textContent = existing ? "Edit Open Source Library" : "Add Open Source Library";
  $("licDocId").value = existing?.docId || "";
  $("licName").value = existing?.name || "";
  $("licVersion").value = existing?.version || "";
  $("licOrg").value = existing?.organization || "";
  $("licType").value = existing?.licenseType || "Apache License 2.0";
  $("licCopyright").value = existing?.copyrightNotice || "";
  $("licOrder").value = String(existing?.sortOrder ?? licensesCache.length);
  $("licText").value = existing?.licenseText || "";
  $("licenseModal").classList.remove("hidden");
}

async function saveLicense(evt) {
  evt.preventDefault();
  if (!db || !currentUser) return;
  const existingId = $("licDocId").value.trim();
  const docId = existingId || safeId("lic");
  const data = {
    name: $("licName").value.trim(),
    version: $("licVersion").value.trim(),
    organization: $("licOrg").value.trim(),
    licenseType: $("licType").value.trim(),
    copyrightNotice: $("licCopyright").value.trim(),
    licenseText: $("licText").value.trim(),
    sortOrder: Math.max(0, parseInt($("licOrder").value, 10) || 0),
    updatedAt: serverTimestamp(),
  };
  try {
    const ref = doc(db, "open_source_licenses", docId);
    if (existingId) {
      await updateDoc(ref, data);
      await logActivity("LICENSE_UPDATED", `Updated license: ${data.name}`);
    } else {
      data.createdAt = serverTimestamp();
      await setDoc(ref, data);
      await logActivity("LICENSE_ADDED", `Added license: ${data.name}`);
    }
    $("licenseModal").classList.add("hidden");
    showToast(`Saved ${data.name}`);
    await refreshAllData();
  } catch (err) {
    showToast(`Failed to save license: ${err.message || err}`, 5000);
  }
}

async function removeLicense(lic) {
  if (!confirm(`Remove "${lic.name}" from published licenses?`)) return;
  try {
    await deleteDoc(doc(db, "open_source_licenses", lic.docId));
    await logActivity("LICENSE_DELETED", `Removed license: ${lic.name}`);
    showToast(`Removed ${lic.name}`);
    await refreshAllData();
  } catch (err) {
    showToast(`Delete failed: ${err.message || err}`, 5000);
  }
}

// ---- JSON Export / Import ----
function exportBackupJson() {
  const data = {
    exportedAt: new Date().toISOString(),
    appConfig: collectConfigFromForm(),
    openSourceLicenses: licensesCache.map(({ docId, createdAt, updatedAt, ...rest }) => rest),
  };
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `mr-calculator-config-v${currentConfig.configVersion || 1}.json`;
  a.click();
  URL.revokeObjectURL(url);
}

function importBackupJson(evt) {
  const file = evt.target.files?.[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const parsed = JSON.parse(String(reader.result));
      if (!parsed.appConfig || typeof parsed.appConfig !== "object") {
        showToast("Invalid backup JSON format.");
        return;
      }
      populateFormFromConfig({ ...currentConfig, ...parsed.appConfig, configVersion: currentConfig.configVersion });
      setDirty(true);
      showToast("Backup imported into editor. Review and click Publish Changes.");
    } catch {
      showToast("Failed to parse JSON file.");
    }
  };
  reader.readAsText(file);
  evt.target.value = "";
}

function importTextFileIntoField(evt, targetInputId, maxChars, label) {
  const file = evt.target.files?.[0];
  if (!file) return;
  const lower = (file.name || "").toLowerCase();
  if (!lower.endsWith(".txt") && !lower.endsWith(".md")) {
    showToast("Only .txt and .md files are allowed.");
    evt.target.value = "";
    return;
  }
  if (file.size > 200 * 1024) {
    showToast("File is too large (max 200 KB).");
    evt.target.value = "";
    return;
  }
  const reader = new FileReader();
  reader.onload = () => {
    const content = String(reader.result || "").replace(/\u0000/g, "").trim();
    const target = $(targetInputId);
    if (!target) return;
    target.value = content.slice(0, maxChars);
    setDirty(true);
    const truncated = content.length > maxChars ? ` (trimmed to ${maxChars} chars)` : "";
    showToast(`Imported ${label}${truncated}. Review and click Publish Changes.`);
  };
  reader.readAsText(file);
  evt.target.value = "";
}

// ---- Event Wiring ----
function wireEvents() {
  $("themeToggleBtn").addEventListener("click", toggleTheme);
  $("authThemeBtn").addEventListener("click", toggleTheme);
  $("menuToggleBtn").addEventListener("click", () => {
    $("sidebar").classList.toggle("open");
    $("sidebarBackdrop").classList.toggle("open");
  });
  $("sidebarBackdrop").addEventListener("click", () => {
    $("sidebar").classList.remove("open");
    $("sidebarBackdrop").classList.remove("open");
  });

  // Track edits across all config inputs
  TEXT_FIELDS.forEach((key) => {
    const node = $(`f_${key}`);
    if (node) node.addEventListener("input", markDirty);
  });
  $("f_latestVersionCode").addEventListener("input", markDirty);
  $("f_announcementActive").addEventListener("change", markDirty);
  $("f_maintenanceMode").addEventListener("change", markDirty);

  // Auth forms
  $("loginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!auth) {
      setBanner("authError", "Connect Firebase first via 'Firebase Connection'.");
      return;
    }
    const waitSecs = checkRateLimit();
    if (waitSecs > 0) {
      setBanner("authError", `Too many failed attempts. Please wait ${waitSecs}s before trying again.`);
      return;
    }
    setBanner("authError", "");
    const email = $("loginEmail").value.trim();
    const pwd = $("loginPassword").value;
    $("loginSubmitBtn").disabled = true;
    try {
      await signInWithEmailAndPassword(auth, email, pwd);
      $("loginPassword").value = "";
    } catch (err) {
      const { lockSecs } = recordLoginFailure();
      const extra = lockSecs > 0 ? ` Cooldown active (${lockSecs}s).` : "";
      setBanner("authError", `Sign-in failed: ${err.code || err.message}.${extra}`);
    } finally {
      $("loginSubmitBtn").disabled = false;
    }
  });

  $("googleSignInBtn").addEventListener("click", async () => {
    if (!auth) {
      setBanner("authError", "Connect Firebase first via 'Firebase Connection'.");
      return;
    }
    try {
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      await signInWithPopup(auth, provider);
    } catch (err) {
      setBanner("authError", `Google Sign-In failed: ${err.code || err.message}`);
    }
  });

  $("forgotPwdBtn").addEventListener("click", async () => {
    if (!auth) {
      setBanner("authError", "Connect Firebase first via 'Firebase Connection'.");
      return;
    }
    const email = $("loginEmail").value.trim();
    if (!email) {
      setBanner("authError", "Enter your administrator email first.");
      return;
    }
    try {
      await sendPasswordResetEmail(auth, email);
      setBanner("authSuccess", `Password reset email sent to ${email} (if registered with Email/Password).`);
    } catch (err) {
      setBanner("authError", `Could not send reset email: ${err.message}`);
    }
  });

  $("logoutBtn").addEventListener("click", async () => {
    if (auth && currentUser) {
      await logActivity("LOGOUT", "Administrator signed out from web dashboard");
      await signOut(auth);
    }
  });

  $("changePwdForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const curr = $("currPwd").value;
    const next = $("newPwd").value;
    const conf = $("confirmNewPwd").value;
    if (next !== conf) {
      showToast("New passwords do not match.");
      return;
    }
    try {
      const cred = EmailAuthProvider.credential(currentUser.email, curr);
      await reauthenticateWithCredential(currentUser, cred);
      await updatePassword(currentUser, next);
      await logActivity("PASSWORD_CHANGED", "Administrator password updated");
      e.target.reset();
      showToast("Password updated successfully.");
    } catch (err) {
      showToast(`Password update failed: ${err.message || err}`, 5000);
    }
  });

  // Firebase config modal
  $("openFbSetupBtn").addEventListener("click", () => $("fbSetupModal").classList.remove("hidden"));
  $("closeFbCfgBtn").addEventListener("click", () => $("fbSetupModal").classList.add("hidden"));
  $("saveFbCfgBtn").addEventListener("click", async () => {
    const cfg = {
      apiKey: $("cfgApiKey").value.trim(),
      appId: $("cfgAppId").value.trim(),
      authDomain: $("cfgAuthDomain").value.trim(),
      projectId: $("cfgProjectId").value.trim(),
    };
    if (!cfg.apiKey || !cfg.appId || !cfg.projectId) {
      showToast("API Key, App ID, and Project ID are required.");
      return;
    }
    localStorage.setItem(CONFIG_STORAGE_KEY, JSON.stringify(cfg));
    $("fbSetupModal").classList.add("hidden");
    const ok = await initFirebase(cfg);
    if (ok) showToast("Firebase web client connected.");
  });

  // Dashboard actions
  $("refreshAllBtn").addEventListener("click", refreshAllData);
  $("publishTopBtn").addEventListener("click", publishConfig);
  $("publishMainBtn").addEventListener("click", publishConfig);
  $("addLicenseBtn").addEventListener("click", () => openLicenseModal(null));
  $("cancelLicenseBtn").addEventListener("click", () => $("licenseModal").classList.add("hidden"));
  $("licenseForm").addEventListener("submit", saveLicense);
  $("exportJsonBtn").addEventListener("click", exportBackupJson);
  $("importJsonInput").addEventListener("change", importBackupJson);
  $("importReleaseNotesInput")?.addEventListener("change", (e) => importTextFileIntoField(e, "f_releaseNotes", 4000, "Release Notes"));
  $("importPrivacyInput")?.addEventListener("change", (e) => importTextFileIntoField(e, "f_privacyPolicyIntro", 1500, "Privacy Policy Intro"));
  $("logFilterInput").addEventListener("input", renderLogsTable);
  $("fbTypeFilter")?.addEventListener("change", renderFeedbackTable);
  $("fbStatusFilter")?.addEventListener("change", renderFeedbackTable);
  $("dbCollectionSelect")?.addEventListener("change", renderDbInspector);
  $("dbSearchInput")?.addEventListener("input", renderDbInspector);
  $("exportFullDbBtn")?.addEventListener("click", exportFullDatabaseJson);
}

// ---- Boot ----
applyTheme(localStorage.getItem(THEME_KEY) || "light");
renderNav();
selectSection("overview");
wireEvents();
initFirebase();
