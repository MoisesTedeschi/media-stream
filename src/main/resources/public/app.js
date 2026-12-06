const els = {
  loginView: document.getElementById("login-view"),
  libraryView: document.getElementById("library-view"),
  playerView: document.getElementById("player-view"),
  userBar: document.getElementById("user-bar"),
  userName: document.getElementById("user-name"),
  loginForm: document.getElementById("login-form"),
  loginError: document.getElementById("login-error"),
  username: document.getElementById("username"),
  password: document.getElementById("password"),
  libraryGrid: document.getElementById("library-grid"),
  libraryStatus: document.getElementById("library-status"),
  libraryEmpty: document.getElementById("library-empty"),
  continueWatching: document.getElementById("continue-watching"),
  continueWatchingList: document.getElementById("continue-watching-list"),
  filters: document.querySelectorAll(".filter[data-type]"),
  favoritesFilter: document.getElementById("favorites-filter"),
  searchInput: document.getElementById("search-input"),
  scanButton: document.getElementById("scan-button"),
  playerTitle: document.getElementById("player-title"),
  playerFiles: document.getElementById("player-files"),
  backButton: document.getElementById("back-button"),
  logoutButton: document.getElementById("logout-button"),
};

const state = { currentType: "", query: "", favoritesOnly: false };

async function request(path, { method = "GET", body } = {}) {
  const init = { method, credentials: "same-origin", headers: {} };
  if (body !== undefined) {
    init.headers["Content-Type"] = "application/json";
    init.body = JSON.stringify(body);
  }
  const response = await fetch(path, init);
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  return { ok: response.ok, status: response.status, data };
}

function show(view) {
  for (const v of [els.loginView, els.libraryView, els.playerView]) {
    v.hidden = v !== view;
  }
}

function setUser(username) {
  if (username) {
    els.userName.textContent = username;
    els.userBar.hidden = false;
  } else {
    els.userName.textContent = "";
    els.userBar.hidden = true;
  }
}

async function checkSession() {
  const { status, data } = await request("/api/auth/me");
  if (status === 200) {
    setUser(data.username);
    await loadLibrary();
  } else {
    setUser(null);
    show(els.loginView);
  }
}

async function login(event) {
  event.preventDefault();
  const { status, data } = await request("/api/auth/login", {
    method: "POST",
    body: { username: els.username.value, password: els.password.value },
  });
  if (status === 200) {
    els.loginError.hidden = true;
    els.loginForm.reset();
    // The login response body is empty; re-check the session to resolve the
    // user name and load the library.
    await checkSession();
    return;
  }
  els.loginError.textContent = "Invalid username or password.";
  els.loginError.hidden = false;
}

async function logout() {
  await request("/api/auth/logout", { method: "POST" });
  setUser(null);
  show(els.loginView);
}

async function loadLibrary() {
  const params = new URLSearchParams({ size: "100" });
  if (state.favoritesOnly) {
    params.set("favorites", "true");
  } else {
    if (state.currentType) {
      params.set("type", state.currentType);
    }
    if (state.query.trim()) {
      params.set("q", state.query.trim());
    }
  }
  els.libraryStatus.textContent = "";
  els.libraryGrid.replaceChildren();
  const { ok, status, data } = await request(`/api/library?${params}`);
  if (!ok) {
    if (status === 401) {
      setUser(null);
      show(els.loginView);
      return;
    }
    els.libraryStatus.textContent = "Could not load the library.";
    return;
  }
  const items = data?.items ?? [];
  renderLibrary(items);
  els.libraryEmpty.hidden = items.length !== 0;
  show(els.libraryView);
  await loadContinueWatching();
}

function renderLibrary(items) {
  const fragment = document.createDocumentFragment();
  for (const item of items) {
    const li = document.createElement("li");
    li.className = "card";

    const button = document.createElement("button");
    button.type = "button";
    button.className = "item";
    button.addEventListener("click", () => openItem(item));

    const poster = document.createElement("span");
    poster.className = "item-poster";
    poster.setAttribute("aria-hidden", "true");
    const img = document.createElement("img");
    img.alt = "";
    img.loading = "lazy";
    img.src = `/api/media/${item.id}/poster`;
    img.addEventListener("error", () => {
      poster.classList.add("no-poster");
      poster.textContent = initialOf(item.title);
    }, { once: true });
    poster.append(img);

    const type = document.createElement("span");
    type.className = "item-type";
    type.textContent = typeLabel(item.type);

    const title = document.createElement("span");
    title.className = "item-title";
    title.textContent = item.title;

    const meta = document.createElement("span");
    meta.className = "item-meta";
    meta.textContent = [item.year, formatDuration(item.durationSeconds)]
      .filter(Boolean)
      .join(" · ");

    button.append(poster, type, title, meta);

    const favorite = document.createElement("button");
    favorite.type = "button";
    favorite.className = "favorite-toggle";
    setFavoriteButton(favorite, item.favorite);
    favorite.addEventListener("click", () => toggleFavorite(item, favorite));

    li.append(button, favorite);
    fragment.append(li);
  }
  els.libraryGrid.replaceChildren(fragment);
}

function setFavoriteButton(button, favorite) {
  button.classList.toggle("favorited", favorite);
  button.setAttribute("aria-pressed", String(favorite));
  button.setAttribute("aria-label", favorite ? "Remove from favorites" : "Add to favorites");
  button.textContent = favorite ? "★" : "☆";
}

async function toggleFavorite(item, button) {
  const method = item.favorite ? "DELETE" : "PUT";
  const { ok } = await request(`/api/favorites/${item.id}`, { method });
  if (!ok) {
    return;
  }
  item.favorite = !item.favorite;
  if (state.favoritesOnly) {
    await loadLibrary();
  } else {
    setFavoriteButton(button, item.favorite);
  }
}

async function loadContinueWatching() {
  const { ok, data } = await request("/api/progress");
  renderContinueWatching(ok ? (data ?? []) : []);
}

function renderContinueWatching(items) {
  els.continueWatching.hidden = items.length === 0;
  els.continueWatchingList.replaceChildren();
  const fragment = document.createDocumentFragment();
  for (const item of items) {
    fragment.append(buildContinueItem(item));
  }
  els.continueWatchingList.replaceChildren(fragment);
}

function buildContinueItem(item) {
  const li = document.createElement("li");
  const button = document.createElement("button");
  button.type = "button";
  button.className = "item";
  button.addEventListener("click", () => openItemById(item));

  const poster = document.createElement("span");
  poster.className = "item-poster";
  poster.setAttribute("aria-hidden", "true");
  const img = document.createElement("img");
  img.alt = "";
  img.loading = "lazy";
  img.src = `/api/media/${item.mediaItemId}/poster`;
  img.addEventListener("error", () => {
    poster.classList.add("no-poster");
    poster.textContent = initialOf(item.title);
  }, { once: true });
  poster.append(img);

  const type = document.createElement("span");
  type.className = "item-type";
  type.textContent = typeLabel(item.type);

  const title = document.createElement("span");
  title.className = "item-title";
  title.textContent = item.title;

  const meta = document.createElement("span");
  meta.className = "item-meta";
  meta.textContent = resumeLabel(item);

  button.append(poster, type, title, meta);
  li.append(button);
  return li;
}

function resumeLabel(item) {
  const duration = Number(item.durationSeconds);
  const position = Number(item.positionSeconds);
  const remaining = duration > 0 ? duration - position : 0;
  return [item.fileName, remaining > 0 ? `${formatDuration(remaining)} left` : null]
    .filter(Boolean)
    .join(" · ");
}

async function openItemById(continueItem) {
  await openItem({ id: continueItem.mediaItemId, title: continueItem.title, type: continueItem.type });
}

async function openItem(item) {
  els.playerTitle.textContent = item.title;
  els.playerFiles.replaceChildren();
  show(els.playerView);

  const { ok, data } = await request(`/api/media/${item.id}/files`);
  if (!ok) {
    const message = document.createElement("p");
    message.className = "error";
    message.textContent = data?.message ?? "Could not load playable files.";
    els.playerFiles.append(message);
    return;
  }
  renderFiles(item, data ?? []);
}

function renderFiles(item, files) {
  const fragment = document.createDocumentFragment();
  for (const file of files) {
    fragment.append(buildMedia(item, file));
  }
  if (files.length === 0) {
    const empty = document.createElement("p");
    empty.className = "status";
    empty.textContent = "No playable files found.";
    fragment.append(empty);
  }
  els.playerFiles.replaceChildren(fragment);
}

function buildMedia(item, file) {
  const figure = document.createElement("figure");
  figure.className = "media";

  const caption = document.createElement("figcaption");
  caption.textContent = file.name;
  figure.append(caption);

  if (file.directPlayable) {
    const media = document.createElement(file.kind === "audio" ? "audio" : "video");
    media.controls = true;
    media.preload = "metadata";
    media.src = file.playUrl;
    if (media instanceof HTMLVideoElement) {
      media.width = 1280;
      media.height = 720;
      trackProgress(media, item, file);
    }
    figure.append(media);
    return figure;
  }

  // Non-direct files are streamed as HLS.
  const video = document.createElement("video");
  video.controls = true;
  video.preload = "metadata";
  video.width = 1280;
  video.height = 720;
  if (video.canPlayType("application/vnd.apple.mpegurl")) {
    video.src = file.playUrl;
  } else if (window.Hls?.isSupported()) {
    const hls = new window.Hls();
    hls.loadSource(file.playUrl);
    hls.attachMedia(video);
  } else {
    const message = document.createElement("p");
    message.className = "error";
    message.textContent = "This browser cannot play this stream.";
    figure.append(message);
    return figure;
  }
  trackProgress(video, item, file);
  figure.append(video);
  return figure;
}

function trackProgress(video, item, file) {
  let lastSaved = 0;
  let duration = 0;

  video.addEventListener("loadedmetadata", () => {
    duration = video.duration;
    checkResume(video, item, file);
  });

  video.addEventListener("timeupdate", () => {
    const now = Date.now();
    if (now - lastSaved < 5000) {
      return;
    }
    lastSaved = now;
    saveProgress(item.id, file.name, video.currentTime, video.duration || duration);
  });

  video.addEventListener("pause", () => {
    saveProgress(item.id, file.name, video.currentTime, video.duration || duration);
  });

  video.addEventListener("ended", () => {
    saveProgress(item.id, file.name, video.currentTime, video.duration || duration);
  });
}

async function checkResume(video, item, file) {
  const { ok, data } = await request(`/api/progress/${item.id}/${encodeURIComponent(file.name)}`);
  if (!ok || !data) {
    return;
  }
  const position = Number(data.positionSeconds);
  const duration = Number(video.duration || data.durationSeconds);
  if (position > 5 && duration > 0 && position < duration - 10) {
    video.currentTime = position;
  }
}

function saveProgress(mediaItemId, fileName, positionSeconds, durationSeconds) {
  if (!Number.isFinite(positionSeconds)) {
    return;
  }
  request(`/api/progress/${mediaItemId}/${encodeURIComponent(fileName)}`, {
    method: "PUT",
    body: { positionSeconds, durationSeconds: durationSeconds || 0 },
  }).catch(() => {});
}

async function scan() {
  els.scanButton.disabled = true;
  els.libraryStatus.textContent = "Scanning…";
  const { status } = await request("/api/library/scan", { method: "POST" });
  if (status !== 202) {
    els.libraryStatus.textContent = "Scan could not be started.";
    els.scanButton.disabled = false;
    return;
  }
  setTimeout(async () => {
    await loadLibrary();
    els.scanButton.disabled = false;
  }, 4000);
}

function initialOf(title) {
  const trimmed = (title ?? "").trim();
  return trimmed ? trimmed.charAt(0).toUpperCase() : "?";
}

function typeLabel(type) {
  switch (type) {
    case "FILM":
      return "Film";
    case "SERIES":
      return "Series";
    case "MUSIC":
      return "Music";
    default:
      return type ?? "";
  }
}

function formatDuration(seconds) {
  if (!seconds) {
    return null;
  }
  const total = Number(seconds);
  const hours = Math.floor(total / 3600);
  const minutes = Math.round((total % 3600) / 60);
  return hours > 0 ? `${hours}h ${minutes}m` : `${minutes}m`;
}

els.loginForm.addEventListener("submit", login);
els.logoutButton.addEventListener("click", logout);
els.scanButton.addEventListener("click", scan);
els.backButton.addEventListener("click", loadLibrary);

let searchTimer;
els.searchInput.addEventListener("input", () => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => {
    state.query = els.searchInput.value;
    loadLibrary();
  }, 250);
});

for (const filter of els.filters) {
  filter.addEventListener("click", () => {
    state.currentType = filter.dataset.type ?? "";
    state.favoritesOnly = false;
    els.favoritesFilter.classList.remove("active");
    els.favoritesFilter.setAttribute("aria-pressed", "false");
    for (const f of els.filters) {
      f.classList.toggle("active", f === filter);
      f.setAttribute("aria-pressed", String(f === filter));
    }
    loadLibrary();
  });
}

els.favoritesFilter.addEventListener("click", () => {
  state.favoritesOnly = !state.favoritesOnly;
  if (state.favoritesOnly) {
    state.currentType = "";
    for (const f of els.filters) {
      f.classList.remove("active");
      f.setAttribute("aria-pressed", "false");
    }
  }
  els.favoritesFilter.classList.toggle("active", state.favoritesOnly);
  els.favoritesFilter.setAttribute("aria-pressed", String(state.favoritesOnly));
  loadLibrary();
});

checkSession();
