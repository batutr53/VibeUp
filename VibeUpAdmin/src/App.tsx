import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import { ApiError, api, getStoredSession } from "./api";
import type { AdminPage, EventItem, LoadState, PagedResponse, Reservation, User, VenueItem } from "./types";

const pageSize = 12;

const navItems: Array<{ key: AdminPage; label: string; description: string }> = [
  { key: "dashboard", label: "Dashboard", description: "Genel durum" },
  { key: "users", label: "Kullanıcılar", description: "Hesap yönetimi" },
  { key: "venues", label: "Mekanlar", description: "Onay süreci" },
  { key: "events", label: "Etkinlikler", description: "Etkinlik takibi" },
  { key: "reservations", label: "Rezervasyonlar", description: "Ödeme ve durumlar" }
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
    reservations: 0
  });

  const load = useCallback(async () => {
    setState("loading");
    setError("");
    try {
      const [users, events, venues, pendingVenues, reservations] = await Promise.all([
        api.users(1, 1),
        api.events(1, 1),
        api.venues(1, 1),
        api.venues(1, 1, "PendingReview"),
        api.reservations(1, 1)
      ]);

      setStats({
        users: users.totalCount,
        events: events.totalCount,
        venues: venues.totalCount,
        pendingVenues: pendingVenues.totalCount,
        reservations: reservations.totalCount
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
    { label: "Rezervasyon", value: stats.reservations, page: "reservations" as AdminPage }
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
