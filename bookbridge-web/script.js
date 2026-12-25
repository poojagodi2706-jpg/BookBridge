/* BookBridge Desktop & Laptop Web Application — Pure JavaScript
 * Zero AI / Zero Gemini / Zero Paid APIs.
 * Enforces Sign In / Register before unlocking the protected library dashboard.
 * Uses salted PBKDF2-SHA256 hashing via Web Crypto API.
 */
(function () {
  'use strict';

  const BOOKS = Array.isArray(window.BOOKBRIDGE_BOOKS) ? window.BOOKBRIDGE_BOOKS : [];
  const GENRES = Array.isArray(window.BOOKBRIDGE_GENRES) ? window.BOOKBRIDGE_GENRES : [];
  const PAGE_TITLES = {
    home: 'Home Dashboard',
    reading: 'Digital Reading Library',
    exchange: 'Exchange Dashboard',
    wishlist: 'My Wishlist',
    suggestions: 'Book Suggestions',
    history: 'Reading History',
    about: 'About Us'
  };

  const STORE_KEYS = {
    theme: 'bookbridge_theme',
    reader: 'bookbridge_reader_settings',
    users: 'bookbridge_users',
    session: 'bookbridge_session_user_id',
    wishlists: 'bookbridge_wishlists',
    history: 'bookbridge_reading_history',
    listings: 'bookbridge_exchange_listings',
    requests: 'bookbridge_exchange_requests'
  };

  const state = {
    page: 'home',
    authMode: 'login',
    selectedGenre: 'All',
    readingQuery: '',
    exchangeQuery: '',
    exchangeStatus: 'All',
    exchangeTab: 'browse',
    historyFilter: 'All',
    activeBookId: null,
    requestListingId: null,
    distractionFree: false,
    readerSettings: loadJson(STORE_KEYS.reader, {
      fontSize: 18,
      lineHeight: 1.7,
      wideMargins: true,
      warmPaper: false
    })
  };

  // --- Safe Helpers ---
  function loadJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch (_) { return fallback; }
  }

  function saveJson(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch (_) {
      toast('Browser storage limit reached. Try using a smaller cover image.');
    }
  }

  function escapeHtml(value) {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function safeHttpsUrl(url) {
    try {
      const u = new URL(String(url || '').trim());
      return u.protocol === 'https:' ? u.href : null;
    } catch (_) { return null; }
  }

  function safeImageDataUrl(value) {
    if (typeof value !== 'string') return null;
    return /^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/.test(value) ? value : null;
  }

  function formatDate(ts) {
    return new Date(ts || Date.now()).toLocaleDateString(undefined, {
      year: 'numeric', month: 'short', day: 'numeric'
    });
  }

  function toast(message) {
    const region = document.getElementById('toastRegion');
    if (!region) return;
    const el = document.createElement('div');
    el.className = 'toast';
    el.textContent = message;
    region.appendChild(el);
    setTimeout(() => el.remove(), 3400);
  }

  function makeId() {
    return (crypto && crypto.randomUUID)
      ? crypto.randomUUID()
      : 'id_' + Date.now() + '_' + Math.random().toString(36).slice(2, 10);
  }

  // --- Secure Password Hashing (Web Crypto PBKDF2-SHA256) ---
  function bytesToBase64(bytes) {
    let bin = '';
    bytes.forEach((b) => { bin += String.fromCharCode(b); });
    return btoa(bin);
  }

  function base64ToBytes(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  function constantTimeEqual(a, b) {
    if (a.length !== b.length) return false;
    let diff = 0;
    for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
    return diff === 0;
  }

  async function hashPassword(password) {
    if (!window.crypto || !window.crypto.subtle) {
      throw new Error('Secure Web Crypto API is required. Open this site over HTTPS or localhost.');
    }
    const iterations = 100000;
    const salt = crypto.getRandomValues(new Uint8Array(16));
    const keyMat = await crypto.subtle.importKey(
      'raw', new TextEncoder().encode(password), 'PBKDF2', false, ['deriveBits']
    );
    const bits = await crypto.subtle.deriveBits(
      { name: 'PBKDF2', salt, iterations, hash: 'SHA-256' }, keyMat, 256
    );
    return `${iterations}:${bytesToBase64(salt)}:${bytesToBase64(new Uint8Array(bits))}`;
  }

  async function verifyPassword(password, stored) {
    if (!window.crypto || !window.crypto.subtle) return false;
    const parts = String(stored || '').split(':');
    if (parts.length !== 3) return false;
    const iterations = Number(parts[0]);
    if (!Number.isFinite(iterations) || iterations < 10000) return false;
    try {
      const salt = base64ToBytes(parts[1]);
      const expected = base64ToBytes(parts[2]);
      const keyMat = await crypto.subtle.importKey(
        'raw', new TextEncoder().encode(password), 'PBKDF2', false, ['deriveBits']
      );
      const bits = await crypto.subtle.deriveBits(
        { name: 'PBKDF2', salt, iterations, hash: 'SHA-256' }, keyMat, expected.length * 8
      );
      return constantTimeEqual(expected, new Uint8Array(bits));
    } catch (_) { return false; }
  }

  // --- Data Accessors ---
  function getUsers() { return loadJson(STORE_KEYS.users, []); }
  function getCurrentUser() {
    const id = loadJson(STORE_KEYS.session, null);
    if (!id) return null;
    return getUsers().find((u) => u.id === id) || null;
  }
  function getWishlists() { return loadJson(STORE_KEYS.wishlists, {}); }
  function getUserWishlist(userId) {
    const map = getWishlists();
    return userId && Array.isArray(map[userId]) ? map[userId] : [];
  }
  function getAllHistory() { return loadJson(STORE_KEYS.history, {}); }
  function getUserHistory(userId) {
    const map = getAllHistory();
    return userId && Array.isArray(map[userId]) ? map[userId] : [];
  }
  function getListings() { return loadJson(STORE_KEYS.listings, []); }
  function getRequests() { return loadJson(STORE_KEYS.requests, []); }

  function isBookAvailableForExchange(title) {
    const needle = String(title || '').toLowerCase();
    return getListings().some((l) => l.status === 'Available' && l.title.toLowerCase().includes(needle));
  }

  function getDashboardMetrics(user) {
    const listings = getListings();
    const reqs = getRequests();
    const userReqs = reqs.filter((r) => r.ownerId === user.id || r.requesterId === user.id);
    return {
      totalListed: listings.length,
      available: listings.filter((l) => l.status === 'Available').length,
      pending: userReqs.filter((r) => r.status === 'Pending').length,
      accepted: userReqs.filter((r) => r.status === 'Accepted').length,
      completed: userReqs.filter((r) => r.status === 'Completed').length
    };
  }

  // --- Deterministic Rule-Based Suggestions (NO AI) ---
  function computeSuggestions(user, limit = 18) {
    const interests = new Set(Array.isArray(user.interests) ? user.interests : []);
    const wishlistIds = new Set(getUserWishlist(user.id));
    const history = getUserHistory(user.id);
    const historyIds = new Set(history.map((h) => h.bookId));
    const booksById = Object.fromEntries(BOOKS.map((b) => [b.id, b]));

    const histGenreCounts = {};
    history.forEach((h) => {
      const g = booksById[h.bookId]?.genre;
      if (g) histGenreCounts[g] = (histGenreCounts[g] || 0) + 1;
    });
    const wishGenreCounts = {};
    wishlistIds.forEach((id) => {
      const g = booksById[id]?.genre;
      if (g) wishGenreCounts[g] = (wishGenreCounts[g] || 0) + 1;
    });

    const hasPersonal = interests.size > 0 || Object.keys(histGenreCounts).length > 0 || Object.keys(wishGenreCounts).length > 0;

    return BOOKS
      .filter((b) => !historyIds.has(b.id))
      .map((book) => {
        let score = 0;
        let reason = `Recommended ${book.genre} pick`;
        if (interests.has(book.genre)) {
          score += 50;
          reason = `Matches your interest in ${book.genre}`;
        } else if (histGenreCounts[book.genre]) {
          score += 35 + Math.min(3, histGenreCounts[book.genre]) * 5;
          reason = `Because you read ${book.genre} books`;
        } else if (wishGenreCounts[book.genre]) {
          score += 25 + Math.min(3, wishGenreCounts[book.genre]) * 5;
          reason = `Similar to your ${book.genre} wishlist`;
        } else if (book.isPopular) {
          score += hasPersonal ? 12 : 40;
          reason = 'Popular in BookBridge';
        } else if (book.isFeatured) {
          score += hasPersonal ? 8 : 25;
          reason = 'Featured library classic';
        }
        return { book, score, reason };
      })
      .sort((a, b) => b.score - a.score || a.book.title.localeCompare(b.book.title))
      .slice(0, limit);
  }

  // --- Theme Switching ---
  function applyTheme(mode) {
    const valid = ['light', 'dark', 'eye'].includes(mode) ? mode : 'light';
    document.documentElement.setAttribute('data-theme', valid);
    try { localStorage.setItem(STORE_KEYS.theme, valid); } catch (_) {}
    document.querySelectorAll('[data-theme-set]').forEach((btn) => {
      btn.classList.toggle('active', btn.getAttribute('data-theme-set') === valid);
    });
    if (state.activeBookId) renderReader();
  }

  // --- Auth Gate ---
  function syncAuthVisibility() {
    const user = getCurrentUser();
    const gate = document.getElementById('authGate');
    const shell = document.getElementById('desktopShell');
    if (!user) {
      gate.hidden = false;
      shell.hidden = true;
      closeReader();
      renderAuthGateForm();
    } else {
      gate.hidden = true;
      shell.hidden = false;
      renderAll();
    }
  }

  function renderAuthGateForm() {
    const isReg = state.authMode === 'register';
    document.getElementById('gateTabLogin').classList.toggle('active', !isReg);
    document.getElementById('gateTabRegister').classList.toggle('active', isReg);
    document.getElementById('gateTitle').textContent = isReg ? 'Create your BookBridge account' : 'Sign in to BookBridge';
    document.getElementById('gateSubtitle').textContent = isReg
      ? 'Register to unlock 54 real books, wishlist, reading history, and book exchange.'
      : 'Enter your registered email and password to unlock your library dashboard.';
    document.getElementById('gateNameLabel').hidden = !isReg;
    document.getElementById('gateName').required = isReg;
    document.getElementById('gateConfirmLabel').hidden = !isReg;
    document.getElementById('gateConfirm').required = isReg;
    document.getElementById('gatePasswordHint').hidden = !isReg;
    document.getElementById('gatePassword').minLength = isReg ? 8 : 1;
    document.getElementById('gatePassword').setAttribute('autocomplete', isReg ? 'new-password' : 'current-password');
    document.getElementById('gateSubmitBtn').textContent = isReg ? 'Create Account & Enter Library' : 'Sign In';
    document.getElementById('gateAuthError').hidden = true;
  }

  async function handleGateSubmit(e) {
    e.preventDefault();
    const errEl = document.getElementById('gateAuthError');
    const showError = (msg) => { errEl.textContent = msg; errEl.hidden = false; };
    errEl.hidden = true;

    const email = document.getElementById('gateEmail').value.trim().toLowerCase();
    const password = document.getElementById('gatePassword').value;
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return showError('Please enter a valid email address.');

    const users = getUsers();
    try {
      if (state.authMode === 'register') {
        const name = document.getElementById('gateName').value.trim();
        const confirm = document.getElementById('gateConfirm').value;
        if (name.length < 2) return showError('Please enter your full name (at least 2 characters).');
        if (password.length < 8 || !/[a-zA-Z]/.test(password) || !/\d/.test(password)) {
          return showError('Password must be at least 8 characters and contain both letters and numbers.');
        }
        if (password !== confirm) return showError('Passwords do not match.');
        if (users.some((u) => u.email === email)) return showError('An account with this email already exists.');

        const passwordHash = await hashPassword(password);
        const newUser = {
          id: makeId(), name, email, passwordHash,
          interests: [],
          createdAt: Date.now()
        };
        users.push(newUser);
        saveJson(STORE_KEYS.users, users);
        saveJson(STORE_KEYS.session, newUser.id);
        document.getElementById('gateAuthForm').reset();
        state.page = 'home';
        syncAuthVisibility();
        toast(`Welcome to BookBridge, ${newUser.name}!`);
      } else {
        const user = users.find((u) => u.email === email);
        if (!user || !(await verifyPassword(password, user.passwordHash))) {
          return showError('Invalid email or password.');
        }
        saveJson(STORE_KEYS.session, user.id);
        document.getElementById('gateAuthForm').reset();
        syncAuthVisibility();
        toast(`Welcome back, ${user.name}!`);
      }
    } catch (err) {
      showError(err.message || 'Authentication error.');
    }
  }

  // --- Shared Render Helpers ---
  function renderCover(book, extraClass = '') {
    const safeColor = /^#[0-9a-fA-F]{6}$/.test(book.coverColor || '') ? book.coverColor : '#1d4ed8';
    return `
      <div class="book-cover ${extraClass}" style="background: linear-gradient(155deg, ${safeColor}, #0f172a 180%);">
        <span class="cover-genre">${escapeHtml(book.genre)}</span>
        <span class="cover-title">${escapeHtml(book.title)}</span>
        <span class="cover-author">${escapeHtml(String(book.author).split('&')[0].split(',')[0].trim())}</span>
      </div>
    `;
  }

  function statusPillClass(status) {
    const map = {
      'Available': 'pill-available',
      'Exchange Requested': 'pill-requested',
      'Pending': 'pill-pending',
      'Accepted': 'pill-accepted',
      'Completed': 'pill-completed',
      'Rejected': 'pill-rejected'
    };
    return map[status] || 'pill-info';
  }

  function renderBookCard(book, user, reasonBadge = null) {
    const saved = getUserWishlist(user.id).includes(book.id);
    const avail = isBookAvailableForExchange(book.title);
    return `
      <article class="card book-card" data-open-book="${book.id}" tabindex="0">
        ${renderCover(book)}
        <div class="book-info">
          ${reasonBadge ? `<span class="pill pill-reason">${escapeHtml(reasonBadge)}</span>` : ''}
          <h3 class="book-title">${escapeHtml(book.title)}</h3>
          <p class="book-author">${escapeHtml(book.author)}</p>
          <div class="book-badges">
            <span class="pill pill-genre">${escapeHtml(book.genre)}</span>
            ${avail ? '<span class="pill pill-available">Exchange</span>' : ''}
          </div>
          <p class="book-desc">${escapeHtml(book.description)}</p>
          <div class="book-foot">
            <span class="source-tag">${escapeHtml(book.sourceName)}</span>
            <div class="book-actions">
              <button class="btn btn-outline btn-sm" data-wish-toggle="${book.id}" type="button">${saved ? 'Saved' : 'Save'}</button>
              <button class="btn btn-primary btn-sm" data-open-book="${book.id}" type="button">Read</button>
            </div>
          </div>
        </div>
      </article>
    `;
  }

  // --- Navigation ---
  function navigateTo(page) {
    const user = getCurrentUser();
    if (!user) { syncAuthVisibility(); return; }
    const target = PAGE_TITLES[page] ? page : 'home';
    state.page = target;
    document.querySelectorAll('.page').forEach((sec) => {
      sec.classList.toggle('active', sec.id === `page-${target}`);
    });
    document.querySelectorAll('[data-nav]').forEach((link) => {
      link.classList.toggle('active', link.getAttribute('data-nav') === target);
    });
    document.getElementById('topbarTitle').textContent = PAGE_TITLES[target];
    document.getElementById('sidebar')?.classList.remove('open');
    document.getElementById('mobileMenuBtn')?.setAttribute('aria-expanded', 'false');
    if (window.location.hash !== `#${target}`) history.replaceState(null, '', `#${target}`);
    window.scrollTo({ top: 0, behavior: 'smooth' });
    renderAll();
  }

  // --- Render All Sections ---
  function renderSidebar(user, metrics) {
    document.getElementById('navBookCount').textContent = String(BOOKS.length);
    document.getElementById('navExchangeCount').textContent = String(metrics.available);
    document.getElementById('navWishlistCount').textContent = String(getUserWishlist(user.id).length);
    document.getElementById('sidebarUserCard').innerHTML = `
      <div class="user-avatar">${escapeHtml(user.name.slice(0, 1).toUpperCase())}</div>
      <div class="user-meta">
        <strong>${escapeHtml(user.name)}</strong>
        <span>${escapeHtml(user.email)}</span>
      </div>
    `;
  }

  function renderHome(user, metrics) {
    document.getElementById('home-heading').textContent = `Welcome back, ${user.name.split(' ')[0]}`;
    document.getElementById('homeBookCount').textContent = String(BOOKS.length);
    document.getElementById('homeExchangeOpen').textContent = String(metrics.available);
    document.getElementById('homeWishlistCount').textContent = String(getUserWishlist(user.id).length);
    document.getElementById('homeHistoryCount').textContent = String(getUserHistory(user.id).length);

    document.getElementById('homeExchangeStats').innerHTML = `
      <div class="mini-stat"><strong>${metrics.totalListed}</strong><span>Listed</span></div>
      <div class="mini-stat"><strong>${metrics.available}</strong><span>Available</span></div>
      <div class="mini-stat"><strong>${metrics.pending}</strong><span>Pending</span></div>
      <div class="mini-stat"><strong>${metrics.completed}</strong><span>Done</span></div>
    `;

    document.getElementById('homeFeaturedRow').innerHTML = BOOKS
      .filter((b) => b.isFeatured)
      .map((b) => `
        <article class="card featured-tile" data-open-book="${b.id}" tabindex="0">
          ${renderCover(b, 'row-cover')}
          <h3>${escapeHtml(b.title)}</h3>
          <p>${escapeHtml(b.author)}</p>
        </article>
      `).join('');

    document.getElementById('homeSuggestionsGrid').innerHTML = computeSuggestions(user, 3)
      .map((s) => renderBookCard(s.book, user, s.reason)).join('');

    document.getElementById('homePopularGrid').innerHTML = BOOKS
      .filter((b) => b.isPopular)
      .slice(0, 6)
      .map((b) => renderBookCard(b, user)).join('');
  }

  function renderReading(user) {
    const genres = ['All', ...GENRES];
    document.getElementById('genreChips').innerHTML = genres.map((g) => `
      <button type="button" class="chip ${state.selectedGenre === g ? 'active' : ''}" data-genre="${escapeHtml(g)}">${escapeHtml(g)}</button>
    `).join('');

    const q = state.readingQuery.trim().toLowerCase();
    const filtered = BOOKS.filter((b) => {
      const okGenre = state.selectedGenre === 'All' || b.genre === state.selectedGenre;
      const okQ = !q ||
        b.title.toLowerCase().includes(q) ||
        b.author.toLowerCase().includes(q) ||
        b.genre.toLowerCase().includes(q);
      return okGenre && okQ;
    });

    document.getElementById('readingResultCount').textContent = `Showing ${filtered.length} of ${BOOKS.length} books`;
    document.getElementById('readingBooksGrid').innerHTML = filtered.length
      ? filtered.map((b) => renderBookCard(b, user)).join('')
      : `<div class="card empty-card"><h3>No matching books found</h3><p>Try clearing your search term or selecting a different genre.</p></div>`;
  }

  function renderExchange(user, m) {
    document.getElementById('exchangeMetricsGrid').innerHTML = `
      <div class="card metric-card"><strong>${m.totalListed}</strong><span>Total Listed</span></div>
      <div class="card metric-card"><strong>${m.available}</strong><span>Available</span></div>
      <div class="card metric-card"><strong>${m.pending}</strong><span>Pending Requests</span></div>
      <div class="card metric-card"><strong>${m.accepted}</strong><span>Accepted</span></div>
      <div class="card metric-card"><strong>${m.completed}</strong><span>Completed</span></div>
    `;

    const statuses = ['All', 'Available', 'Exchange Requested', 'Accepted', 'Completed'];
    document.getElementById('exchangeStatusChips').innerHTML = statuses.map((s) => `
      <button type="button" class="chip ${state.exchangeStatus === s ? 'active' : ''}" data-ex-status="${escapeHtml(s)}">${escapeHtml(s)}</button>
    `).join('');

    document.querySelectorAll('[data-ex-tab]').forEach((t) => {
      t.classList.toggle('active', t.getAttribute('data-ex-tab') === state.exchangeTab);
    });
    document.querySelectorAll('.ex-tab-panel').forEach((p) => {
      p.classList.toggle('active', p.id === `ex-tab-${state.exchangeTab}`);
    });

    const listings = getListings();
    const q = state.exchangeQuery.trim().toLowerCase();
    const filtered = listings.filter((l) => {
      const okStatus = state.exchangeStatus === 'All' || l.status === state.exchangeStatus;
      const okQ = !q ||
        l.title.toLowerCase().includes(q) ||
        l.author.toLowerCase().includes(q) ||
        l.genre.toLowerCase().includes(q);
      return okStatus && okQ;
    });

    document.getElementById('exchangeBrowseGrid').innerHTML = filtered.length
      ? filtered.map((l) => renderListingCard(l, user)).join('')
      : `<div class="card empty-card"><h3>No exchange listings yet</h3><p>List your first physical book to exchange with fellow readers. All dashboard numbers come from actual saved records.</p><button class="btn btn-primary" data-open-add-exchange type="button">+ List Book for Exchange</button></div>`;

    const mine = listings.filter((l) => l.ownerId === user.id);
    document.getElementById('exchangeMineContainer').innerHTML = mine.length
      ? `<div class="exchange-grid">${mine.map((l) => renderListingCard(l, user)).join('')}</div>`
      : `<div class="card empty-card"><h3>You haven't listed any books yet</h3><p>Add a book from your shelf so registered readers can request a swap.</p><button class="btn btn-primary" data-open-add-exchange type="button">+ List Book for Exchange</button></div>`;

    const myReqs = getRequests().filter((r) => r.ownerId === user.id || r.requesterId === user.id);
    document.getElementById('exchangeRequestsContainer').innerHTML = myReqs.length
      ? `<div class="exchange-grid">${myReqs.map((r) => renderRequestCard(r, user)).join('')}</div>`
      : `<div class="card empty-card"><h3>No exchange requests yet</h3><p>Incoming and outgoing exchange requests appear here with live status tracking.</p></div>`;
  }

  function renderListingCard(listing, user) {
    const isOwner = user.id === listing.ownerId;
    const safeCover = safeImageDataUrl(listing.coverDataUrl);
    const coverHtml = safeCover
      ? `<img src="${safeCover}" alt="Cover for ${escapeHtml(listing.title)}" class="book-cover-img" />`
      : renderCover({ title: listing.title, author: listing.author, genre: listing.genre, coverColor: '#1e40af' });

    let actionBtn = '';
    if (isOwner) {
      actionBtn = `<button class="btn btn-danger btn-sm" data-delete-listing="${escapeHtml(listing.id)}" type="button">Remove Listing</button>`;
    } else if (listing.status === 'Available' || listing.status === 'Exchange Requested') {
      actionBtn = `<button class="btn btn-primary btn-sm" data-request-listing="${escapeHtml(listing.id)}" type="button">Request Exchange</button>`;
    }

    return `
      <article class="card exchange-card">
        <div class="exchange-card-top">
          ${coverHtml}
          <div class="book-info">
            <div class="row-between">
              <span class="pill ${statusPillClass(listing.status)}">${escapeHtml(listing.status)}</span>
              <span class="muted small">${escapeHtml(listing.condition)}</span>
            </div>
            <h3 class="book-title">${escapeHtml(listing.title)}</h3>
            <p class="book-author">by ${escapeHtml(listing.author)} · ${escapeHtml(listing.genre)}</p>
            <p class="book-desc">${escapeHtml(listing.description)}</p>
            <span class="muted small">Listed by ${escapeHtml(listing.ownerName)} · ${formatDate(listing.createdAt)}</span>
          </div>
        </div>
        <div class="exchange-card-actions">${actionBtn}</div>
      </article>
    `;
  }

  function renderRequestCard(req, user) {
    const incoming = req.ownerId === user.id;
    let controls = '';
    if (incoming && req.status === 'Pending') {
      controls = `
        <button class="btn btn-outline btn-sm" data-req-respond="reject" data-req-id="${escapeHtml(req.id)}" type="button">Decline</button>
        <button class="btn btn-primary btn-sm" data-req-respond="accept" data-req-id="${escapeHtml(req.id)}" type="button">Accept</button>
      `;
    } else if (req.status === 'Accepted') {
      controls = `<button class="btn btn-primary btn-sm" data-req-complete="${escapeHtml(req.id)}" type="button">Mark Completed</button>`;
    }
    return `
      <article class="card exchange-card">
        <div class="row-between">
          <span class="pill pill-info">${incoming ? 'Incoming Request' : 'Sent Request'}</span>
          <span class="pill ${statusPillClass(req.status)}">${escapeHtml(req.status)}</span>
        </div>
        <h3 class="book-title">${escapeHtml(req.listingTitle)}</h3>
        <p class="muted small"><strong>Offered book:</strong> ${escapeHtml(req.offeredBook)}</p>
        <p class="muted small"><strong>${incoming ? 'From' : 'Owner'}:</strong> ${escapeHtml(incoming ? req.requesterName : req.ownerName)}</p>
        ${req.message ? `<p class="muted small">“${escapeHtml(req.message)}”</p>` : ''}
        <p class="muted small">Updated ${formatDate(req.updatedAt)}</p>
        <div class="exchange-card-actions">${controls}</div>
      </article>
    `;
  }

  function renderWishlist(user) {
    const books = getUserWishlist(user.id).map((id) => BOOKS.find((b) => b.id === id)).filter(Boolean);
    const el = document.getElementById('wishlistContainer');
    if (!books.length) {
      el.innerHTML = `<div class="card empty-card"><h3>Your wishlist is empty</h3><p>Save any book from the Reading Library to keep it here for quick access.</p><button class="btn btn-primary" data-nav-go="reading" type="button">Browse Books</button></div>`;
      return;
    }
    el.innerHTML = `<div class="books-grid">${books.map((book) => {
      const avail = isBookAvailableForExchange(book.title);
      const safeUrl = safeHttpsUrl(book.readingUrl);
      return `
        <article class="card book-card">
          ${renderCover(book)}
          <div class="book-info">
            <h3 class="book-title">${escapeHtml(book.title)}</h3>
            <p class="book-author">${escapeHtml(book.author)}</p>
            <div class="book-badges">
              <span class="pill pill-genre">${escapeHtml(book.genre)}</span>
              ${avail ? '<span class="pill pill-available">Available for Exchange</span>' : ''}
            </div>
            <div class="book-foot" style="flex-wrap:wrap; margin-top:10px;">
              <button class="btn btn-primary btn-sm" data-open-book="${book.id}" type="button">Open Reader</button>
              ${safeUrl ? `<a class="btn btn-outline btn-sm" href="${escapeHtml(safeUrl)}" target="_blank" rel="noopener noreferrer">Read Source</a>` : ''}
              <button class="btn btn-danger btn-sm" data-wish-toggle="${book.id}" type="button">Remove</button>
            </div>
          </div>
        </article>
      `;
    }).join('')}</div>`;
  }

  function renderSuggestions(user) {
    const selected = new Set(Array.isArray(user.interests) ? user.interests : []);
    document.getElementById('interestChips').innerHTML = GENRES.map((g) => `
      <button type="button" class="chip ${selected.has(g) ? 'active' : ''}" data-interest="${escapeHtml(g)}">${escapeHtml(g)}</button>
    `).join('');
    const recs = computeSuggestions(user, 18);
    document.getElementById('suggestionsGrid').innerHTML = recs.length
      ? recs.map((s) => renderBookCard(s.book, user, s.reason)).join('')
      : `<div class="card empty-card"><h3>You've read them all!</h3><p>Explore more genres or update your reading history.</p></div>`;
  }

  function renderHistory(user) {
    document.querySelectorAll('[data-hist-filter]').forEach((c) => {
      c.classList.toggle('active', c.getAttribute('data-hist-filter') === state.historyFilter);
    });
    const entries = getUserHistory(user.id)
      .filter((h) => state.historyFilter === 'All' || h.status === state.historyFilter)
      .sort((a, b) => b.updatedAt - a.updatedAt);

    const el = document.getElementById('historyContainer');
    if (!entries.length) {
      el.innerHTML = `<div class="card empty-card"><h3>No reading history yet</h3><p>Books you open and read are tracked here with progress percentages and dates.</p><button class="btn btn-primary" data-nav-go="reading" type="button">Explore Reading</button></div>`;
      return;
    }
    el.innerHTML = `<div class="books-grid">${entries.map((entry) => {
      const book = BOOKS.find((b) => b.id === entry.bookId);
      if (!book) return '';
      return `
        <article class="card book-card">
          ${renderCover(book)}
          <div class="book-info">
            <div class="row-between">
              <span class="pill ${statusPillClass(entry.status === 'Completed' ? 'Completed' : 'Accepted')}">${escapeHtml(entry.status)}</span>
              <span class="muted small">${formatDate(entry.updatedAt)}</span>
            </div>
            <h3 class="book-title">${escapeHtml(book.title)}</h3>
            <p class="book-author">${escapeHtml(book.author)}</p>
            <div class="progress-rail" style="margin:6px 0;"><div class="progress-fill" style="width:${Number(entry.progress) || 0}%"></div></div>
            <span class="muted small">${Number(entry.progress) || 0}% completed</span>
            <div class="book-foot" style="flex-wrap:wrap; margin-top:6px;">
              <button class="btn btn-outline btn-sm" data-open-book="${book.id}" type="button">Open Reader</button>
              ${entry.status !== 'Completed' ? `<button class="btn btn-primary btn-sm" data-hist-complete="${book.id}" type="button">Complete</button>` : ''}
              <button class="btn btn-danger btn-sm" data-hist-remove="${book.id}" type="button">Remove</button>
            </div>
          </div>
        </article>
      `;
    }).join('')}</div>`;
  }

  function renderAll() {
    const user = getCurrentUser();
    if (!user) return;
    const metrics = getDashboardMetrics(user);
    renderSidebar(user, metrics);
    renderHome(user, metrics);
    renderReading(user);
    renderExchange(user, metrics);
    renderWishlist(user);
    renderSuggestions(user);
    renderHistory(user);
  }

  // --- Reader Modal ---
  function openReader(bookId) {
    const user = getCurrentUser();
    if (!user) return;
    const book = BOOKS.find((b) => b.id === Number(bookId));
    if (!book) return;
    state.activeBookId = book.id;
    // Automatically log access in Reading History if not yet tracked
    if (!getUserHistory(user.id).some((h) => h.bookId === book.id)) {
      recordReadingHistory(book.id, 10, 'Currently Reading', false);
    }
    document.getElementById('readerModal').hidden = false;
    document.body.style.overflow = 'hidden';
    renderReader();
  }

  function closeReader() {
    state.activeBookId = null;
    state.distractionFree = false;
    document.getElementById('readerModal').hidden = true;
    document.getElementById('readerModalContent').classList.remove('distraction-free');
    document.body.style.overflow = '';
  }

  function renderReader() {
    const user = getCurrentUser();
    const book = BOOKS.find((b) => b.id === state.activeBookId);
    if (!user || !book) return;
    const saved = getUserWishlist(user.id).includes(book.id);
    const hist = getUserHistory(user.id).find((h) => h.bookId === book.id);
    const pct = hist ? Number(hist.progress) || 0 : 0;
    const safeUrl = safeHttpsUrl(book.readingUrl);
    const avail = isBookAvailableForExchange(book.title);
    const yearText = book.yearPublished < 0 ? `${-book.yearPublished} BCE` : `${book.yearPublished}`;

    document.getElementById('readerWishlistBtn').textContent = saved ? 'Saved ✓' : 'Save to Wishlist';
    document.getElementById('readerProgressFill').style.width = `${pct}%`;

    const theme = document.documentElement.getAttribute('data-theme');
    const useWarm = state.readerSettings.warmPaper || theme === 'eye';
    const paper = document.getElementById('readerPaperPane');
    paper.classList.toggle('warm-paper', useWarm);
    paper.classList.toggle('narrow-margins', !state.readerSettings.wideMargins);
    paper.style.fontSize = `${state.readerSettings.fontSize}px`;
    paper.style.lineHeight = String(state.readerSettings.lineHeight);

    document.getElementById('fontSizeValue').textContent = `${state.readerSettings.fontSize}px`;
    document.getElementById('lineHeightValue').textContent = `${state.readerSettings.lineHeight.toFixed(1)}×`;
    document.getElementById('readerWarmPaperBtn').classList.toggle('active', useWarm);
    document.getElementById('readerMarginsBtn').classList.toggle('active', state.readerSettings.wideMargins);

    document.getElementById('readerMetaPane').innerHTML = `
      <div style="display:flex; gap:14px; align-items:flex-start;">
        ${renderCover(book, 'lg')}
        <div>
          <span class="pill pill-genre">${escapeHtml(book.genre)}</span>
          <h3 id="readerTitle" class="serif-subtitle" style="margin-top:6px;">${escapeHtml(book.title)}</h3>
          <p class="muted small">by ${escapeHtml(book.author)}</p>
          <p class="muted small">${yearText} · ~${book.pagesEstimate} pages</p>
          <p class="source-tag" style="margin-top:6px;">${escapeHtml(book.sourceName)}</p>
          ${avail ? '<span class="pill pill-available" style="margin-top:6px;">Available to Exchange</span>' : ''}
        </div>
      </div>
      <p class="muted small">${escapeHtml(book.description)}</p>
      ${safeUrl ? `<a class="btn btn-primary" href="${escapeHtml(safeUrl)}" target="_blank" rel="noopener noreferrer">${book.isAuthorizedPreview ? 'Open Authorized Preview ↗' : 'Open Full Book Source ↗'}</a>` : ''}
      <div style="border-top:1px solid var(--border); padding-top:12px;">
        <div class="row-between">
          <strong>Reading Progress</strong>
          <span id="readerPctLabel" style="color:var(--primary); font-weight:700;">${pct}%</span>
        </div>
        <input type="range" id="readerProgressRange" min="0" max="100" value="${pct}" style="padding:0; margin:8px 0;" />
        <div style="display:flex; gap:8px;">
          <button class="btn btn-outline btn-sm" id="saveProgressBtn" style="flex:1;" type="button">Save Progress</button>
          <button class="btn btn-primary btn-sm" id="markCompletedBtn" style="flex:1;" type="button">Completed</button>
        </div>
      </div>
    `;

    paper.innerHTML = `
      <span class="reader-excerpt-label">${book.isAuthorizedPreview ? 'Reader Overview' : 'Comfortable Reading Excerpt'}</span>
      <h2>${escapeHtml(book.title)}</h2>
      <p style="opacity:0.75; margin-top:0;">${escapeHtml(book.author)}</p>
      <hr style="border:0; border-top:1px solid currentColor; opacity:0.16; margin:20px 0;" />
      <p>${escapeHtml(book.excerpt)}</p>
      <p style="opacity:0.78; font-size:0.9em; margin-top:24px;">
        Continue reading the complete ${book.isAuthorizedPreview ? 'authorized edition preview' : 'open-access edition'} directly on <strong>${escapeHtml(book.sourceName)}</strong>.
      </p>
      ${safeUrl ? `<p style="font-family:var(--font-sans); font-size:0.8rem;"><a href="${escapeHtml(safeUrl)}" target="_blank" rel="noopener noreferrer" style="color:var(--primary); word-break:break-all;">${escapeHtml(safeUrl)}</a></p>` : ''}
    `;

    document.getElementById('readerProgressRange')?.addEventListener('input', (e) => {
      const val = Number(e.target.value) || 0;
      document.getElementById('readerPctLabel').textContent = `${val}%`;
      document.getElementById('readerProgressFill').style.width = `${val}%`;
    });
    document.getElementById('saveProgressBtn')?.addEventListener('click', () => {
      const val = Math.max(10, Number(document.getElementById('readerProgressRange').value) || 0);
      recordReadingHistory(book.id, val, val >= 100 ? 'Completed' : 'Currently Reading', true);
    });
    document.getElementById('markCompletedBtn')?.addEventListener('click', () => {
      recordReadingHistory(book.id, 100, 'Completed', true);
    });
  }

  // --- Mutations ---
  function toggleWishlist(bookId) {
    const user = getCurrentUser();
    if (!user) return;
    const map = getWishlists();
    const list = new Set(Array.isArray(map[user.id]) ? map[user.id] : []);
    const added = !list.has(bookId);
    if (added) list.add(bookId); else list.delete(bookId);
    map[user.id] = Array.from(list);
    saveJson(STORE_KEYS.wishlists, map);
    renderAll();
    if (state.activeBookId === bookId) renderReader();
    toast(added ? 'Added to wishlist.' : 'Removed from wishlist.');
  }

  function recordReadingHistory(bookId, progress, status, showNotice = true) {
    const user = getCurrentUser();
    if (!user) return;
    const map = getAllHistory();
    const entries = Array.isArray(map[user.id]) ? map[user.id] : [];
    const safePct = Math.max(0, Math.min(100, Number(progress) || 0));
    const finalStatus = status || (safePct >= 100 ? 'Completed' : 'Currently Reading');
    const existing = entries.find((e) => e.bookId === bookId);
    if (existing) {
      existing.progress = finalStatus === 'Completed' ? 100 : safePct;
      existing.status = finalStatus;
      existing.updatedAt = Date.now();
    } else {
      entries.push({ bookId, progress: finalStatus === 'Completed' ? 100 : safePct, status: finalStatus, startedAt: Date.now(), updatedAt: Date.now() });
    }
    map[user.id] = entries;
    saveJson(STORE_KEYS.history, map);
    renderAll();
    if (state.activeBookId === bookId && showNotice) renderReader();
    if (showNotice) toast(finalStatus === 'Completed' ? 'Marked as Completed!' : 'Reading progress saved.');
  }

  function removeReadingHistory(bookId) {
    const user = getCurrentUser();
    if (!user) return;
    const map = getAllHistory();
    map[user.id] = (map[user.id] || []).filter((e) => e.bookId !== bookId);
    saveJson(STORE_KEYS.history, map);
    renderAll();
    toast('Removed from reading history.');
  }

  function toggleInterest(genre) {
    const user = getCurrentUser();
    if (!user || !GENRES.includes(genre)) return;
    const users = getUsers();
    const target = users.find((u) => u.id === user.id);
    if (!target) return;
    const set = new Set(Array.isArray(target.interests) ? target.interests : []);
    if (set.has(genre)) set.delete(genre); else set.add(genre);
    target.interests = Array.from(set);
    saveJson(STORE_KEYS.users, users);
    renderAll();
  }

  function openAddExchange() {
    document.getElementById('exGenre').innerHTML = GENRES.map((g) => `<option>${escapeHtml(g)}</option>`).join('');
    document.getElementById('addExchangeForm').reset();
    document.getElementById('exFormError').hidden = true;
    document.getElementById('addExchangeModal').hidden = false;
  }

  function readImageFile(file) {
    return new Promise((resolve, reject) => {
      if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
        return reject(new Error('Only PNG, JPG, or WebP cover images are allowed.'));
      }
      if (file.size > 1.5 * 1024 * 1024) {
        return reject(new Error('Cover image must be under 1.5 MB.'));
      }
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.onerror = () => reject(new Error('Could not read the selected image.'));
      reader.readAsDataURL(file);
    });
  }

  // --- Event Listeners ---
  function bindEvents() {
    // Gate auth tabs & form
    document.getElementById('gateTabLogin').addEventListener('click', () => { state.authMode = 'login'; renderAuthGateForm(); });
    document.getElementById('gateTabRegister').addEventListener('click', () => { state.authMode = 'register'; renderAuthGateForm(); });
    document.getElementById('gateAuthForm').addEventListener('submit', handleGateSubmit);

    // Logout
    document.getElementById('sidebarLogoutBtn').addEventListener('click', () => {
      localStorage.removeItem(STORE_KEYS.session);
      syncAuthVisibility();
      toast('Signed out of BookBridge.');
    });

    // Global delegated clicks
    document.addEventListener('click', (e) => {
      const themeBtn = e.target.closest('[data-theme-set]');
      if (themeBtn) { applyTheme(themeBtn.getAttribute('data-theme-set')); return; }

      const navLink = e.target.closest('[data-nav], [data-nav-go]');
      if (navLink) {
        e.preventDefault();
        navigateTo(navLink.getAttribute('data-nav') || navLink.getAttribute('data-nav-go'));
        return;
      }

      if (!getCurrentUser()) return;

      const wishBtn = e.target.closest('[data-wish-toggle]');
      if (wishBtn) { e.stopPropagation(); toggleWishlist(Number(wishBtn.getAttribute('data-wish-toggle'))); return; }

      const openBook = e.target.closest('[data-open-book]');
      if (openBook) { openReader(Number(openBook.getAttribute('data-open-book'))); return; }

      const genreChip = e.target.closest('[data-genre]');
      if (genreChip) { state.selectedGenre = genreChip.getAttribute('data-genre'); renderReading(getCurrentUser()); return; }

      const interestChip = e.target.closest('[data-interest]');
      if (interestChip) { toggleInterest(interestChip.getAttribute('data-interest')); return; }

      const exStatus = e.target.closest('[data-ex-status]');
      if (exStatus) { state.exchangeStatus = exStatus.getAttribute('data-ex-status'); renderExchange(getCurrentUser(), getDashboardMetrics(getCurrentUser())); return; }

      const exTab = e.target.closest('[data-ex-tab]');
      if (exTab) { state.exchangeTab = exTab.getAttribute('data-ex-tab'); renderExchange(getCurrentUser(), getDashboardMetrics(getCurrentUser())); return; }

      const histFilter = e.target.closest('[data-hist-filter]');
      if (histFilter) { state.historyFilter = histFilter.getAttribute('data-hist-filter'); renderHistory(getCurrentUser()); return; }

      const histDone = e.target.closest('[data-hist-complete]');
      if (histDone) { recordReadingHistory(Number(histDone.getAttribute('data-hist-complete')), 100, 'Completed', true); return; }

      const histRm = e.target.closest('[data-hist-remove]');
      if (histRm) { removeReadingHistory(Number(histRm.getAttribute('data-hist-remove'))); return; }

      if (e.target.closest('[data-open-add-exchange]')) { openAddExchange(); return; }

      const delBtn = e.target.closest('[data-delete-listing]');
      if (delBtn) {
        const user = getCurrentUser();
        const id = delBtn.getAttribute('data-delete-listing');
        const listings = getListings();
        const target = listings.find((l) => l.id === id);
        if (target && target.ownerId === user.id) {
          saveJson(STORE_KEYS.listings, listings.filter((l) => l.id !== id));
          saveJson(STORE_KEYS.requests, getRequests().filter((r) => r.listingId !== id));
          renderAll();
          toast('Listing removed.');
        }
        return;
      }

      const reqBtn = e.target.closest('[data-request-listing]');
      if (reqBtn) {
        const id = reqBtn.getAttribute('data-request-listing');
        const listing = getListings().find((l) => l.id === id);
        if (!listing) return;
        state.requestListingId = id;
        document.getElementById('reqExchangeTargetText').textContent = `Propose a swap for "${listing.title}" listed by ${listing.ownerName}.`;
        document.getElementById('requestExchangeForm').reset();
        document.getElementById('reqFormError').hidden = true;
        document.getElementById('requestExchangeModal').hidden = false;
        return;
      }

      const respondBtn = e.target.closest('[data-req-respond]');
      if (respondBtn) {
        const user = getCurrentUser();
        const reqId = respondBtn.getAttribute('data-req-id');
        const accept = respondBtn.getAttribute('data-req-respond') === 'accept';
        const reqs = getRequests();
        const req = reqs.find((r) => r.id === reqId);
        if (!req || req.ownerId !== user.id || req.status !== 'Pending') return;
        const listings = getListings();
        const listing = listings.find((l) => l.id === req.listingId);
        req.status = accept ? 'Accepted' : 'Rejected';
        req.updatedAt = Date.now();
        if (accept) {
          reqs.forEach((other) => {
            if (other.listingId === req.listingId && other.id !== req.id && other.status === 'Pending') {
              other.status = 'Rejected';
              other.updatedAt = Date.now();
            }
          });
          if (listing) listing.status = 'Accepted';
        } else if (listing && listing.status === 'Exchange Requested') {
          listing.status = 'Available';
        }
        saveJson(STORE_KEYS.requests, reqs);
        saveJson(STORE_KEYS.listings, listings);
        renderAll();
        toast(accept ? 'Exchange request accepted!' : 'Exchange request declined.');
        return;
      }

      const completeBtn = e.target.closest('[data-req-complete]');
      if (completeBtn) {
        const user = getCurrentUser();
        const reqId = completeBtn.getAttribute('data-req-complete');
        const reqs = getRequests();
        const req = reqs.find((r) => r.id === reqId);
        if (!req || (req.ownerId !== user.id && req.requesterId !== user.id) || req.status !== 'Accepted') return;
        req.status = 'Completed';
        req.updatedAt = Date.now();
        const listings = getListings();
        const listing = listings.find((l) => l.id === req.listingId);
        if (listing) listing.status = 'Completed';
        saveJson(STORE_KEYS.requests, reqs);
        saveJson(STORE_KEYS.listings, listings);
        renderAll();
        toast('Exchange marked as completed!');
      }
    });

    // Sidebar toggle on smaller desktop windows
    document.getElementById('mobileMenuBtn').addEventListener('click', (e) => {
      const sb = document.getElementById('sidebar');
      const open = sb.classList.toggle('open');
      e.currentTarget.setAttribute('aria-expanded', String(open));
    });

    // Quick topbar search
    document.getElementById('topbarSearchForm').addEventListener('submit', (e) => {
      e.preventDefault();
      if (!getCurrentUser()) return;
      state.readingQuery = document.getElementById('topbarSearchInput').value;
      state.selectedGenre = 'All';
      document.getElementById('readingSearchInput').value = state.readingQuery;
      navigateTo('reading');
    });

    // Reading search
    document.getElementById('readingSearchInput').addEventListener('input', (e) => {
      state.readingQuery = e.target.value;
      if (getCurrentUser()) renderReading(getCurrentUser());
    });
    document.getElementById('readingClearBtn').addEventListener('click', () => {
      state.readingQuery = '';
      state.selectedGenre = 'All';
      document.getElementById('readingSearchInput').value = '';
      document.getElementById('topbarSearchInput').value = '';
      if (getCurrentUser()) renderReading(getCurrentUser());
    });

    // Exchange search & forms
    document.getElementById('exchangeSearchInput').addEventListener('input', (e) => {
      state.exchangeQuery = e.target.value;
      if (getCurrentUser()) renderExchange(getCurrentUser(), getDashboardMetrics(getCurrentUser()));
    });
    document.getElementById('openAddExchangeBtn').addEventListener('click', openAddExchange);
    document.getElementById('addExchangeCloseBtn').addEventListener('click', () => { document.getElementById('addExchangeModal').hidden = true; });
    document.getElementById('addExchangeCancelBtn').addEventListener('click', () => { document.getElementById('addExchangeModal').hidden = true; });

    document.getElementById('addExchangeForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const user = getCurrentUser();
      if (!user) return;
      const errEl = document.getElementById('exFormError');
      errEl.hidden = true;

      const title = document.getElementById('exTitle').value.trim();
      const author = document.getElementById('exAuthor').value.trim();
      const genre = document.getElementById('exGenre').value;
      const condition = document.getElementById('exCondition').value;
      const description = document.getElementById('exDescription').value.trim();
      const file = document.getElementById('exCoverInput').files?.[0];

      let coverDataUrl = null;
      if (file) {
        try { coverDataUrl = await readImageFile(file); }
        catch (err) { errEl.textContent = err.message; errEl.hidden = false; return; }
      }

      const listings = getListings();
      listings.unshift({
        id: makeId(), ownerId: user.id, ownerName: user.name,
        title, author, genre, condition, description, coverDataUrl,
        status: 'Available', createdAt: Date.now()
      });
      saveJson(STORE_KEYS.listings, listings);
      document.getElementById('addExchangeModal').hidden = true;
      state.exchangeTab = 'mine';
      renderAll();
      toast(`Listed "${title}" for exchange.`);
    });

    document.getElementById('reqExchangeCloseBtn').addEventListener('click', () => { document.getElementById('requestExchangeModal').hidden = true; });
    document.getElementById('reqExchangeCancelBtn').addEventListener('click', () => { document.getElementById('requestExchangeModal').hidden = true; });
    document.getElementById('requestExchangeForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const user = getCurrentUser();
      if (!user) return;
      const errEl = document.getElementById('reqFormError');
      errEl.hidden = true;

      const listings = getListings();
      const listing = listings.find((l) => l.id === state.requestListingId);
      if (!listing || listing.ownerId === user.id) {
        errEl.textContent = 'Invalid exchange target.'; errEl.hidden = false; return;
      }
      const offeredBook = document.getElementById('reqOfferedBook').value.trim();
      const message = document.getElementById('reqMessage').value.trim();
      const reqs = getRequests();
      if (reqs.some((r) => r.listingId === listing.id && r.requesterId === user.id && r.status === 'Pending')) {
        errEl.textContent = 'You already have a pending request for this book.'; errEl.hidden = false; return;
      }
      reqs.unshift({
        id: makeId(), listingId: listing.id, listingTitle: listing.title,
        requesterId: user.id, requesterName: user.name,
        ownerId: listing.ownerId, ownerName: listing.ownerName,
        offeredBook, message, status: 'Pending',
        createdAt: Date.now(), updatedAt: Date.now()
      });
      listing.status = 'Exchange Requested';
      saveJson(STORE_KEYS.requests, reqs);
      saveJson(STORE_KEYS.listings, listings);
      document.getElementById('requestExchangeModal').hidden = true;
      state.exchangeTab = 'requests';
      renderAll();
      toast(`Exchange request sent for "${listing.title}".`);
    });

    // Reader controls
    document.getElementById('readerCloseBtn').addEventListener('click', closeReader);
    document.getElementById('readerComfortToggle').addEventListener('click', () => {
      const panel = document.getElementById('readerComfortPanel');
      panel.hidden = !panel.hidden;
    });
    document.getElementById('readerDistractionToggle').addEventListener('click', () => {
      state.distractionFree = !state.distractionFree;
      document.getElementById('readerModalContent').classList.toggle('distraction-free', state.distractionFree);
    });
    document.getElementById('readerWishlistBtn').addEventListener('click', () => {
      if (state.activeBookId) toggleWishlist(state.activeBookId);
    });
    const saveReader = () => { saveJson(STORE_KEYS.reader, state.readerSettings); renderReader(); };
    document.getElementById('fontDecBtn').addEventListener('click', () => { state.readerSettings.fontSize = Math.max(14, state.readerSettings.fontSize - 2); saveReader(); });
    document.getElementById('fontIncBtn').addEventListener('click', () => { state.readerSettings.fontSize = Math.min(28, state.readerSettings.fontSize + 2); saveReader(); });
    document.getElementById('lineDecBtn').addEventListener('click', () => { state.readerSettings.lineHeight = Math.max(1.3, Number((state.readerSettings.lineHeight - 0.15).toFixed(2))); saveReader(); });
    document.getElementById('lineIncBtn').addEventListener('click', () => { state.readerSettings.lineHeight = Math.min(2.2, Number((state.readerSettings.lineHeight + 0.15).toFixed(2))); saveReader(); });
    document.getElementById('readerWarmPaperBtn').addEventListener('click', () => { state.readerSettings.warmPaper = !state.readerSettings.warmPaper; saveReader(); });
    document.getElementById('readerMarginsBtn').addEventListener('click', () => { state.readerSettings.wideMargins = !state.readerSettings.wideMargins; saveReader(); });

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        closeReader();
        document.getElementById('addExchangeModal').hidden = true;
        document.getElementById('requestExchangeModal').hidden = true;
      }
    });
  }

  function init() {
    applyTheme(localStorage.getItem(STORE_KEYS.theme) || 'light');
    bindEvents();
    const initialHash = window.location.hash.replace('#', '');
    if (PAGE_TITLES[initialHash]) state.page = initialHash;
    syncAuthVisibility();
    if (getCurrentUser()) navigateTo(state.page);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
