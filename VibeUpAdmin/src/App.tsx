import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { ApiError, api, getStoredSession } from "./api";
import type { AdminPage, AdminCategory, Club, EventItem, LoadState, PagedResponse, Post, PostComment, PostLikeUser, PremiumPurchase, PremiumSubscription, Reservation, Review, User, VenueItem } from "./types";
import { CategoryIcon } from "./CategoryIcon";
import { categoryIconLabel, groupCategoryIcons } from "./categoryIcons";

const pageSize = 12;

const categoryTypeOptions = [
  { value: "Sport", label: "Spor" },
  { value: "Social", label: "Sosyal" },
  { value: "Entertainment", label: "Eğlence" },
  { value: "Dating", label: "Buluşma" },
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

const navItems: Array<{ key: AdminPage; label: string; description: string }> = [
  { key: "dashboard", label: "Dashboard", description: "Genel durum" },
  { key: "users", label: "Kullanıcılar", description: "Hesap yönetimi" },
  { key: "venues", label: "Mekanlar", description: "Onay süreci" },
  { key: "events", label: "Etkinlikler", description: "Etkinlik takibi" },
  { key: "reservations", label: "Rezervasyonlar", description: "Ödeme ve durumlar" },
  { key: "social", label: "Sosyal İçerik", description: "Post, görsel, yorum, beğeni" },
  { key: "clubs", label: "Kulüpler", description: "Topluluk takibi" },
  { key: "catalog", label: "Katalog", description: "Kategoriler ve türler" },
  { key: "reviews", label: "Yorumlar", description: "Saha ve kullanıcı yorumları" },
  { key: "premium", label: "Premium", description: "Abonelik ve satın almalar" }
];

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
      <div className="empty-icon">VU</div>
      <h3>{title}</h3>
      <p>{description}</p>
    </div>
  );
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
      <section className="login-card">
        <div>
          <span className="brand-mark">VU</span>
          <p className="eyebrow">VibeUp Yönetim</p>
          <h1>Admin paneline giriş</h1>
          <p className="muted">Kullanıcı, mekan, etkinlik ve rezervasyon süreçlerini tek yerden yönetin.</p>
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
    <div className="admin-layout">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <span className="brand-mark">VU</span>
          <div>
            <strong>VibeUp Admin</strong>
            <small>Operasyon paneli</small>
          </div>
        </div>
        <nav>
          {navItems.map((item) => (
            <button key={item.key} className={activePage === item.key ? "active" : ""} onClick={() => setActivePage(item.key)}>
              <span>{item.label}</span>
              <small>{item.description}</small>
            </button>
          ))}
        </nav>
      </aside>

      <div className="content-area">
        <header className="topbar">
          <div>
            <p className="eyebrow">Admin</p>
            <h1>{navItems.find((item) => item.key === activePage)?.label}</h1>
          </div>
          <div className="user-menu">
            <div>
              <strong>{user.fullName}</strong>
              <small>{user.email}</small>
            </div>
            <button onClick={logout}>Çıkış</button>
          </div>
        </header>

        <section className="page-content">
          {activePage === "dashboard" ? <Dashboard onNavigate={setActivePage} /> : null}
          {activePage === "users" ? <UsersPage /> : null}
          {activePage === "venues" ? <VenuesPage /> : null}
          {activePage === "events" ? <EventsPage /> : null}
          {activePage === "reservations" ? <ReservationsPage /> : null}
          {activePage === "social" ? <SocialModerationPage /> : null}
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
    clubs: 0
  });

  const load = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      const [users, events, venues, pendingVenues, reservations, posts, clubs] = await Promise.all([
        api.users(1, 1),
        api.events(1, 1),
        api.venues(1, 1),
        api.venues(1, 1, "PendingReview"),
        api.reservations(1, 1),
        api.socialFeed(1, 1),
        api.clubs(1, 1)
      ]);

      setStats({
        users: users.totalCount,
        events: events.totalCount,
        venues: venues.totalCount,
        pendingVenues: pendingVenues.totalCount,
        reservations: reservations.totalCount,
        posts: posts.totalCount,
        clubs: clubs.totalCount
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
    { label: "Kullanıcı", value: stats.users, page: "users" as AdminPage },
    { label: "Etkinlik", value: stats.events, page: "events" as AdminPage },
    { label: "Mekan", value: stats.venues, page: "venues" as AdminPage },
    { label: "Onay bekleyen mekan", value: stats.pendingVenues, page: "venues" as AdminPage },
    { label: "Rezervasyon", value: stats.reservations, page: "reservations" as AdminPage },
    { label: "Sosyal post", value: stats.posts, page: "social" as AdminPage },
    { label: "Kulüp", value: stats.clubs, page: "clubs" as AdminPage }
  ];

  return (
    <div className="dashboard-grid">
      {cards.map((card) => (
        <button className="stat-card" key={card.label} onClick={() => onNavigate(card.page)}>
          <span>{card.label}</span>
          <strong>{state === "loading" ? "..." : card.value.toLocaleString("tr-TR")}</strong>
        </button>
      ))}
      <div className="panel wide">
        <h2>Hızlı aksiyonlar</h2>
        <div className="quick-actions">
          <button onClick={() => onNavigate("venues")}>Mekan başvurularını incele</button>
          <button onClick={() => onNavigate("users")}>Kullanıcıları kontrol et</button>
          <button onClick={() => onNavigate("social")}>Sosyal içerikleri denetle</button>
          <button onClick={() => onNavigate("clubs")}>Kulüpleri incele</button>
          <button onClick={() => onNavigate("catalog")}>Kategorileri yönet</button>
          <button onClick={() => onNavigate("reservations")}>Rezervasyon durumlarına bak</button>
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
                  {venue.ownershipProofUrl ? (
                    <a href={venue.ownershipProofUrl} target="_blank" rel="noreferrer">
                      Sahiplik belgesini aç
                    </a>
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

function EventsPage() {
  const loader = useCallback((page: number) => api.events(page, pageSize), []);
  const { page, setPage, state, error, data, reload } = usePagedData(loader);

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
                {data.items.map((event) => (
                  <tr key={event.id}>
                    <td>
                      <strong>{event.title}</strong>
                      <small>
                        {event.categoryName} · {event.organizerName} ({Number(event.organizerRating ?? 0).toFixed(1)})
                      </small>
                    </td>
                    <td>{event.city}/{event.district}<small>{event.locationName}</small></td>
                    <td>{formatDate(event.startDate)}<small>{formatDate(event.endDate)}</small></td>
                    <td>
                      {event.currentParticipants}/{event.maxParticipants}
                      <small>{event.remainingParticipantCount} boş · {event.waitlistCount ?? 0} bekleme</small>
                    </td>
                    <td>{formatMoney(event.pricePerPerson)}</td>
                    <td>
                      <span className="stacked-pills">
                        <StatusPill value={event.status} />
                        <StatusPill value={event.requiresApproval ? "Onaylı katılım" : "Açık katılım"} />
                      </span>
                    </td>
                  </tr>
                ))}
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

function SocialModerationPage() {
  const [scope, setScope] = useState("all");
  const loader = useCallback((page: number) => api.socialFeed(page, pageSize, scope), [scope]);
  const { page, setPage, state, error, data, reload } = usePagedData(loader, [scope]);
  const [selectedPost, setSelectedPost] = useState<Post | null>(null);

  useEffect(() => {
    setPage(1);
  }, [scope, setPage]);

  return (
    <Panel title="Sosyal İçerik" subtitle="Postları, medya/görselleri, yorumları ve beğenileri tek ekrandan inceleyin.">
      <div className="alert warning">
        <span>Backend şu an post/görsel/yorum silme veya kulüp kapatma için admin endpoint sunmuyor. Riskli içerikte mevcut müdahale: kullanıcıyı Kullanıcılar ekranından bloklamak.</span>
      </div>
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
                  <button className="danger-button" disabled title="Backend admin silme endpointi gerekli">İçeriği kaldır</button>
                </div>
              </article>
            ))}
          </div>
          {data.items.length === 0 ? <EmptyState title="Post yok" description="Bu kapsamda gösterilecek sosyal içerik bulunamadı." /> : null}
          <Pagination page={page} totalPages={data.totalPages} totalCount={data.totalCount} onPageChange={setPage} />
        </>
      ) : null}
      {selectedPost ? <PostDetailModal post={selectedPost} onClose={() => setSelectedPost(null)} /> : null}
    </Panel>
  );
}

function PostDetailModal({ post, onClose }: { post: Post; onClose: () => void }) {
  const [comments, setComments] = useState<PostComment[]>([]);
  const [likes, setLikes] = useState<PostLikeUser[]>([]);
  const [state, setState] = useState<LoadState>("loading");
  const [error, setError] = useState("");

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
                  <strong>{comment.fullName}</strong>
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

  return (
    <Panel title="Kulüpler" subtitle="Kulüp kartlarını, sahiplerini, takipçi/üye sayılarını ve görsellerini inceleyin.">
      <div className="alert warning">
        <span>Kulüp kapatma, sahip değiştirme veya üyelik yönetimi için backend admin endpointi bulunmuyor; bu ekran şu an izleme ve kanıt toplama amaçlıdır.</span>
      </div>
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
                  <button className="danger-button" disabled title="Backend admin kulüp kapatma endpointi gerekli">Kulübü kapat</button>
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
  const [targetType, setTargetType] = useState<"venue" | "user">("venue");
  const [targetId, setTargetId] = useState("");
  const [reviews, setReviews] = useState<Review[]>([]);
  const [state, setState] = useState<LoadState>("idle");
  const [error, setError] = useState("");

  async function loadReviews(event: FormEvent) {
    event.preventDefault();
    if (!targetId.trim()) {
      return;
    }

    setState("loading");
    setError("");
    try {
      const result = targetType === "venue" ? await api.venueReviews(targetId.trim()) : await api.userReviews(targetId.trim());
      setReviews(result);
      setState("success");
    } catch (err) {
      setError(getErrorMessage(err));
      setState("error");
    }
  }

  return (
    <Panel title="Yorumlar ve Değerlendirmeler" subtitle="Saha/mekan veya kullanıcı ID'si ile yorumları görüntüleyin.">
      <div className="alert warning">
        <span>Backend genel yorum listesi veya yorum silme endpointi sunmuyor. Bu nedenle ID bazlı görüntüleme yapılır; silme için backend admin endpointi gerekir.</span>
      </div>
      <form className="toolbar" onSubmit={loadReviews}>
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
        <button className="primary-button">Yorumları getir</button>
      </form>
      {state === "error" ? <ErrorBanner message={error} /> : null}
      {state === "loading" ? <div className="table-skeleton">Yorumlar yükleniyor...</div> : null}
      {state === "success" ? (
        <div className="cards-grid">
          {reviews.map((review) => (
            <article className="detail-item review-card" key={review.id}>
              <div className="card-title-row">
                <strong>{review.reviewerName}</strong>
                <StatusPill value={`${review.rating}/5`} />
              </div>
              <p>{review.comment}</p>
              <small>{formatDate(review.createdAt)} · Reviewer: {review.reviewerUserId}</small>
            </article>
          ))}
          {reviews.length === 0 ? <EmptyState title="Yorum yok" description="Bu hedef için yorum bulunamadı." /> : null}
        </div>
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
