import { Fragment, useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { ApiError, api, getStoredSession } from "./api";
import type { AdminPage, AdminCategory, AdminAuditLog, AdminMotorRideStats, AdminFootActivityStats, FootActivityParticipantProfile, FootActivityLocationPing, FootActivityGeofenceEvent, FootActivityLiveStatus, AdminPostComment, Club, Complaint, EventItem, LoadState, MotorRideGeofenceEvent, MotorRideLiveStatus, MotorRideLocationPing, MotorRideParticipantProfile, PagedResponse, Post, PostComment, PostLikeUser, PremiumPurchase, PremiumSubscription, Reservation, Review, User, VenueItem, AdminPaymentTransaction, AdminPaymentDetail, TrustScoreAppeal } from "./types";
import { CategoryIcon } from "./CategoryIcon";
import { categoryIconLabel, groupCategoryIcons } from "./categoryIcons";

const pageSize = 12;

const categoryTypeOptions = [
  { value: "Sport", label: "Spor" },
  { value: "Social", label: "Sosyal" },
  { value: "Entertainment", label: "Eğlence" },
  { value: "Dating", label: "Buluşma" },
  { value: "Motor", label: "Motor" },
  { value: "Other", label: "Diğer" }
] as const;

function categoryTypeLabel(type: string) {
  return categoryTypeOptions.find((item) => item.value.toLowerCase() === type.toLowerCase())?.label ?? type;
}

function slugify(value: string) {
  return value
    .trim()
    .toLowerCase()
    .replace(/ğ/g, "g")
    .replace(/ü/g, "u")
    .replace(/ş/g, "s")
    .replace(/ı/g, "i")
    .replace(/ö/g, "o")
    .replace(/ç/g, "c")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
}

const navItems: Array<{ key: AdminPage; label: string; description: string; icon: string }> = [
  { key: "dashboard", label: "Dashboard", description: "Genel durum", icon: "dashboard" },
  { key: "users", label: "Kullanıcılar", description: "Hesap yönetimi", icon: "group" },
  { key: "venues", label: "Mekanlar", description: "Onay süreci", icon: "storefront" },
  { key: "events", label: "Etkinlikler", description: "Etkinlik takibi", icon: "event" },
  { key: "motorRides", label: "Motor Sürüşleri", description: "Canlı takip ve yönetim", icon: "two_wheeler" },
  { key: "footActivities", label: "Yürüyüş/Koşu", description: "Canlı takip ve yönetim", icon: "directions_run" },
  { key: "reservations", label: "Rezervasyonlar", description: "Ödeme ve durumlar", icon: "calendar_month" },
  { key: "social", label: "Sosyal İçerik", description: "Post ve moderasyon", icon: "forum" },
  { key: "complaints", label: "Şikayetler", description: "Rapor inceleme", icon: "flag" },
  { key: "audit", label: "Audit Log", description: "İşlem geçmişi", icon: "history" },
  { key: "clubs", label: "Kulüpler", description: "Topluluk takibi", icon: "groups" },
  { key: "catalog", label: "Katalog", description: "Kategoriler", icon: "category" },
  { key: "reviews", label: "Yorumlar", description: "Değerlendirmeler", icon: "rate_review" },
  { key: "premium", label: "Premium", description: "Abonelikler", icon: "workspace_premium" }
];

const navGroups: Array<{ title: string; keys: AdminPage[] }> = [
  { title: "Genel", keys: ["dashboard"] },
  { title: "Operasyon", keys: ["users", "venues", "events", "motorRides", "footActivities", "reservations"] },
  { title: "Moderasyon", keys: ["social", "complaints", "audit", "clubs", "reviews"] },
  { title: "Yönetim", keys: ["catalog", "premium"] }
];
navItems.splice(7, 0,
  { key: "payments", label: "Odeme Hareketleri", description: "Tahsilat ve iadeler", icon: "payments" },
  { key: "trust", label: "Guven Merkezi", description: "Itiraz ve puan mudahalesi", icon: "verified_user" }
);
navGroups[1].keys.push("payments", "trust");

function getErrorMessage(error: unknown) {
  if (error instanceof ApiError) {
    return [error.message, ...error.errors].filter(Boolean).join(" ");
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Beklenmeyen bir hata oluştu.";
}

function formatDate(value?: string | null) {
  if (!value) {
    return "-";
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
    timeStyle: "short"
  }).format(date);
}

function formatMoney(value?: number | null) {
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: "TRY",
    maximumFractionDigits: 0
  }).format(value ?? 0);
}

function statusTone(value?: string) {
  const normalized = value?.toLowerCase() ?? "";
  if (["approved", "confirmed", "paid", "completed", "published", "admin"].some((item) => normalized.includes(item))) {
    return "success";
  }
  if (["pending", "draft", "review", "payment", "venueowner"].some((item) => normalized.includes(item))) {
    return "warning";
  }
  if (["reject", "cancel", "failed", "suspend", "block"].some((item) => normalized.includes(item))) {
    return "danger";
  }
  return "neutral";
}

function StatusPill({ value }: { value?: string | boolean | null }) {
  const label = typeof value === "boolean" ? (value ? "Evet" : "Hayır") : value || "-";
  return <span className={`pill ${statusTone(String(label))}`}>{label}</span>;
}

function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <div className="empty-state">
      <div className="empty-icon" aria-hidden="true">
        <span className="material-symbols-rounded">inbox</span>
      </div>
      <h3>{title}</h3>
      <p>{description}</p>
    </div>
  );
}

function NavIcon({ name }: { name: string }) {
  return <span className="material-symbols-rounded nav-icon" aria-hidden="true">{name}</span>;
}

function UserAvatar({ name }: { name: string }) {
  const initials = name
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? "")
    .join("");
  return <span className="user-avatar">{initials || "A"}</span>;
}

function ErrorBanner({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="alert error">
      <span>{message}</span>
      {onRetry ? (
        <button className="link-button" onClick={onRetry}>
          Tekrar dene
        </button>
      ) : null}
    </div>
  );
}

function Pagination({
  page,
  totalPages,
  totalCount,
  onPageChange
}: {
  page: number;
  totalPages: number;
  totalCount: number;
  onPageChange: (page: number) => void;
}) {
  return (
    <div className="pagination">
      <span>
        Sayfa {page} / {Math.max(totalPages, 1)} · {totalCount} kayıt
      </span>
      <div>
        <button disabled={page <= 1} onClick={() => onPageChange(page - 1)}>
          Önceki
        </button>
        <button disabled={page >= totalPages} onClick={() => onPageChange(page + 1)}>
          Sonraki
        </button>
      </div>
    </div>
  );
}

function LoginView({ onAuthenticated }: { onAuthenticated: (user: User) => void }) {
  const [emailOrPhone, setEmailOrPhone] = useState("admin@vibeup.local");
  const [password, setPassword] = useState("Password123!");
  const [state, setState] = useState<LoadState>("idle");
  const [error, setError] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setState("loading");
    setError("");

    try {
      const auth = await api.login({ emailOrPhone, password });
      if (auth.user.role && auth.user.role.toLowerCase() !== "admin") {
        throw new ApiError("Bu panele yalnızca Admin rolündeki kullanıcılar girebilir.");
      }
      onAuthenticated(auth.user);
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }

  return (
    <main className="login-shell">
      <section className="login-showcase" aria-hidden="true">
        <div className="login-showcase-inner">
          <span className="brand-mark lg">VU</span>
          <h2>VibeUp Operasyon Merkezi</h2>
          <p>Kullanıcıları, mekanları, etkinlikleri ve moderasyon süreçlerini tek panelden yönetin.</p>
          <ul className="login-features">
            <li><NavIcon name="verified_user" /> Rol tabanlı güvenli erişim</li>
            <li><NavIcon name="bolt" /> Anlık moderasyon aksiyonları</li>
            <li><NavIcon name="insights" /> Canlı operasyon metrikleri</li>
          </ul>
        </div>
      </section>
      <section className="login-card">
        <div>
          <span className="brand-mark">VU</span>
          <p className="eyebrow">VibeUp Yönetim</p>
          <h1>Admin paneline giriş</h1>
          <p className="muted">Devam etmek için admin hesabınızla oturum açın.</p>
        </div>

        {error ? <ErrorBanner message={error} /> : null}

        <form className="form" onSubmit={submit}>
          <label>
            E-posta veya telefon
            <input value={emailOrPhone} onChange={(event) => setEmailOrPhone(event.target.value)} autoComplete="username" required />
          </label>
          <label>
            Şifre
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              required
            />
          </label>
          <button className="primary-button" disabled={state === "loading"}>
            {state === "loading" ? "Giriş yapılıyor..." : "Giriş yap"}
          </button>
        </form>
      </section>
    </main>
  );
}

function App() {
  const [user, setUser] = useState<User | null>(null);
  const [activePage, setActivePage] = useState<AdminPage>("dashboard");
  const [bootState, setBootState] = useState<LoadState>("loading");
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const activeNav = useMemo(() => navItems.find((item) => item.key === activePage), [activePage]);

  function navigate(page: AdminPage) {
    setActivePage(page);
    setSidebarOpen(false);
  }

  useEffect(() => {
    const session = getStoredSession();
    if (!session) {
      setBootState("idle");
      return;
    }

    api
      .me()
      .then((currentUser) => {
        if (currentUser.role && currentUser.role.toLowerCase() !== "admin") {
          throw new ApiError("Oturumdaki kullanıcı Admin rolünde değil.");
        }
        setUser(currentUser);
        setBootState("success");
      })
      .catch(() => {
        setBootState("idle");
      });
  }, []);

  async function logout() {
    await api.logout();
    setUser(null);
    setActivePage("dashboard");
  }

  if (bootState === "loading") {
    return (
      <main className="boot-screen">
        <div className="spinner" />
        <span>Oturum kontrol ediliyor...</span>
      </main>
    );
  }

  if (!user) {
    return <LoginView onAuthenticated={setUser} />;
  }

  return (
    <div className={`admin-layout ${sidebarOpen ? "sidebar-open" : ""}`}>
      <button
        type="button"
        className="sidebar-backdrop"
        aria-label="Menüyü kapat"
        onClick={() => setSidebarOpen(false)}
      />
      <aside className="sidebar">
        <div className="sidebar-brand">
          <span className="brand-mark">VU</span>
          <div>
            <strong>VibeUp Admin</strong>
            <small>Operasyon paneli</small>
          </div>
        </div>
        <nav className="sidebar-nav">
          {navGroups.map((group) => (
            <div className="nav-group" key={group.title}>
              <span className="nav-group-title">{group.title}</span>
              {group.keys.map((key) => {
                const item = navItems.find((nav) => nav.key === key);
                if (!item) return null;
                return (
                  <button
                    key={item.key}
                    type="button"
                    className={`nav-item ${activePage === item.key ? "active" : ""}`}
                    onClick={() => navigate(item.key)}
                  >
                    <NavIcon name={item.icon} />
                    <span className="nav-copy">
                      <span>{item.label}</span>
                      <small>{item.description}</small>
                    </span>
                  </button>
                );
              })}
            </div>
          ))}
        </nav>
        <div className="sidebar-footer">
          <span className="api-badge">API · {api.baseUrl.replace(/^https?:\/\//, "")}</span>
        </div>
      </aside>

      <div className="content-area">
        <header className="topbar">
          <div className="topbar-start">
            <button
              type="button"
              className="icon-button sidebar-toggle"
              aria-label="Menüyü aç"
              onClick={() => setSidebarOpen(true)}
            >
              <span className="material-symbols-rounded">menu</span>
            </button>
            <div>
              <p className="eyebrow">{activeNav?.description ?? "Yönetim"}</p>
              <h1>{activeNav?.label ?? "Dashboard"}</h1>
            </div>
          </div>
          <div className="user-menu">
            <UserAvatar name={user.fullName} />
            <div>
              <strong>{user.fullName}</strong>
              <small>{user.email}</small>
            </div>
            <button type="button" className="ghost-button" onClick={logout}>
              <span className="material-symbols-rounded">logout</span>
              Çıkış
            </button>
          </div>
        </header>

        <section className="page-content">
          {activePage === "dashboard" ? <Dashboard onNavigate={navigate} /> : null}
          {activePage === "users" ? <UsersPage /> : null}
          {activePage === "venues" ? <VenuesPage /> : null}
          {activePage === "events" ? <EventsPage /> : null}
          {activePage === "motorRides" ? <MotorRidesPage /> : null}
          {activePage === "footActivities" ? <FootActivitiesPage /> : null}
          {activePage === "reservations" ? <ReservationsPage /> : null}
          {activePage === "payments" ? <PaymentsPage /> : null}
          {activePage === "trust" ? <TrustPage /> : null}
          {activePage === "social" ? <SocialModerationPage /> : null}
          {activePage === "complaints" ? <ComplaintsPage /> : null}
          {activePage === "audit" ? <AuditLogPage /> : null}
          {activePage === "clubs" ? <ClubsPage /> : null}
          {activePage === "catalog" ? <CatalogPage /> : null}
          {activePage === "reviews" ? <ReviewsPage /> : null}
          {activePage === "premium" ? <PremiumPage /> : null}
        </section>
      </div>
    </div>
  );
}

function Dashboard({ onNavigate }: { onNavigate: (page: AdminPage) => void }) {
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");
  const [stats, setStats] = useState({
    users: 0,
    events: 0,
    venues: 0,
    pendingVenues: 0,
    reservations: 0,
    posts: 0,
    clubs: 0,
    activeMotorRides: 0,
    activeFootActivities: 0
  });

  const load = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      const [users, events, venues, pendingVenues, reservations, posts, clubs, motorStats, footStats] = await Promise.all([
        api.users(1, 1),
        api.events(1, 1),
        api.venues(1, 1),
        api.venues(1, 1, "PendingReview"),
        api.reservations(1, 1),
        api.socialFeed(1, 1),
        api.clubs(1, 1),
        api.motorRideStats(),
        api.footActivityStats()
      ]);

      setStats({
        users: users.totalCount,
        events: events.totalCount,
        venues: venues.totalCount,
        pendingVenues: pendingVenues.totalCount,
        reservations: reservations.totalCount,
        posts: posts.totalCount,
        clubs: clubs.totalCount,
        activeMotorRides: motorStats.activeRides,
        activeFootActivities: footStats.activeSessions
      });
      setState("success");
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  if (state === "error") {
    return <ErrorBanner message={error} onRetry={load} />;
  }

  const cards = [
    { label: "Kullanıcı", value: stats.users, page: "users" as AdminPage, icon: "group", tone: "blue" },
    { label: "Etkinlik", value: stats.events, page: "events" as AdminPage, icon: "event", tone: "violet" },
    { label: "Aktif motor sürüşü", value: stats.activeMotorRides, page: "motorRides" as AdminPage, icon: "two_wheeler", tone: "amber" },
    { label: "Aktif yürüyüş/koşu", value: stats.activeFootActivities, page: "footActivities" as AdminPage, icon: "directions_run", tone: "green" },
    { label: "Mekan", value: stats.venues, page: "venues" as AdminPage, icon: "storefront", tone: "cyan" },
    { label: "Onay bekleyen", value: stats.pendingVenues, page: "venues" as AdminPage, icon: "pending_actions", tone: "amber" },
    { label: "Rezervasyon", value: stats.reservations, page: "reservations" as AdminPage, icon: "calendar_month", tone: "green" },
    { label: "Sosyal post", value: stats.posts, page: "social" as AdminPage, icon: "forum", tone: "pink" },
    { label: "Kulüp", value: stats.clubs, page: "clubs" as AdminPage, icon: "groups", tone: "indigo" }
  ];

  return (
    <div className="dashboard-page">
      <div className="welcome-banner">
        <div>
          <p className="eyebrow">Hoş geldiniz</p>
          <h2>Operasyon özeti</h2>
          <p className="muted">Platformdaki kritik metrikleri tek bakışta görün ve hızlı aksiyon alın.</p>
        </div>
        <button type="button" className="secondary-button" onClick={() => void load()}>
          <span className="material-symbols-rounded">refresh</span>
          Yenile
        </button>
      </div>
      <div className="dashboard-grid">
        {cards.map((card) => (
          <button className={`stat-card tone-${card.tone}`} key={card.label} onClick={() => onNavigate(card.page)}>
            <span className="stat-icon" aria-hidden="true">
              <span className="material-symbols-rounded">{card.icon}</span>
            </span>
            <span className="stat-label">{card.label}</span>
            <strong>{state === "loading" ? "—" : card.value.toLocaleString("tr-TR")}</strong>
          </button>
        ))}
      </div>
      <div className="panel wide quick-panel">
        <div className="panel-header">
          <div>
            <h2>Hızlı aksiyonlar</h2>
            <p>Sık kullanılan moderasyon ve operasyon adımları</p>
          </div>
        </div>
        <div className="quick-actions">
          <button type="button" className="quick-action" onClick={() => onNavigate("venues")}>
            <NavIcon name="storefront" />
            Mekan başvuruları
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("complaints")}>
            <NavIcon name="flag" />
            Şikayetleri incele
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("social")}>
            <NavIcon name="forum" />
            Sosyal içerik
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("users")}>
            <NavIcon name="group" />
            Kullanıcı yönetimi
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("motorRides")}>
            <NavIcon name="two_wheeler" />
            Motor sürüşleri
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("footActivities")}>
            <NavIcon name="directions_run" />
            Yürüyüş/Koşu
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("catalog")}>
            <NavIcon name="category" />
            Kategoriler
          </button>
          <button type="button" className="quick-action" onClick={() => onNavigate("premium")}>
            <NavIcon name="workspace_premium" />
            Premium planlar
          </button>
        </div>
      </div>
    </div>
  );
}

function usePagedData<T>(loader: (page: number) => Promise<PagedResponse<T>>, dependencies: unknown[] = []) {
  const [page, setPage] = useState(1);
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");
  const [data, setData] = useState<PagedResponse<T> | null>(null);
  const [refreshKey, setRefreshKey] = useState(0);

  const load = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      const result = await loader(page);
      setData(result);
      setState("success");
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }, [loader, page, refreshKey]);

  useEffect(() => {
    void load();
  }, [load, ...dependencies]);

  return {
    page,
    setPage,
    state,
    error,
    data,
    reload: () => setRefreshKey((value) => value + 1)
  };
}

function UsersPage() {
  const loader = useCallback((page: number) => api.users(page, pageSize), []);
  const { page, setPage, state, error, data, reload } = usePagedData(loader);
  const [actionMessage, setActionMessage] = useState("");
  const [busyId, setBusyId] = useState<string | null>(null);

  async function blockUser(user: User) {
    const confirmed = window.confirm(`${user.fullName} adlı kullanıcı bloklansın mı?`);
    if (!confirmed) {
      return;
    }

    setBusyId(user.id);
    setActionMessage("");
    try {
      await api.blockUser(user.id);
      setActionMessage("Kullanıcı bloklandı.");
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }
  async function adjustTrust(user:User,delta:number) {
    setBusyId(user.id); setActionMessage("");
    try { await api.adjustTrustScore(user.id,delta,"Admin panel override"); setActionMessage("Guven puani guncellendi."); reload(); }
    catch(err){ setActionMessage(getErrorMessage(err)); } finally { setBusyId(null); }
  }

  return (
    <Panel title="Kullanıcılar" subtitle="Admin yetkisiyle tüm kullanıcıları listeleyin ve riskli hesapları bloklayın.">
      {actionMessage ? <div className="alert info">{actionMessage}</div> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Kullanıcılar yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Kullanıcı</th>
                  <th>Rol</th>
                  <th>Güven</th>
                  <th>İstatistik</th>
                  <th>Doğrulama</th>
                  <th>Aksiyon</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <strong>{item.fullName}</strong>
                      <small>
                        {item.email} · {item.phone || "Telefon yok"}
                      </small>
                    </td>
                    <td>
                      <StatusPill value={item.role || "User"} />
                    </td>
                    <td>{item.trustScore}/100 · {Number(item.rating ?? 0).toFixed(1)} puan</td>
                    <td>
                      {item.createdEventCount} oluşturdu · {item.joinedEventCount} katıldı
                    </td>
                    <td>
                      <span className="stacked-pills">
                        <StatusPill value={item.isEmailVerified ? "E-posta onaylı" : "E-posta bekliyor"} />
                        <StatusPill value={item.isOnboardingCompleted ? "Profil tamam" : "Profil eksik"} />
                      </span>
                    </td>
                    <td>
                      <button className="danger-button" disabled={busyId === item.id || item.role?.toLowerCase() === "admin"} onClick={() => blockUser(item)}>
                        {busyId === item.id ? "İşleniyor" : "Blokla"}
                      </button>
                      <button disabled={busyId === item.id} onClick={() => void adjustTrust(item, 5)}>+5</button>
                      <button disabled={busyId === item.id} onClick={() => void adjustTrust(item, -5)}>-5</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data.items.length === 0 ? <EmptyState title="Kullanıcı yok" description="Bu sayfada gösterilecek kullanıcı bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function VenuesPage() {
  const [status, setStatus] = useState("");
  const loader = useCallback((page: number) => api.venues(page, pageSize, status || undefined), [status]);
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [status]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [actionMessage, setActionMessage] = useState("");
  const [rejectingVenue, setRejectingVenue] = useState<VenueItem | null>(null);

  useEffect(() => {
    setPage(1);
  }, [status, setPage]);

  async function approveVenue(venue: VenueItem) {
    setBusyId(venue.id);
    setActionMessage("");
    try {
      await api.approveVenue(venue.id);
      setActionMessage(`${venue.name} onaylandı.`);
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  async function rejectVenue(reason: string) {
    if (!rejectingVenue) {
      return;
    }

    setBusyId(rejectingVenue.id);
    setActionMessage("");
    try {
      await api.rejectVenue(rejectingVenue.id, reason);
      setActionMessage(`${rejectingVenue.name} reddedildi.`);
      setRejectingVenue(null);
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <Panel title="Mekanlar" subtitle="Mekan başvurularını inceleyin, belge durumunu kontrol edin ve onay/red verin.">
      <div className="toolbar">
        <label>
          Onay durumu
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tümü</option>
            <option value="Draft">Taslak</option>
            <option value="PendingReview">İnceleme bekliyor</option>
            <option value="Approved">Onaylandı</option>
            <option value="Rejected">Reddedildi</option>
            <option value="Suspended">Askıya alındı</option>
          </select>
        </label>
      </div>
      {actionMessage ? <div className="alert info">{actionMessage}</div> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Mekanlar yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="cards-grid">
            {data.items.map((venue) => (
              <article className="venue-card" key={venue.id}>
                <div className="venue-image">{venue.imageUrl ? <img src={venue.imageUrl} alt={venue.name} /> : <span>{venue.name.slice(0, 2).toUpperCase()}</span>}</div>
                <div className="venue-body">
                  <div className="card-title-row">
                    <h3>{venue.name}</h3>
                    <StatusPill value={venue.approvalStatus} />
                  </div>
                  <p>{venue.type} · {venue.city}/{venue.district}</p>
                  <p className="muted">{venue.address}</p>
                  <div className="venue-meta">
                    <span>{formatMoney(venue.pricePerHour)} / saat</span>
                    <span>{Number(venue.rating ?? 0).toFixed(1)} puan</span>
                    <span>{venue.hasOwnershipProof ? "Belge var" : "Belge yok"}</span>
                  </div>
                  {venue.hasOwnershipProof ? <p className="muted">Belge: {venue.ownershipProofDocumentType || "OwnershipProof"} · Son gecerlilik: {venue.ownershipProofExpiresAt ? formatDate(venue.ownershipProofExpiresAt) : "Belirtilmedi"}</p> : null}
                  {venue.ownershipProofUrl ? (
                    <button className="link-button" onClick={() => void api.openVenueOwnershipProof(venue.id)}>
                      Sahiplik belgesini aç
                    </button>
                  ) : null}
                  {venue.verificationNote ? <p className="note">{venue.verificationNote}</p> : null}
                  <div className="actions">
                    <button disabled={busyId === venue.id || venue.approvalStatus === "Approved"} onClick={() => approveVenue(venue)}>
                      {busyId === venue.id ? "İşleniyor" : "Onayla"}
                    </button>
                    <button className="danger-button" disabled={busyId === venue.id || venue.approvalStatus === "Rejected"} onClick={() => setRejectingVenue(venue)}>
                      Reddet
                    </button>
                  </div>
                </div>
              </article>
            ))}
          </div>
          {data.items.length === 0 ? <EmptyState title="Mekan yok" description="Seçili filtrede gösterilecek mekan bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
      {rejectingVenue ? (
        <RejectModal venue={rejectingVenue} busy={busyId === rejectingVenue.id} onCancel={() => setRejectingVenue(null)} onSubmit={rejectVenue} />
      ) : null}
    </Panel>
  );
}

function RejectModal({
  venue,
  busy,
  onCancel,
  onSubmit
}: {
  venue: VenueItem;
  busy: boolean;
  onCancel: () => void;
  onSubmit: (reason: string) => void;
}) {
  const [reason, setReason] = useState("");

  return (
    <div className="modal-backdrop" role="presentation">
      <form
        className="modal"
        onSubmit={(event) => {
          event.preventDefault();
          onSubmit(reason.trim());
        }}
      >
        <h2>Mekan reddi</h2>
        <p>
          <strong>{venue.name}</strong> için red gerekçesi girin. Bu bilgi backend tarafından doğrulanır ve işlem kayda geçer.
        </p>
        <textarea value={reason} onChange={(event) => setReason(event.target.value)} minLength={3} required placeholder="Örn: Sahiplik belgesi okunamıyor." />
        <div className="modal-actions">
          <button type="button" onClick={onCancel}>
            Vazgeç
          </button>
          <button className="danger-button" disabled={busy || reason.trim().length < 3}>
            {busy ? "Reddediliyor..." : "Reddet"}
          </button>
        </div>
      </form>
    </div>
  );
}

function motorSessionLabel(status: string): string {
  switch (status?.toLowerCase()) {
    case "scheduled": return "Planlandı";
    case "briefing": return "Brifing";
    case "inprogress": return "Sürüşte";
    case "atreststop": return "Molada";
    case "completed": return "Tamamlandı";
    case "cancelled": return "İptal";
    default: return status || "—";
  }
}

function EventsPage() {
  const loader = useCallback((page: number) => api.events(page, pageSize), []);
  const { page, setPage, state, error, data, reload } = usePagedData(loader);
  const [expandedMotorEventId, setExpandedMotorEventId] = useState<string | null>(null);

  return (
    <Panel title="Etkinlikler" subtitle="Etkinlik kapasitesi, tarihleri, katılımcı doluluğu ve yayın durumunu takip edin.">
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Etkinlikler yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Etkinlik</th>
                  <th>Konum</th>
                  <th>Tarih</th>
                  <th>Katılım</th>
                  <th>Ücret</th>
                  <th>Durum</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((event) => {
                  const motor = event.motorRideDetails;
                  const isMotorExpanded = expandedMotorEventId === event.id;
                  return (
                    <Fragment key={event.id}>
                      <tr>
                        <td>
                          <strong>{event.title}</strong>
                          <small>
                            {event.categoryName}
                            {motor ? (
                              <span className="status-pill status-pill--info" style={{ marginLeft: 6 }}>Motor</span>
                            ) : null}
                            {" · "}{event.organizerName} ({Number(event.organizerRating ?? 0).toFixed(1)})
                          </small>
                          {motor ? (
                            <div style={{ marginTop: 6 }}>
                              <button
                                type="button"
                                className="link-button"
                                onClick={() => setExpandedMotorEventId(isMotorExpanded ? null : event.id)}
                              >
                                {isMotorExpanded ? "Motor detayını gizle" : "Motor detayını göster"}
                              </button>
                            </div>
                          ) : null}
                        </td>
                        <td>{event.city}/{event.district}<small>{event.locationName}</small></td>
                        <td>{formatDate(event.startDate)}<small>{formatDate(event.endDate)}</small></td>
                        <td>
                          {event.currentParticipants}/{event.maxParticipants}
                          <small>{event.remainingParticipantCount} boş · {event.waitlistCount ?? 0} bekleme</small>
                          {motor ? <small>Max {motor.maxRiders} sürücü</small> : null}
                        </td>
                        <td>{formatMoney(event.pricePerPerson)}</td>
                        <td>
                          <span className="stacked-pills">
                            <StatusPill value={event.status} />
                            <StatusPill value={event.requiresApproval ? "Onaylı katılım" : "Açık katılım"} />
                            {motor ? <StatusPill value={motorSessionLabel(motor.sessionStatus)} /> : null}
                          </span>
                        </td>
                      </tr>
                      {motor && isMotorExpanded ? (
                        <tr>
                          <td colSpan={6}>
                            <div className="motor-ride-admin-detail">
                              <strong>Rota:</strong> {motor.startLabel} → {motor.endLabel} ({Number(motor.totalDistanceKm).toFixed(1)} km, ~{motor.estimatedDurationMinutes} dk)
                              <br />
                              <strong>Oturum:</strong> {motorSessionLabel(motor.sessionStatus)} · Max {motor.maxRiders} sürücü / {motor.maxTotalPeople} kişi
                              {motor.restStops.length > 0 ? (
                                <>
                                  <br />
                                  <strong>Molalar:</strong> {motor.restStops.map((s) => s.name).join(" · ")}
                                </>
                              ) : null}
                            </div>
                          </td>
                        </tr>
                      ) : null}
                    </Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
          {data.items.length === 0 ? <EmptyState title="Etkinlik yok" description="Bu sayfada gösterilecek etkinlik bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

const motorRideFilters = [
  { key: "", label: "Tümü" },
  { key: "Active", label: "Aktif" },
  { key: "Scheduled", label: "Planlandı" },
  { key: "Completed", label: "Tamamlandı" },
  { key: "Cancelled", label: "İptal" }
] as const;

function buildMotorMapEmbedUrl(live: MotorRideLiveStatus, pings: MotorRideLocationPing[] = []): string | null {
  const points: Array<[number, number]> = [
    [Number(live.detail.startLongitude), Number(live.detail.startLatitude)],
    [Number(live.detail.endLongitude), Number(live.detail.endLatitude)]
  ];

  for (const stop of live.detail.restStops ?? []) {
    points.push([Number(stop.longitude), Number(stop.latitude)]);
  }

  for (const participant of live.participants) {
    if (participant.latitude != null && participant.longitude != null) {
      points.push([Number(participant.longitude), Number(participant.latitude)]);
    }
  }

  for (const ping of pings.slice(0, 100)) {
    points.push([Number(ping.longitude), Number(ping.latitude)]);
  }

  if (points.length === 0) {
    return null;
  }

  const lngs = points.map((point) => point[0]);
  const lats = points.map((point) => point[1]);
  const pad = 0.03;
  const bbox = [
    Math.min(...lngs) - pad,
    Math.min(...lats) - pad,
    Math.max(...lngs) + pad,
    Math.max(...lats) + pad
  ].join("%2C");

  return `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik`;
}

function googleMapsDirectionsUrl(startLabel: string, endLabel: string, startLat: number, startLng: number, endLat: number, endLng: number) {
  return `https://www.google.com/maps/dir/?api=1&origin=${startLat},${startLng}&destination=${endLat},${endLng}&travelmode=driving`;
}

function MotorRidesPage() {
  const [sessionFilter, setSessionFilter] = useState("");
  const [rideStats, setRideStats] = useState<AdminMotorRideStats | null>(null);
  const [selectedEventId, setSelectedEventId] = useState<string | null>(null);
  const [liveStatus, setLiveStatus] = useState<MotorRideLiveStatus | null>(null);
  const [participants, setParticipants] = useState<MotorRideParticipantProfile[]>([]);
  const [locationPings, setLocationPings] = useState<MotorRideLocationPing[]>([]);
  const [geofenceEvents, setGeofenceEvents] = useState<MotorRideGeofenceEvent[]>([]);
  const [detailState, setDetailState] = useState<LoadState>("idle");
  const [detailError, setDetailError] = useState("");
  const [actionMessage, setActionMessage] = useState("");
  const [busyAction, setBusyAction] = useState<string | null>(null);

  const loader = useCallback(
    (page: number) => api.motorRides(page, pageSize, sessionFilter || undefined),
    [sessionFilter]
  );
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [sessionFilter]);

  const loadStats = useCallback(async () => {
    try {
      const stats = await api.motorRideStats();
      setRideStats(stats);
    } catch {
      setRideStats(null);
    }
  }, []);

  const loadDetail = useCallback(async (eventId: string) => {
    setDetailState("loading");
    setDetailError("");
    try {
      const [live, profiles, pings, geofences] = await Promise.all([
        api.motorRideLive(eventId),
        api.motorRideParticipants(eventId),
        api.motorRideLocationPings(eventId),
        api.motorRideGeofenceEvents(eventId)
      ]);
      setLiveStatus(live);
      setParticipants(profiles);
      setLocationPings(pings);
      setGeofenceEvents(geofences);
      setDetailState("success");
    } catch (err) {
      setDetailError(getErrorMessage(err));
      setLiveStatus(null);
      setParticipants([]);
      setLocationPings([]);
      setGeofenceEvents([]);
      setDetailState("error");
    }
  }, []);

  useEffect(() => {
    void loadStats();
  }, [loadStats]);

  useEffect(() => {
    setPage(1);
  }, [sessionFilter, setPage]);

  useEffect(() => {
    if (!selectedEventId) {
      setLiveStatus(null);
      setParticipants([]);
      setDetailState("idle");
      return;
    }

    void loadDetail(selectedEventId);
  }, [selectedEventId, loadDetail]);

  useEffect(() => {
    if (!selectedEventId || !liveStatus) {
      return;
    }

    const normalized = liveStatus.sessionStatus.toLowerCase();
    const isActive = normalized === "briefing" || normalized === "inprogress" || normalized === "atreststop";
    if (!isActive) {
      return;
    }

    const timer = window.setInterval(() => {
      void loadDetail(selectedEventId);
    }, 15000);

    return () => window.clearInterval(timer);
  }, [selectedEventId, liveStatus?.sessionStatus, loadDetail]);

  async function completeRide(eventId: string, force: boolean) {
    const message = force
      ? "Sürüş zorla tamamlansın mı? Tüm sürücüler bitişe ulaşmamış olsa bile oturum kapanır."
      : "Motor sürüşü tamamlansın mı?";
    if (!window.confirm(message)) {
      return;
    }

    setBusyAction(`${eventId}-complete`);
    setActionMessage("");
    try {
      await api.completeMotorRide(eventId, force);
      setActionMessage(force ? "Sürüş zorla tamamlandı." : "Sürüş tamamlandı.");
      reload();
      void loadStats();
      if (selectedEventId === eventId) {
        void loadDetail(eventId);
      }
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyAction(null);
    }
  }

  async function cancelRide(eventId: string) {
    if (!window.confirm("Motor sürüşü iptal edilsin mi?")) {
      return;
    }

    setBusyAction(`${eventId}-cancel`);
    setActionMessage("");
    try {
      await api.cancelMotorRide(eventId);
      setActionMessage("Sürüş iptal edildi.");
      reload();
      void loadStats();
      if (selectedEventId === eventId) {
        void loadDetail(eventId);
      }
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyAction(null);
    }
  }

  const mapUrl = liveStatus ? buildMotorMapEmbedUrl(liveStatus, locationPings) : null;
  const selectedEvent = data?.items.find((item) => item.id === selectedEventId) ?? null;
  const motorDetail = selectedEvent?.motorRideDetails ?? liveStatus?.detail;

  return (
    <Panel title="Motor Sürüşleri" subtitle="Aktif sürüşleri izleyin, katılımcı profillerini görün ve operasyon aksiyonları alın.">
      {rideStats ? (
        <div className="motor-ride-stats-row">
          <div className="mini-stat"><span>Toplam</span><strong>{rideStats.totalMotorEvents}</strong></div>
          <div className="mini-stat"><span>Aktif</span><strong>{rideStats.activeRides}</strong></div>
          <div className="mini-stat"><span>Planlandı</span><strong>{rideStats.scheduledRides}</strong></div>
          <div className="mini-stat"><span>Tamamlandı</span><strong>{rideStats.completedRides}</strong></div>
          <div className="mini-stat"><span>İptal</span><strong>{rideStats.cancelledRides}</strong></div>
        </div>
      ) : null}

      <div className="toolbar">
        <div className="filter-tabs">
          {motorRideFilters.map((filter) => (
            <button
              key={filter.key || "all"}
              type="button"
              className={sessionFilter === filter.key ? "filter-tab active" : "filter-tab"}
              onClick={() => setSessionFilter(filter.key)}
            >
              {filter.label}
            </button>
          ))}
        </div>
        <button type="button" className="secondary-button" onClick={() => { reload(); void loadStats(); }}>
          <span className="material-symbols-rounded">refresh</span>
          Yenile
        </button>
      </div>

      {actionMessage ? <p className="inline-message">{actionMessage}</p> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Motor sürüşleri yükleniyor...</div> : null}

      {state === "success" && data ? (
        <div className="motor-rides-layout">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Etkinlik</th>
                  <th>Rota</th>
                  <th>Tarih</th>
                  <th>Katılım</th>
                  <th>Oturum</th>
                  <th>İşlem</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((event) => {
                  const motor = event.motorRideDetails;
                  const isSelected = selectedEventId === event.id;
                  return (
                    <tr key={event.id} className={isSelected ? "row-selected" : undefined}>
                      <td>
                        <strong>{event.title}</strong>
                        <small>{event.organizerName} · {event.city}/{event.district}</small>
                      </td>
                      <td>
                        {motor ? (
                          <>
                            {motor.startLabel} → {motor.endLabel}
                            <small>{Number(motor.totalDistanceKm).toFixed(1)} km · ~{motor.estimatedDurationMinutes} dk</small>
                          </>
                        ) : "—"}
                      </td>
                      <td>{formatDate(event.startDate)}</td>
                      <td>
                        {event.currentParticipants}/{event.maxParticipants}
                        {motor ? <small>Max {motor.maxRiders} sürücü</small> : null}
                      </td>
                      <td>
                        {motor ? <StatusPill value={motorSessionLabel(motor.sessionStatus)} /> : "—"}
                      </td>
                      <td>
                        <button
                          type="button"
                          className="link-button"
                          onClick={() => setSelectedEventId(isSelected ? null : event.id)}
                        >
                          {isSelected ? "Kapat" : "Detay"}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            {data.items.length === 0 ? <EmptyState title="Motor sürüşü yok" description="Seçilen filtreye uygun sürüş bulunamadı." /> : null}
            <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
          </div>

          {selectedEventId && selectedEvent ? (
            <aside className="motor-ride-detail-panel">
              <div className="panel-header">
                <div>
                  <h3>{selectedEvent.title}</h3>
                  <p>{motorDetail ? `${motorDetail.startLabel} → ${motorDetail.endLabel}` : "Motor detayı"}</p>
                </div>
                <button type="button" className="ghost-button" onClick={() => void loadDetail(selectedEventId)}>
                  <span className="material-symbols-rounded">refresh</span>
                </button>
              </div>

              {detailState === "error" ? <ErrorBanner message={detailError} onRetry={() => void loadDetail(selectedEventId)} /> : null}
              {detailState === "loading" ? <div className="table-skeleton">Canlı durum yükleniyor...</div> : null}

              {detailState === "success" && liveStatus ? (
                <>
                  <div className="motor-ride-live-summary">
                    <StatusPill value={motorSessionLabel(liveStatus.sessionStatus)} />
                    <span>{liveStatus.approvedRiderCount} sürücü</span>
                    <span>{liveStatus.atRestStopCount} molada</span>
                    <span>{liveStatus.completedCount} bitirdi</span>
                    {liveStatus.sessionStartedAt ? <span>Başlangıç: {formatDate(liveStatus.sessionStartedAt)}</span> : null}
                  </div>

                  <div className="motor-ride-admin-actions">
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={busyAction === `${selectedEventId}-complete`}
                      onClick={() => void completeRide(selectedEventId, false)}
                    >
                      Tamamla
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={busyAction === `${selectedEventId}-complete`}
                      onClick={() => void completeRide(selectedEventId, true)}
                    >
                      Zorla tamamla
                    </button>
                    <button
                      type="button"
                      className="danger-button"
                      disabled={busyAction === `${selectedEventId}-cancel`}
                      onClick={() => void cancelRide(selectedEventId)}
                    >
                      İptal et
                    </button>
                    {liveStatus.detail ? (
                      <a
                        className="link-button"
                        href={googleMapsDirectionsUrl(
                          liveStatus.detail.startLabel,
                          liveStatus.detail.endLabel,
                          Number(liveStatus.detail.startLatitude),
                          Number(liveStatus.detail.startLongitude),
                          Number(liveStatus.detail.endLatitude),
                          Number(liveStatus.detail.endLongitude)
                        )}
                        target="_blank"
                        rel="noreferrer"
                      >
                        Google Maps
                      </a>
                    ) : null}
                  </div>

                  {mapUrl ? (
                    <iframe title="Motor sürüş haritası" className="motor-ride-map" src={mapUrl} loading="lazy" />
                  ) : null}

                  <h4>Katılımcı profilleri</h4>
                  <div className="table-wrap compact">
                    <table>
                      <thead>
                        <tr>
                          <th>Sürücü</th>
                          <th>Motor</th>
                          <th>Deneyim</th>
                          <th>Durum</th>
                          <th>Konum</th>
                        </tr>
                      </thead>
                      <tbody>
                        {participants.map((profile) => {
                          const liveParticipant = liveStatus.participants.find((item) => item.userId === profile.userId);
                          return (
                            <tr key={profile.id}>
                              <td>
                                <strong>{profile.fullName}</strong>
                                <small>
                                  {profile.briefingAcknowledged ? "Brifing OK" : "Brifing bekliyor"}
                                  {profile.gearConfirmed ? " · Ekipman OK" : ""}
                                </small>
                              </td>
                              <td>
                                {profile.motorcycleBrand} {profile.motorcycleModel}
                                <small>{profile.engineCc} cc · {profile.bikeType}{profile.pillionCount > 0 ? ` · +${profile.pillionCount} yolcu` : ""}</small>
                              </td>
                              <td>{profile.experienceYears} yıl{profile.hasIntercom ? " · İnterkom" : ""}</td>
                              <td>
                                {profile.hasReachedEnd ? "Bitirdi" : liveParticipant?.currentRestStopName ?? "Sürüşte"}
                              </td>
                              <td>
                                {profile.lastLatitude != null && profile.lastLongitude != null ? (
                                  <>
                                    {Number(profile.lastLatitude).toFixed(5)}, {Number(profile.lastLongitude).toFixed(5)}
                                    <small>{formatDate(profile.lastLocationAt)}</small>
                                  </>
                                ) : "—"}
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                    {participants.length === 0 ? <EmptyState title="Katılımcı yok" description="Onaylı motor profili bulunamadı." /> : null}
                  </div>

                  <h4>Geofence olayları ({geofenceEvents.length})</h4>
                  <div className="table-wrap compact">
                    <table>
                      <thead>
                        <tr>
                          <th>Sürücü</th>
                          <th>Olay</th>
                          <th>Mola</th>
                          <th>Zaman</th>
                        </tr>
                      </thead>
                      <tbody>
                        {geofenceEvents.slice(0, 20).map((item) => (
                          <tr key={item.id}>
                            <td>{item.fullName}</td>
                            <td>{item.eventType}</td>
                            <td>{item.restStopName ?? "—"}</td>
                            <td>{formatDate(item.occurredAt)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                    {geofenceEvents.length === 0 ? <EmptyState title="Geofence kaydı yok" description="Henüz mola veya rota sapması kaydı yok." /> : null}
                  </div>

                  <p className="muted">Konum geçmişi: {locationPings.length} ping (haritada son 100 nokta)</p>
                </>
              ) : null}
            </aside>
          ) : null}
        </div>
      ) : null}
    </Panel>
  );
}

const footActivityFilters = [
  { key: "", label: "Tümü" },
  { key: "Active", label: "Aktif" },
  { key: "Scheduled", label: "Planlandı" },
  { key: "Completed", label: "Tamamlandı" },
  { key: "Cancelled", label: "İptal" }
] as const;

function buildFootMapEmbedUrl(live: FootActivityLiveStatus, pings: FootActivityLocationPing[] = []): string | null {
  const points: Array<[number, number]> = [
    [Number(live.detail.startLongitude), Number(live.detail.startLatitude)],
    [Number(live.detail.endLongitude), Number(live.detail.endLatitude)]
  ];

  for (const stop of live.detail.restStops ?? []) {
    points.push([Number(stop.longitude), Number(stop.latitude)]);
  }

  for (const participant of live.participants) {
    if (participant.latitude != null && participant.longitude != null) {
      points.push([Number(participant.longitude), Number(participant.latitude)]);
    }
  }

  for (const ping of pings.slice(0, 100)) {
    points.push([Number(ping.longitude), Number(ping.latitude)]);
  }

  if (points.length === 0) {
    return null;
  }

  const lngs = points.map((point) => point[0]);
  const lats = points.map((point) => point[1]);
  const pad = 0.03;
  const bbox = [
    Math.min(...lngs) - pad,
    Math.min(...lats) - pad,
    Math.max(...lngs) + pad,
    Math.max(...lats) + pad
  ].join("%2C");

  return `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik`;
}

function footSessionLabel(status: string): string {
  return motorSessionLabel(status);
}

function FootActivitiesPage() {
  const [sessionFilter, setSessionFilter] = useState("");
  const [stats, setStats] = useState<AdminFootActivityStats | null>(null);
  const [selectedEventId, setSelectedEventId] = useState<string | null>(null);
  const [liveStatus, setLiveStatus] = useState<FootActivityLiveStatus | null>(null);
  const [participants, setParticipants] = useState<FootActivityParticipantProfile[]>([]);
  const [locationPings, setLocationPings] = useState<FootActivityLocationPing[]>([]);
  const [geofenceEvents, setGeofenceEvents] = useState<FootActivityGeofenceEvent[]>([]);
  const [detailState, setDetailState] = useState<LoadState>("idle");
  const [detailError, setDetailError] = useState("");
  const [actionMessage, setActionMessage] = useState("");
  const [busyAction, setBusyAction] = useState<string | null>(null);

  const loader = useCallback(
    (page: number) => api.footActivities(page, pageSize, sessionFilter || undefined),
    [sessionFilter]
  );
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [sessionFilter]);

  const loadStats = useCallback(async () => {
    try {
      setStats(await api.footActivityStats());
    } catch {
      setStats(null);
    }
  }, []);

  const loadDetail = useCallback(async (eventId: string) => {
    setDetailState("loading");
    setDetailError("");
    try {
      const [live, profiles, pings, geofences] = await Promise.all([
        api.footActivityLive(eventId),
        api.footActivityParticipants(eventId),
        api.footActivityLocationPings(eventId),
        api.footActivityGeofenceEvents(eventId)
      ]);
      setLiveStatus(live);
      setParticipants(profiles);
      setLocationPings(pings);
      setGeofenceEvents(geofences);
      setDetailState("success");
    } catch (err) {
      setDetailError(getErrorMessage(err));
      setLiveStatus(null);
      setParticipants([]);
      setLocationPings([]);
      setGeofenceEvents([]);
      setDetailState("error");
    }
  }, []);

  useEffect(() => { void loadStats(); }, [loadStats]);
  useEffect(() => { setPage(1); }, [sessionFilter, setPage]);
  useEffect(() => {
    if (!selectedEventId) {
      setLiveStatus(null);
      setParticipants([]);
      setDetailState("idle");
      return;
    }
    void loadDetail(selectedEventId);
  }, [selectedEventId, loadDetail]);

  async function completeSession(eventId: string, force: boolean) {
    if (!window.confirm(force ? "Etkinlik zorla tamamlansın mı?" : "Etkinlik tamamlansın mı?")) return;
    setBusyAction(`${eventId}-complete`);
    try {
      await api.completeFootActivity(eventId, force);
      setActionMessage("Etkinlik tamamlandı.");
      reload();
      void loadStats();
      if (selectedEventId === eventId) void loadDetail(eventId);
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyAction(null);
    }
  }

  async function cancelSession(eventId: string) {
    if (!window.confirm("Etkinlik iptal edilsin mi?")) return;
    setBusyAction(`${eventId}-cancel`);
    try {
      await api.cancelFootActivity(eventId);
      setActionMessage("Etkinlik iptal edildi.");
      reload();
      void loadStats();
      if (selectedEventId === eventId) void loadDetail(eventId);
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyAction(null);
    }
  }

  const mapUrl = liveStatus ? buildFootMapEmbedUrl(liveStatus, locationPings) : null;
  const selectedEvent = data?.items.find((item) => item.id === selectedEventId) ?? null;
  const footDetail = selectedEvent?.footActivityDetails ?? liveStatus?.detail;

  return (
    <Panel title="Yürüyüş/Koşu" subtitle="Aktif oturumları izleyin ve yönetin.">
      {stats ? (
        <div className="motor-ride-stats-row">
          <div className="mini-stat"><span>Toplam</span><strong>{stats.totalFootEvents}</strong></div>
          <div className="mini-stat"><span>Aktif</span><strong>{stats.activeSessions}</strong></div>
          <div className="mini-stat"><span>Yürüyüş</span><strong>{stats.walkEvents}</strong></div>
          <div className="mini-stat"><span>Koşu</span><strong>{stats.runEvents}</strong></div>
        </div>
      ) : null}
      <div className="toolbar">
        <div className="filter-tabs">
          {footActivityFilters.map((filter) => (
            <button key={filter.key || "all"} type="button" className={sessionFilter === filter.key ? "filter-tab active" : "filter-tab"} onClick={() => setSessionFilter(filter.key)}>
              {filter.label}
            </button>
          ))}
        </div>
        <button type="button" className="secondary-button" onClick={() => { reload(); void loadStats(); }}>Yenile</button>
      </div>
      {actionMessage ? <p className="inline-message">{actionMessage}</p> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Yükleniyor...</div> : null}
      {state === "success" && data ? (
        <div className="motor-rides-layout">
          <div className="table-wrap">
            <table>
              <thead><tr><th>Etkinlik</th><th>Mod</th><th>Oturum</th><th>İşlem</th></tr></thead>
              <tbody>
                {data.items.map((event) => {
                  const foot = event.footActivityDetails;
                  const isSelected = selectedEventId === event.id;
                  return (
                    <tr key={event.id} className={isSelected ? "row-selected" : undefined}>
                      <td><strong>{event.title}</strong><small>{event.organizerName}</small></td>
                      <td>{foot?.mode ?? "-"}</td>
                      <td>{foot ? <StatusPill value={footSessionLabel(foot.sessionStatus)} /> : "-"}</td>
                      <td><button type="button" className="link-button" onClick={() => setSelectedEventId(isSelected ? null : event.id)}>{isSelected ? "Kapat" : "Detay"}</button></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
          </div>
          {selectedEventId && selectedEvent ? (
            <aside className="motor-ride-detail-panel">
              <h3>{selectedEvent.title}</h3>
              {detailState === "success" && liveStatus ? (
                <>
                  <StatusPill value={footSessionLabel(liveStatus.sessionStatus)} />
                  <div className="motor-ride-admin-actions">
                    <button type="button" className="secondary-button" onClick={() => void completeSession(selectedEventId, false)}>Tamamla</button>
                    <button type="button" className="secondary-button" onClick={() => void completeSession(selectedEventId, true)}>Zorla</button>
                    <button type="button" className="danger-button" onClick={() => void cancelSession(selectedEventId)}>İptal</button>
                  </div>
                  {mapUrl ? <iframe title="Harita" className="motor-ride-map" src={mapUrl} loading="lazy" /> : null}
                  <p>{liveStatus.approvedParticipantCount} katılımcı, {liveStatus.completedCount} bitirdi</p>
                  <div className="table-wrap compact">
                    <table>
                      <thead><tr><th>Katılımcı</th><th>Fitness</th><th>Tempo</th></tr></thead>
                      <tbody>
                        {participants.map((profile) => (
                          <tr key={profile.id}>
                            <td>{profile.fullName}</td>
                            <td>{profile.fitnessLevel}</td>
                            <td>{profile.preferredPace}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              ) : detailState === "loading" ? <div className="table-skeleton">Detay yükleniyor...</div> : null}
            </aside>
          ) : null}
        </div>
      ) : null}
    </Panel>
  );
}

function PaymentsPage() {
  const loader = useCallback((page:number) => api.paymentTransactions(page,pageSize),[]);
  const { page,setPage,state,error,data,reload } = usePagedData<AdminPaymentTransaction>(loader);
  const [detail,setDetail]=useState<AdminPaymentDetail|null>(null);
  async function openDetail(id:string){setDetail(await api.paymentTransaction(id));}
  async function refreshProvider(){if(detail)setDetail(await api.refreshPaymentTransaction(detail.transaction.id));}
  return <Panel title="Odeme Hareketleri" subtitle="Rezervasyon tahsilatlarini, iadeleri ve saglayici referanslarini izleyin.">
    {error ? <ErrorBanner message={error} onRetry={reload}/> : null}
    {state==="loading" ? <div className="table-skeleton">Odemeler yukleniyor...</div> : null}
    {data ? <><div className="table-wrap"><table><thead><tr><th>Mekan</th><th>Kullanici</th><th>Tutar</th><th>Durum</th><th>Saglayici</th><th>Tarih</th><th>Detay</th></tr></thead><tbody>{data.items.map(x=><tr key={x.id}><td>{x.venueName}</td><td>{x.userFullName}</td><td>{formatMoney(x.amount)}</td><td><StatusPill value={x.status}/></td><td>{x.provider}</td><td>{formatDate(x.createdAt)}</td><td><button onClick={()=>void openDetail(x.id)}>Ac</button></td></tr>)}</tbody></table></div><Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage}/></> : null}
    {detail?<div className="detail-card"><h3>Rezervasyon odeme detayi</h3><p>Rezervasyon: {detail.transaction.reservationId}</p><p>Durum: {detail.reservationStatus} / {detail.paymentStatus}</p><p>Toplam: {formatMoney(detail.totalAmount)} · Iade: {formatMoney(detail.refundedAmount)}</p>{detail.transaction.provider==="TRPOS"?<button onClick={()=>void refreshProvider()}>TRPOS Durumunu Yenile</button>:null}<h4>Hareketler</h4>{detail.relatedTransactions.map(x=><div key={x.id}><p>{formatDate(x.createdAt)} · {x.status} · {formatMoney(x.amount)} · Islem: {x.providerTransactionId||"-"} · Siparis: {x.providerOrderId||"-"}</p>{x.failureReason?<p className="note">Hata: {x.failureReason}</p>:null}{x.providerResponseJson?<pre>{x.providerResponseJson}</pre>:null}</div>)}<h4>Rezervasyon gecmisi</h4>{detail.reservationHistory.map((x,i)=><p key={`${x.createdAt}-${i}`}>{formatDate(x.createdAt)} · {x.operationType} · {x.note}</p>)}</div>:null}
  </Panel>;
}

function TrustPage() {
  const [status,setStatus]=useState("Open"); const loader=useCallback((page:number)=>api.trustAppeals(page,pageSize,status),[status]);
  const {page,setPage,state,error,data,reload}=usePagedData<TrustScoreAppeal>(loader,[status]);
  async function resolve(id:string,next:string){await api.resolveTrustAppeal(id,next,"Admin panel incelemesi");reload();}
  return <Panel title="Guven Merkezi" subtitle="No-show itirazlarini inceleyin ve kullanici guven puanlarini yonetin.">
    <div className="filters"><select value={status} onChange={e=>setStatus(e.target.value)}><option value="Open">Acik</option><option value="Approved">Onaylandi</option><option value="Rejected">Reddedildi</option></select></div>
    {error?<ErrorBanner message={error} onRetry={reload}/>:null}{state==="loading"?<div className="table-skeleton">Itirazlar yukleniyor...</div>:null}
    {data?<><div className="table-wrap"><table><thead><tr><th>Kullanici</th><th>Aciklama</th><th>Durum</th><th>Tarih</th><th>Islem</th></tr></thead><tbody>{data.items.map(x=><tr key={x.id}><td>{x.userFullName}</td><td>{x.reason}</td><td><StatusPill value={x.status}/></td><td>{formatDate(x.createdAt)}</td><td><button onClick={()=>void resolve(x.id,"Approved")}>Onayla</button> <button className="danger-button" onClick={()=>void resolve(x.id,"Rejected")}>Reddet</button></td></tr>)}</tbody></table></div><Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage}/></>:null}
  </Panel>;
}

function ReservationsPage() {
  const loader = useCallback((page: number) => api.reservations(page, pageSize), []);
  const { page, setPage, state, error, data, reload } = usePagedData(loader);

  const totals = useMemo(() => {
    const items = data?.items ?? [];
    return items.reduce(
      (acc, item) => {
        acc.total += item.totalAmount;
        acc.deposit += item.depositAmount;
        acc.remaining += item.remainingAmount;
        return acc;
      },
      { total: 0, deposit: 0, remaining: 0 }
    );
  }, [data]);

  return (
    <Panel title="Rezervasyonlar" subtitle="Rezervasyon, ödeme ve depozito durumlarını izleyin.">
      {data ? (
        <div className="summary-strip">
          <span>Bu sayfa toplamı: {formatMoney(totals.total)}</span>
          <span>Depozito: {formatMoney(totals.deposit)}</span>
          <span>Kalan: {formatMoney(totals.remaining)}</span>
        </div>
      ) : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Rezervasyonlar yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mekan</th>
                  <th>Zaman</th>
                  <th>Tutar</th>
                  <th>Rezervasyon</th>
                  <th>Ödeme</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((reservation) => (
                  <tr key={reservation.id}>
                    <td>
                      <strong>{reservation.venueName}</strong>
                      <small>{reservation.eventId ? `Etkinlik: ${reservation.eventId}` : "Bağımsız rezervasyon"}</small>
                    </td>
                    <td>{formatDate(reservation.startTime)}<small>{formatDate(reservation.endTime)}</small></td>
                    <td>
                      {formatMoney(reservation.totalAmount)}
                      <small>{formatMoney(reservation.depositAmount)} depozito · {formatMoney(reservation.remainingAmount)} kalan</small>
                    </td>
                    <td>
                      <StatusPill value={reservation.status} />
                    </td>
                    <td>
                      <StatusPill value={reservation.paymentStatus} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data.items.length === 0 ? <EmptyState title="Rezervasyon yok" description="Bu sayfada gösterilecek rezervasyon bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function ComplaintsPage() {
  const [status, setStatus] = useState("");
  const [targetType, setTargetType] = useState("");
  const loader = useCallback((page: number) => api.complaints(page, pageSize, status || undefined, targetType || undefined), [status, targetType]);
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [status, targetType]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [actionMessage, setActionMessage] = useState("");

  useEffect(() => {
    setPage(1);
  }, [status, targetType, setPage]);

  async function updateStatus(complaint: Complaint, nextStatus: string) {
    setBusyId(complaint.id);
    setActionMessage("");
    try {
      await api.updateComplaintStatus(complaint.id, nextStatus);
      setActionMessage(`Şikayet ${nextStatus} olarak güncellendi.`);
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  async function moderateTarget(complaint: Complaint) {
    const reason = window.prompt("Moderasyon gerekçesi", complaint.reason || "Topluluk kuralları ihlali") ?? "";
    if (reason === "") {
      return;
    }

    setBusyId(complaint.id);
    setActionMessage("");
    try {
      if (complaint.targetType === "Post" && complaint.postId) {
        await api.removePost(complaint.postId, reason);
      } else if (complaint.targetType === "Comment" && complaint.postCommentId) {
        await api.removeComment(complaint.postCommentId, reason);
      } else if (complaint.targetType === "Message" && complaint.chatMessageId) {
        await api.removeMessage(complaint.chatMessageId, reason);
      } else if (complaint.targetType === "Club" && complaint.clubId) {
        await api.suspendClub(complaint.clubId, reason);
      } else {
        throw new ApiError("Bu hedef tipi için otomatik moderasyon aksiyonu yok.");
      }

      await api.updateComplaintStatus(complaint.id, "Resolved", "Moderasyon aksiyonu uygulandı.");
      setActionMessage("Hedefe moderasyon aksiyonu uygulandı ve şikayet çözüldü.");
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <Panel title="Şikayetler" subtitle="Kullanıcı raporlarını inceleyin, durumu güncelleyin ve desteklenen hedeflere moderasyon aksiyonu uygulayın.">
      <div className="toolbar">
        <label>
          Durum
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="">Tümü</option>
            <option value="Open">Açık</option>
            <option value="InReview">İncelemede</option>
            <option value="Resolved">Çözüldü</option>
            <option value="Rejected">Reddedildi</option>
          </select>
        </label>
        <label>
          Hedef
          <select value={targetType} onChange={(event) => setTargetType(event.target.value)}>
            <option value="">Tümü</option>
            <option value="User">Kullanıcı</option>
            <option value="Post">Post</option>
            <option value="Comment">Yorum</option>
            <option value="Message">Mesaj</option>
            <option value="Club">Kulüp</option>
            <option value="Event">Etkinlik</option>
            <option value="Venue">Mekan</option>
          </select>
        </label>
      </div>
      {actionMessage ? <div className="alert info">{actionMessage}</div> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Şikayetler yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Şikayet</th>
                  <th>Hedef</th>
                  <th>Açıklama</th>
                  <th>Durum</th>
                  <th>Aksiyon</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((complaint) => {
                  const canModerate = Boolean(
                    (complaint.targetType === "Post" && complaint.postId) ||
                    (complaint.targetType === "Comment" && complaint.postCommentId) ||
                    (complaint.targetType === "Message" && complaint.chatMessageId) ||
                    (complaint.targetType === "Club" && complaint.clubId)
                  );

                  return (
                    <tr key={complaint.id}>
                      <td>
                        <strong>{complaint.reporterFullName}</strong>
                        <small>{formatDate(complaint.createdAt)} · {complaint.reason}</small>
                      </td>
                      <td>
                        <StatusPill value={complaint.targetType} />
                        <small>{complaint.targetSummary || "Hedef detayı yok"}</small>
                      </td>
                      <td>{complaint.description || "Açıklama yok"}</td>
                      <td><StatusPill value={complaint.status} /></td>
                      <td>
                        <div className="inline-actions">
                          <button disabled={busyId === complaint.id || complaint.status === "InReview"} onClick={() => updateStatus(complaint, "InReview")}>
                            İncele
                          </button>
                          <button disabled={busyId === complaint.id || !canModerate || complaint.status === "Resolved"} onClick={() => moderateTarget(complaint)}>
                            Hedefi kaldır
                          </button>
                          <button className="danger-button" disabled={busyId === complaint.id || complaint.status === "Rejected"} onClick={() => updateStatus(complaint, "Rejected")}>
                            Reddet
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          {data.items.length === 0 ? <EmptyState title="Şikayet yok" description="Seçili filtrede gösterilecek rapor bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function AuditLogPage() {
  const [action, setAction] = useState("");
  const [targetType, setTargetType] = useState("");
  const loader = useCallback((page: number) => api.auditLogs(page, pageSize, action || undefined, targetType || undefined), [action, targetType]);
  const { page, setPage, state, error, data, reload } = usePagedData<AdminAuditLog>(loader, [action, targetType]);

  useEffect(() => {
    setPage(1);
  }, [action, targetType, setPage]);

  return (
    <Panel title="Audit Log" subtitle="Admin ve moderasyon işlemlerini zaman, hedef ve gerekçeyle takip edin.">
      <div className="toolbar">
        <label>
          Aksiyon
          <select value={action} onChange={(event) => setAction(event.target.value)}>
            <option value="">Tümü</option>
            <option value="ComplaintStatusUpdated">Şikayet durumu</option>
            <option value="PostRemoved">Post kaldırıldı</option>
            <option value="CommentRemoved">Yorum kaldırıldı</option>
            <option value="MessageRemoved">Mesaj kaldırıldı</option>
            <option value="ClubSuspended">Kulüp kapatıldı</option>
            <option value="VenueApproved">Mekan onaylandı</option>
            <option value="VenueRejected">Mekan reddedildi</option>
            <option value="UserBlocked">Kullanıcı bloklandı</option>
          </select>
        </label>
        <label>
          Hedef
          <select value={targetType} onChange={(event) => setTargetType(event.target.value)}>
            <option value="">Tümü</option>
            <option value="Complaint">Şikayet</option>
            <option value="Post">Post</option>
            <option value="Comment">Yorum</option>
            <option value="Message">Mesaj</option>
            <option value="Club">Kulüp</option>
            <option value="Venue">Mekan</option>
            <option value="User">Kullanıcı</option>
          </select>
        </label>
      </div>
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Audit kayıtları yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Zaman</th>
                  <th>Admin</th>
                  <th>Aksiyon</th>
                  <th>Hedef</th>
                  <th>Özet</th>
                  <th>Gerekçe</th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((item) => (
                  <tr key={item.id}>
                    <td>{formatDate(item.createdAt)}</td>
                    <td>
                      <strong>{item.adminFullName}</strong>
                      <small>{item.adminUserId}</small>
                    </td>
                    <td><StatusPill value={item.action} /></td>
                    <td>
                      {item.targetType}
                      <small>{item.targetId ?? "Hedef yok"}</small>
                    </td>
                    <td>{item.summary}</td>
                    <td>{item.reason || "-"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data.items.length === 0 ? <EmptyState title="Audit kaydı yok" description="Seçili filtrede gösterilecek işlem geçmişi bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function SocialModerationPage() {
  const [scope, setScope] = useState("all");
  const loader = useCallback((page: number) => api.socialFeed(page, pageSize, scope), [scope]);
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [scope]);
  const [selectedPost, setSelectedPost] = useState<Post | null>(null);
  const [actionMessage, setActionMessage] = useState("");
  const [busyPostId, setBusyPostId] = useState<string | null>(null);

  useEffect(() => {
    setPage(1);
  }, [scope, setPage]);

  async function removePost(post: Post) {
    const reason = window.prompt("Kaldırma gerekçesi (opsiyonel):", "Topluluk kuralları ihlali") ?? "";
    if (!window.confirm(`${post.authorFullName} adlı kullanıcının gönderisi kaldırılsın mı?`)) {
      return;
    }

    setBusyPostId(post.id);
    setActionMessage("");
    try {
      await api.removePost(post.id, reason);
      setActionMessage("Gönderi kaldırıldı.");
      if (selectedPost?.id === post.id) {
        setSelectedPost(null);
      }
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyPostId(null);
    }
  }

  return (
    <Panel title="Sosyal İçerik" subtitle="Postları, medya/görselleri, yorumları ve beğenileri tek ekrandan inceleyin.">
      {actionMessage ? <div className="alert info">{actionMessage}</div> : null}
      <div className="toolbar">
        <label>
          Feed kapsamı
          <select value={scope} onChange={(event) => setScope(event.target.value)}>
            <option value="all">Tüm erişilebilir postlar</option>
            <option value="network">Ağım</option>
            <option value="public">Public</option>
          </select>
        </label>
      </div>
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Sosyal içerikler yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="post-grid">
            {data.items.map((post) => (
              <article className="post-card" key={post.id}>
                <div className="card-title-row">
                  <div>
                    <h3>{post.authorFullName}</h3>
                    <p className="muted">{formatDate(post.createdAt)} · {post.visibility}</p>
                  </div>
                  <StatusPill value={post.clubName ? "Kulüp postu" : post.eventTitle ? "Etkinlik postu" : "Kişisel"} />
                </div>
                <p className="post-text">{post.text || "Metin yok"}</p>
                {post.media.length > 0 ? (
                  <div className="media-grid">
                    {post.media.map((media) => (
                      <a href={resolveMediaUrl(media.url)} target="_blank" rel="noreferrer" key={media.id} className="media-tile">
                        {media.type.toLowerCase() === "image" ? <img src={resolveMediaUrl(media.url)} alt="Post medyası" /> : <span>Video</span>}
                      </a>
                    ))}
                  </div>
                ) : (
                  <p className="muted">Görsel/video yok.</p>
                )}
                <div className="summary-strip">
                  <span>{post.likeCount} beğeni</span>
                  <span>{post.commentCount} yorum</span>
                  <span>{post.shareCount} paylaşım</span>
                  <span>{post.saveCount} kayıt</span>
                </div>
                <div className="actions">
                  <button onClick={() => setSelectedPost(post)}>Yorum ve beğenileri aç</button>
                  <button className="danger-button" disabled={busyPostId === post.id} onClick={() => removePost(post)}>
                    {busyPostId === post.id ? "Kaldırılıyor..." : "İçeriği kaldır"}
                  </button>
                </div>
              </article>
            ))}
          </div>
          {data.items.length === 0 ? <EmptyState title="Post yok" description="Bu kapsamda gösterilecek sosyal içerik bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
      {selectedPost ? <PostDetailModal post={selectedPost} onClose={() => setSelectedPost(null)} onCommentRemoved={reload} /> : null}
    </Panel>
  );
}

function PostDetailModal({ post, onClose, onCommentRemoved }: { post: Post; onClose: () => void; onCommentRemoved?: () => void }) {
  const [comments, setComments] = useState<PostComment[]>([]);
  const [likes, setLikes] = useState<PostLikeUser[]>([]);
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");
  const [busyCommentId, setBusyCommentId] = useState<string | null>(null);

  useEffect(() => {
    setState("loading");
    setError("");
    Promise.all([api.postComments(post.id), api.postLikes(post.id)])
      .then(([commentPage, likePage]) => {
        setComments(commentPage.items);
        setLikes(likePage.items);
        setState("success");
      })
      .catch((err) => {
        setError(getErrorMessage(err));
        setState("error");
      });
  }, [post.id]);

  async function removeComment(comment: PostComment) {
    const reason = window.prompt("Kaldırma gerekçesi (opsiyonel):", "Topluluk kuralları ihlali") ?? "";
    if (!window.confirm(`${comment.fullName} adlı kullanıcının yorumu kaldırılsın mı?`)) {
      return;
    }

    setBusyCommentId(comment.id);
    try {
      await api.removeComment(comment.id, reason);
      setComments((current) => current.filter((item) => item.id !== comment.id));
      onCommentRemoved?.();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyCommentId(null);
    }
  }

  return (
    <div className="modal-backdrop" role="presentation">
      <div className="modal large-modal">
        <div className="card-title-row">
          <div>
            <h2>Post detayları</h2>
            <p className="muted">{post.authorFullName} · {formatDate(post.createdAt)}</p>
          </div>
          <button type="button" onClick={onClose}>Kapat</button>
        </div>
        {state === "loading" ? <div className="table-skeleton">Detaylar yükleniyor...</div> : null}
        {state === "error" ? <ErrorBanner message={error} /> : null}
        {state === "success" ? (
          <div className="detail-columns">
            <section>
              <h3>Yorumlar</h3>
              {comments.length === 0 ? <p className="muted">Yorum yok.</p> : null}
              {comments.map((comment) => (
                <div className="detail-item" key={comment.id}>
                  <div className="card-title-row">
                    <strong>{comment.fullName}</strong>
                    <button className="danger-button" disabled={busyCommentId === comment.id} onClick={() => removeComment(comment)}>
                      {busyCommentId === comment.id ? "..." : "Kaldır"}
                    </button>
                  </div>
                  <p>{comment.text}</p>
                  <small>{formatDate(comment.createdAt)}</small>
                </div>
              ))}
            </section>
            <section>
              <h3>Beğenenler</h3>
              {likes.length === 0 ? <p className="muted">Beğeni yok.</p> : null}
              {likes.map((like) => (
                <div className="detail-item" key={`${like.userId}-${like.likedAt}`}>
                  <strong>{like.fullName}</strong>
                  <small>{like.relationshipStatus} · {formatDate(like.likedAt)}</small>
                </div>
              ))}
            </section>
          </div>
        ) : null}
      </div>
    </div>
  );
}

function ClubsPage() {
  const loader = useCallback((page: number) => api.clubs(page, pageSize), []);
  const { page, setPage, state, error, data, reload } = usePagedData(loader);
  const [actionMessage, setActionMessage] = useState("");
  const [busyClubId, setBusyClubId] = useState<string | null>(null);

  async function suspendClub(club: Club) {
    const reason = window.prompt("Kapatma gerekçesi (opsiyonel):", "Topluluk kuralları ihlali") ?? "";
    if (!window.confirm(`"${club.name}" kulübü kapatılsın mı?`)) {
      return;
    }

    setBusyClubId(club.id);
    setActionMessage("");
    try {
      await api.suspendClub(club.id, reason);
      setActionMessage(`"${club.name}" kapatıldı.`);
      reload();
    } catch (err) {
      setActionMessage(getErrorMessage(err));
    } finally {
      setBusyClubId(null);
    }
  }

  return (
    <Panel title="Kulüpler" subtitle="Kulüp kartlarını, sahiplerini, takipçi/üye sayılarını ve görsellerini inceleyin.">
      {actionMessage ? <div className="alert info">{actionMessage}</div> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={reload} /> : null}
      {state === "loading" ? <div className="table-skeleton">Kulüpler yükleniyor...</div> : null}
      {state === "success" && data ? (
        <>
          <div className="cards-grid">
            {data.items.map((club) => (
              <article className="venue-card" key={club.id}>
                <div className="venue-image">{club.coverImageUrl ? <img src={resolveMediaUrl(club.coverImageUrl)} alt={club.name} /> : <span>{club.name.slice(0, 2).toUpperCase()}</span>}</div>
                <div className="venue-body">
                  <div className="card-title-row">
                    <h3>{club.name}</h3>
                    <StatusPill value={club.visibility} />
                  </div>
                  <p className="muted">{club.description || "Açıklama yok"}</p>
                  <div className="venue-meta">
                    <span>{club.followerCount} takipçi</span>
                    <span>{club.memberCount} üye</span>
                    <span>{club.chatRoomId ? "Chat var" : "Chat yok"}</span>
                  </div>
                  <small>Owner: {club.ownerUserId}</small>
                  <button className="danger-button" disabled={busyClubId === club.id} onClick={() => suspendClub(club)}>
                    {busyClubId === club.id ? "Kapatılıyor..." : "Kulübü kapat"}
                  </button>
                </div>
              </article>
            ))}
          </div>
          {data.items.length === 0 ? <EmptyState title="Kulüp yok" description="Gösterilecek kulüp bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function CatalogPage() {
  const [categories, setCategories] = useState<AdminCategory[]>([]);
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [editing, setEditing] = useState<AdminCategory | null>(null);
  const [creating, setCreating] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);

  const load = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      const items = await api.categories();
      setCategories(Array.isArray(items) ? items : []);
      setState("success");
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function deactivateCategory(category: AdminCategory) {
    const confirmed = window.confirm(`"${category.name}" kategorisi pasifleştirilsin mi? Mevcut etkinlikler etkilenmez, yeni etkinliklerde listelenmez.`);
    if (!confirmed) {
      return;
    }

    setBusyId(category.id);
    setMessage("");
    try {
      await api.deactivateCategory(category.id);
      setMessage(`${category.name} pasifleştirildi.`);
      await load();
    } catch (err) {
      setMessage(getErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <Panel title="Katalog yönetimi" subtitle="Etkinlik kategorilerini ekleyin, düzenleyin, sıralayın ve aktif/pasif durumunu yönetin.">
      <div className="toolbar catalog-toolbar">
        <p className="muted">Mobil uygulama ve etkinlik oluşturma ekranı bu kategorileri kullanır.</p>
        <button className="primary-button" onClick={() => { setCreating(true); setEditing(null); }}>
          Yeni kategori
        </button>
      </div>
      {message ? <div className="alert info">{message}</div> : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={load} /> : null}
      {state === "loading" ? <div className="table-skeleton">Kategoriler yükleniyor...</div> : null}
      {state === "success" ? (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Sıra</th>
                  <th>Kategori</th>
                  <th>Tip</th>
                  <th>Slug</th>
                  <th>İkon</th>
                  <th>Durum</th>
                  <th>Aksiyon</th>
                </tr>
              </thead>
              <tbody>
                {categories.map((category) => (
                  <tr key={category.id}>
                    <td>{category.displayOrder}</td>
                    <td>
                      <div className="category-icon-cell">
                        <CategoryIcon name={category.iconName} size={24} title={categoryIconLabel(category.iconName)} />
                        <div>
                          <strong>{category.name}</strong>
                          <small>{category.id}</small>
                        </div>
                      </div>
                    </td>
                    <td>{categoryTypeLabel(category.type)}</td>
                    <td><code>{category.slug}</code></td>
                    <td>
                      <div className="category-icon-cell">
                        <CategoryIcon name={category.iconName} size={28} title={categoryIconLabel(category.iconName)} />
                        <div>
                          <strong>{categoryIconLabel(category.iconName)}</strong>
                          <small><code>{category.iconName}</code></small>
                        </div>
                      </div>
                    </td>
                    <td><StatusPill value={category.isActive ? "Aktif" : "Pasif"} /></td>
                    <td>
                      <div className="inline-actions">
                        <button onClick={() => { setEditing(category); setCreating(false); }}>Düzenle</button>
                        <button
                          className="danger-button"
                          disabled={!category.isActive || busyId === category.id}
                          onClick={() => deactivateCategory(category)}
                        >
                          {busyId === category.id ? "İşleniyor" : "Pasifleştir"}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {categories.length === 0 ? <EmptyState title="Kategori yok" description="Henüz kategori eklenmemiş. Yeni kategori oluşturarak başlayın." /> : null}
        </>
      ) : null}
      {creating || editing ? (
        <CategoryFormModal
          category={editing}
          busy={busyId === editing?.id}
          onCancel={() => { setCreating(false); setEditing(null); }}
          onSaved={async (savedMessage) => {
            setMessage(savedMessage);
            setCreating(false);
            setEditing(null);
            await load();
          }}
          onError={(errMessage) => setMessage(errMessage)}
          setBusyId={setBusyId}
        />
      ) : null}
    </Panel>
  );
}

function CategoryFormModal({
  category,
  busy,
  onCancel,
  onSaved,
  onError,
  setBusyId
}: {
  category: AdminCategory | null;
  busy: boolean;
  onCancel: () => void;
  onSaved: (message: string) => void | Promise<void>;
  onError: (message: string) => void;
  setBusyId: (id: string | null) => void;
}) {
  const isEdit = category != null;
  const [name, setName] = useState(category?.name ?? "");
  const [slug, setSlug] = useState(category?.slug ?? "");
  const [slugTouched, setSlugTouched] = useState(isEdit);
  const [type, setType] = useState(category?.type ?? "Sport");
  const [iconName, setIconName] = useState(category?.iconName ?? "sports_soccer");
  const [iconFilter, setIconFilter] = useState("");
  const [displayOrder, setDisplayOrder] = useState(String(category?.displayOrder ?? ""));
  const [isActive, setIsActive] = useState(category?.isActive ?? true);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!slugTouched && !isEdit) {
      setSlug(slugify(name));
    }
  }, [name, slugTouched, isEdit]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!name.trim() || !iconName.trim()) {
      onError("Kategori adı ve ikon zorunludur.");
      return;
    }

    setSubmitting(true);
    if (category) {
      setBusyId(category.id);
    }

    try {
      const orderValue = displayOrder.trim() ? Number(displayOrder) : undefined;
      if (isEdit && category) {
        await api.updateCategory(category.id, {
          name: name.trim(),
          slug: slug.trim() || undefined,
          type,
          iconName: iconName.trim(),
          displayOrder: orderValue,
          isActive
        });
        await onSaved(`${name.trim()} güncellendi.`);
      } else {
        await api.createCategory({
          name: name.trim(),
          slug: slug.trim() || undefined,
          type,
          iconName: iconName.trim(),
          displayOrder: orderValue,
          isActive
        });
        await onSaved(`${name.trim()} oluşturuldu.`);
      }
    } catch (err) {
      onError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
      setBusyId(null);
    }
  }

  return (
    <div className="modal-backdrop" role="presentation">
      <form className="modal large-modal" onSubmit={submit}>
        <h2>{isEdit ? "Kategoriyi düzenle" : "Yeni kategori"}</h2>
        <p className="muted">Slug benzersiz olmalıdır. İkon adları Material Icons isimleriyle uyumludur.</p>
        <div className="form-grid">
          <label>
            Kategori adı
            <input value={name} onChange={(event) => setName(event.target.value)} required placeholder="Örn: Badminton" />
          </label>
          <label>
            Slug
            <input
              value={slug}
              onChange={(event) => {
                setSlug(event.target.value);
                setSlugTouched(true);
              }}
              placeholder="badminton"
            />
          </label>
          <label>
            Tip
            <select value={type} onChange={(event) => setType(event.target.value)}>
              {categoryTypeOptions.map((option) => (
                <option key={option.value} value={option.value}>{option.label}</option>
              ))}
            </select>
          </label>
          <label>
            Sıra
            <input value={displayOrder} onChange={(event) => setDisplayOrder(event.target.value)} type="number" min={0} placeholder="Otomatik" />
          </label>
          <label className="checkbox-row">
            <input type="checkbox" checked={isActive} onChange={(event) => setIsActive(event.target.checked)} />
            Aktif (mobilde görünsün)
          </label>
        </div>
        <div className="icon-picker-section">
          <div className="icon-picker-header">
            <label>
              İkon seçimi
              <input
                value={iconFilter}
                onChange={(event) => setIconFilter(event.target.value)}
                placeholder="İkon veya kategori ara..."
              />
            </label>
            <div className="icon-picker-selected">
              <CategoryIcon name={iconName} size={32} />
              <div>
                <strong>{categoryIconLabel(iconName)}</strong>
                <small><code>{iconName}</code></small>
              </div>
            </div>
          </div>
          {groupCategoryIcons(iconFilter).map((section) => (
            <div key={section.group} className="icon-picker-group">
              <h3>{section.group}</h3>
              <div className="icon-picker-grid">
                {section.icons.map((icon) => (
                  <button
                    key={icon.id}
                    type="button"
                    className={`icon-picker-item${iconName === icon.id ? " selected" : ""}`}
                    onClick={() => setIconName(icon.id)}
                    title={`${icon.label} (${icon.id})`}
                  >
                    <CategoryIcon name={icon.id} size={26} />
                    <span>{icon.label}</span>
                  </button>
                ))}
              </div>
            </div>
          ))}
          {!groupCategoryIcons(iconFilter).length ? (
            <p className="muted">Aramanızla eşleşen ikon bulunamadı.</p>
          ) : null}
        </div>
        <div className="modal-actions">
          <button type="button" onClick={onCancel}>Vazgeç</button>
          <button className="primary-button" disabled={submitting || busy}>
            {submitting ? "Kaydediliyor..." : isEdit ? "Güncelle" : "Oluştur"}
          </button>
        </div>
      </form>
    </div>
  );
}

function ReviewsPage() {
  const [tab, setTab] = useState<"ratings" | "post-comments">("ratings");
  const [mode, setMode] = useState<"all" | "target">("all");
  const [targetType, setTargetType] = useState<"venue" | "user">("venue");
  const [targetId, setTargetId] = useState("");
  const [targetApplied, setTargetApplied] = useState(false);
  const [page, setPage] = useState(1);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [postComments, setPostComments] = useState<AdminPostComment[]>([]);
  const [totalPages, setTotalPages] = useState(1);
  const [totalCount, setTotalCount] = useState(0);
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busyReviewId, setBusyReviewId] = useState<string | null>(null);
  const [busyCommentId, setBusyCommentId] = useState<string | null>(null);

  const loadReviews = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      if (tab === "post-comments") {
        const result = await api.adminPostComments(page, pageSize);
        setPostComments(result.items ?? []);
        setReviews([]);
        setTotalPages(result.totalPages);
        setTotalCount(result.totalCount);
        setState("success");
        return;
      }

      if (mode === "target" && !targetApplied) {
        setReviews([]);
        setPostComments([]);
        setTotalPages(1);
        setTotalCount(0);
        setState("success");
        return;
      }

      if (mode === "target" && !targetId.trim()) {
        setReviews([]);
        setPostComments([]);
        setTotalPages(1);
        setTotalCount(0);
        setState("success");
        return;
      }

      const result = mode === "all" || !targetApplied
        ? await api.adminReviews(page, pageSize)
        : await api.adminReviews(page, pageSize, targetType, targetId.trim());
      setReviews(result.items ?? []);
      setPostComments([]);
      setTotalPages(result.totalPages);
      setTotalCount(result.totalCount);
      setState("success");
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }, [mode, page, tab, targetApplied, targetId, targetType]);

  useEffect(() => {
    void loadReviews();
  }, [loadReviews]);

  useEffect(() => {
    setPage(1);
    setMessage("");
    setError("");
    if (tab === "post-comments") {
      setMode("all");
      setTargetApplied(false);
    }
  }, [tab]);

  async function handleSearch(event: FormEvent) {
    event.preventDefault();
    setPage(1);
    setMode("target");
    setTargetApplied(true);
  }

  async function removeReview(review: Review) {
    const reason = window.prompt("Kaldırma gerekçesi (opsiyonel):", "Uygunsuz değerlendirme") ?? "";
    if (!window.confirm(`${review.reviewerName} adlı kullanıcının yorumu kaldırılsın mı?`)) {
      return;
    }

    setBusyReviewId(review.id);
    setMessage("");
    try {
      await api.removeReview(review.id, reason);
      setMessage("Değerlendirme kaldırıldı.");
      await loadReviews();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyReviewId(null);
    }
  }

  async function removePostComment(comment: AdminPostComment) {
    const reason = window.prompt("Kaldırma gerekçesi (opsiyonel):", "Topluluk kuralları ihlali") ?? "";
    if (!window.confirm(`${comment.fullName} adlı kullanıcının post yorumu kaldırılsın mı?`)) {
      return;
    }

    setBusyCommentId(comment.id);
    setMessage("");
    try {
      await api.removeComment(comment.id, reason);
      setMessage("Post yorumu kaldırıldı.");
      await loadReviews();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusyCommentId(null);
    }
  }

  return (
    <Panel title="Yorumlar" subtitle="Mekan/kullanıcı değerlendirmeleri ile sosyal post yorumlarını buradan yönetin.">
      {message ? <div className="alert info">{message}</div> : null}
      <div className="toolbar">
        <label>
          İçerik türü
          <select value={tab} onChange={(event) => setTab(event.target.value as "ratings" | "post-comments")}>
            <option value="ratings">Değerlendirmeler (puan + yorum)</option>
            <option value="post-comments">Post yorumları</option>
          </select>
        </label>
        {tab === "ratings" ? (
          <label>
            Görünüm
            <select
              value={mode}
              onChange={(event) => {
                const nextMode = event.target.value as "all" | "target";
                setMode(nextMode);
                setPage(1);
                setTargetApplied(false);
              }}
            >
              <option value="all">Tüm değerlendirmeler</option>
              <option value="target">Hedef ID ile filtrele</option>
            </select>
          </label>
        ) : null}
      </div>
      {tab === "ratings" && mode === "target" ? (
        <form className="toolbar" onSubmit={handleSearch}>
          <label>
            Hedef
            <select value={targetType} onChange={(event) => setTargetType(event.target.value as "venue" | "user")}>
              <option value="venue">Saha/Mekan</option>
              <option value="user">Kullanıcı</option>
            </select>
          </label>
          <label className="grow">
            {targetType === "venue" ? "Mekan ID" : "Kullanıcı ID"}
            <input value={targetId} onChange={(event) => setTargetId(event.target.value)} placeholder="UUID girin" />
          </label>
          <button className="primary-button" type="submit">Filtrele</button>
        </form>
      ) : null}
      {tab === "ratings" && mode === "target" && !targetApplied ? (
        <div className="alert info">Filtre uygulamak için hedef ID girip Filtrele butonuna basın.</div>
      ) : null}
      {state === "error" ? <ErrorBanner message={error} onRetry={loadReviews} /> : null}
      {state === "loading" ? <div className="table-skeleton">Yorumlar yükleniyor...</div> : null}
      {state === "success" && tab === "ratings" ? (
        <>
          <div className="cards-grid">
            {reviews.map((review) => (
              <article className="detail-item review-card" key={review.id}>
                <div className="card-title-row">
                  <strong>{review.reviewerName}</strong>
                  <StatusPill value={`${review.rating}/5`} />
                </div>
                <p>{review.comment}</p>
                <small>
                  {formatDate(review.createdAt)}
                  {review.venueName ? ` · Mekan: ${review.venueName}` : review.reviewedUserName ? ` · Kullanıcı: ${review.reviewedUserName}` : review.eventTitle ? ` · Etkinlik: ${review.eventTitle}` : ""}
                </small>
                <div className="actions-row">
                  <button className="danger-button" disabled={busyReviewId === review.id} onClick={() => removeReview(review)}>
                    {busyReviewId === review.id ? "Kaldırılıyor..." : "Değerlendirmeyi kaldır"}
                  </button>
                </div>
              </article>
            ))}
            {reviews.length === 0 && !(mode === "target" && !targetApplied) ? (
              <EmptyState title="Değerlendirme yok" description="Henüz mekan, kullanıcı veya etkinlik değerlendirmesi bulunmuyor." />
            ) : null}
          </div>
          {reviews.length > 0 || mode === "all" || targetApplied ? (
            <Pagination page={page} totalPages={totalPages} totalCount={totalCount} onPageChange={setPage} />
          ) : null}
        </>
      ) : null}
      {state === "success" && tab === "post-comments" ? (
        <>
          <div className="cards-grid">
            {postComments.map((comment) => (
              <article className="detail-item review-card" key={comment.id}>
                <div className="card-title-row">
                  <strong>{comment.fullName}</strong>
                  <StatusPill value={comment.parentCommentId ? "Yorum yanıtı" : "Post yorumu"} />
                </div>
                <p>{comment.text}</p>
                <small>
                  {formatDate(comment.createdAt)}
                  {comment.postAuthorName ? ` · Gönderi sahibi: ${comment.postAuthorName}` : ""}
                  {comment.postTextPreview ? ` · "${comment.postTextPreview}"` : ""}
                </small>
                <div className="actions-row">
                  <button className="danger-button" disabled={busyCommentId === comment.id} onClick={() => removePostComment(comment)}>
                    {busyCommentId === comment.id ? "Kaldırılıyor..." : "Yorumu kaldır"}
                  </button>
                </div>
              </article>
            ))}
            {postComments.length === 0 ? (
              <EmptyState title="Post yorumu yok" description="Sosyal gönderilere yapılmış yorum bulunmuyor." />
            ) : null}
          </div>
          <Pagination page={page} totalPages={totalPages} totalCount={totalCount} onPageChange={setPage} />
        </>
      ) : null}
    </Panel>
  );
}

function PremiumPage() {
  const [subscriptions, setSubscriptions] = useState<PremiumSubscription[]>([]);
  const [purchases, setPurchases] = useState<PremiumPurchase[]>([]);
  const [plans, setPlans] = useState<Array<{ code: string; name: string; priceMonthly?: number; currency: string }>>([]);
  const [userId, setUserId] = useState("");
  const [clubId, setClubId] = useState("");
  const [planCode, setPlanCode] = useState("organizer_pro");
  const [overrideTargetType, setOverrideTargetType] = useState("User");
  const [overrideTargetId, setOverrideTargetId] = useState("");
  const [overrideFeatureCode, setOverrideFeatureCode] = useState("event.max_participants");
  const [overrideLimitValue, setOverrideLimitValue] = useState("500");
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [subs, buys, planList] = await Promise.all([
        api.premiumSubscriptions(),
        api.premiumPurchases(1, 20),
        api.premiumPlans()
      ]);
      setSubscriptions(subs);
      setPurchases(buys);
      setPlans(planList);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function assignUser() {
    if (!userId.trim()) return;
    setMessage(null);
    try {
      await api.assignUserPremium(userId.trim(), planCode);
      setMessage("Kullanıcı aboneliği atandı.");
      await load();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  }

  async function assignClub() {
    if (!clubId.trim()) return;
    setMessage(null);
    try {
      await api.assignClubPremium(clubId.trim(), planCode);
      setMessage("Kulüp aboneliği atandı.");
      await load();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  }

  async function createOverride() {
    if (!overrideTargetId.trim()) return;
    setMessage(null);
    try {
      await api.createFeatureOverride({
        targetType: overrideTargetType,
        targetId: overrideTargetId.trim(),
        featureCode: overrideFeatureCode.trim(),
        limitValue: overrideLimitValue ? Number(overrideLimitValue) : undefined,
        limitPeriod: "None",
        reason: "Admin panel override"
      });
      setMessage("Feature override oluşturuldu.");
    } catch (err) {
      setError(getErrorMessage(err));
    }
  }

  return (
    <div className="stack">
      {error ? <ErrorBanner message={error} onRetry={load} /> : null}
      {message ? <div className="alert success">{message}</div> : null}
      <Panel title="Plan ata" subtitle="Kullanıcı veya kulübe manuel premium plan atayın">
        <div className="form-grid">
          <label>
            Plan
            <select value={planCode} onChange={(e) => setPlanCode(e.target.value)}>
              {plans.map((plan) => (
                <option key={plan.code} value={plan.code}>
                  {plan.name} {plan.priceMonthly ? `(${formatMoney(plan.priceMonthly)})` : ""}
                </option>
              ))}
              <option value="organizer_pro">Organizer Pro</option>
              <option value="club_pro">Club Pro</option>
              <option value="plus">Plus</option>
            </select>
          </label>
          <label>
            Kullanıcı ID
            <input value={userId} onChange={(e) => setUserId(e.target.value)} placeholder="uuid" />
          </label>
          <label>
            Kulüp ID
            <input value={clubId} onChange={(e) => setClubId(e.target.value)} placeholder="uuid" />
          </label>
        </div>
        <div className="actions-row">
          <button onClick={assignUser}>Kullanıcıya ata</button>
          <button className="secondary" onClick={assignClub}>Kulübe ata</button>
        </div>
      </Panel>

      <Panel title="Feature override" subtitle="Kullanıcı veya kulübe geçici özel hak verin">
        <div className="form-grid">
          <label>
            Hedef tip
            <select value={overrideTargetType} onChange={(e) => setOverrideTargetType(e.target.value)}>
              <option value="User">User</option>
              <option value="Club">Club</option>
            </select>
          </label>
          <label>
            Hedef ID
            <input value={overrideTargetId} onChange={(e) => setOverrideTargetId(e.target.value)} placeholder="uuid" />
          </label>
          <label>
            Feature code
            <input value={overrideFeatureCode} onChange={(e) => setOverrideFeatureCode(e.target.value)} />
          </label>
          <label>
            Limit value
            <input value={overrideLimitValue} onChange={(e) => setOverrideLimitValue(e.target.value)} />
          </label>
        </div>
        <div className="actions-row">
          <button onClick={createOverride}>Override oluştur</button>
        </div>
      </Panel>

      <Panel title="Aktif abonelikler" subtitle="Son premium atamaları">
        {loading ? <p>Yükleniyor...</p> : subscriptions.length === 0 ? (
          <EmptyState title="Abonelik yok" description="Henüz aktif premium abonelik kaydı yok." />
        ) : (
          <table className="data-table">
            <thead>
              <tr><th>Plan</th><th>Durum</th><th>Başlangıç</th><th>Bitiş</th></tr>
            </thead>
            <tbody>
              {subscriptions.map((item, idx) => (
                <tr key={`${item.code}-${idx}`}>
                  <td>{item.name}</td>
                  <td><StatusPill value={item.status} /></td>
                  <td>{formatDate(item.startedAt)}</td>
                  <td>{formatDate(item.endsAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Panel>

      <Panel title="Satın almalar" subtitle="Event boost ve tek seferlik işlemler">
        {loading ? <p>Yükleniyor...</p> : purchases.length === 0 ? (
          <EmptyState title="Satın alma yok" description="Henüz premium satın alma kaydı yok." />
        ) : (
          <table className="data-table">
            <thead>
              <tr><th>Tip</th><th>Durum</th><th>Tutar</th><th>Bitiş</th></tr>
            </thead>
            <tbody>
              {purchases.map((item) => (
                <tr key={item.id}>
                  <td>{item.purchaseType}</td>
                  <td><StatusPill value={item.status} /></td>
                  <td>{formatMoney(item.amount)}</td>
                  <td>{formatDate(item.endsAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Panel>
    </div>
  );
}

function resolveMediaUrl(url: string) {
  if (!url) {
    return "";
  }
  if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("data:") || url.startsWith("blob:")) {
    return url;
  }
  return `${api.baseUrl}${url.startsWith("/") ? url : `/${url}`}`;
}

function Panel({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="panel">
      <div className="panel-header">
        <div>
          <h2>{title}</h2>
          <p>{subtitle}</p>
        </div>
      </div>
      {children}
    </div>
  );
}

export default App;
