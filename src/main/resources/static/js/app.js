const main = document.getElementById("main");
const banner = document.getElementById("demo-banner");
const toastHost = document.getElementById("toasts");
const confirmDialog = document.getElementById("confirm-dialog");
const themeToggle = document.getElementById("theme-toggle");

const state = {
    status: null,
    libraryView: localStorage.getItem("libraryView") || "grid",
};

initTheme();
bindChrome();
window.addEventListener("popstate", () => {
    window.scrollTo(0, 0);
    render();
});
render();

function initTheme() {
    const saved = localStorage.getItem("theme") || "dark";
    applyTheme(saved);
}

function applyTheme(theme) {
    document.documentElement.dataset.theme = theme;
    localStorage.setItem("theme", theme);
    themeToggle.setAttribute("aria-label", theme === "dark" ? "Switch to light theme" : "Switch to dark theme");
}

function bindChrome() {
    themeToggle.addEventListener("click", () => {
        applyTheme(document.documentElement.dataset.theme === "dark" ? "light" : "dark");
    });
    document.body.addEventListener("click", (event) => {
        const link = event.target.closest("a[data-link]");
        if (!link) return;
        const url = new URL(link.href, location.origin);
        if (url.origin !== location.origin) return;
        event.preventDefault();
        navigate(url.pathname + url.search);
    });
}

function navigate(path) {
    history.pushState({}, "", path);
    window.scrollTo(0, 0);
    render();
}

async function render() {
    highlightNav();
    main.innerHTML = `<div class="loading">Loading…</div>`;
    try {
        if (!state.status) {
            state.status = await api("/api/status");
            if (state.status.mode === "demo") {
                banner.textContent = "Demo mode: add an OMDb key for live results. Search, details, and trending still work from the bundled catalog.";
                banner.classList.remove("hidden");
            }
        }
        const path = location.pathname;
        if (path === "/" || path === "") await renderHome();
        else if (path === "/search") await renderSearch();
        else if (path === "/library") await renderLibrary();
        else if (path === "/collections") await renderCollections();
        else if (path.startsWith("/collections/")) await renderCollectionDetail(path.split("/")[2]);
        else if (path === "/stats") await renderStats();
        else if (path.startsWith("/title/")) await renderTitle(decodeURIComponent(path.slice(7)));
        else {
            main.innerHTML = emptyState("Page not found", "That route is not part of the library.", "/", "Back home");
        }
        main.focus({ preventScroll: true });
    } catch (error) {
        main.innerHTML = errorState(error);
    }
}

function highlightNav() {
    const path = location.pathname;
    document.querySelectorAll("[data-nav]").forEach((link) => {
        const key = link.dataset.nav;
        const active = (key === "home" && path === "/")
            || (key === "search" && path.startsWith("/search"))
            || (key === "library" && path.startsWith("/library"))
            || (key === "collections" && path.startsWith("/collections"))
            || (key === "stats" && path.startsWith("/stats"));
        if (active) link.setAttribute("aria-current", "page");
        else link.removeAttribute("aria-current");
    });
}

async function renderHome() {
    main.innerHTML = `
        <section class="hero">
            <p class="meta">Personal cinema archive</p>
            <h1>Find a film. Keep the ones that stay with you.</h1>
            <p class="lede">Search the catalog, open a title, and build a library with ratings, notes, watchlists, and collections.</p>
            ${searchMarkup("home-search")}
        </section>
        <section class="section"><div class="section-head"><h2>Trending</h2></div><div id="trending" class="row">${skeletons(6)}</div></section>
        <section class="section"><div class="section-head"><h2>Popular</h2></div><div id="popular" class="row">${skeletons(6)}</div></section>
        <section class="section"><div class="section-head"><h2>Recently added</h2><a href="/library" data-link>Open library</a></div><div id="recent" class="row">${skeletons(4)}</div></section>
    `;
    bindSearch(document.getElementById("home-search"));
    const [trending, popular, recent] = await Promise.all([
        api("/api/discover/trending"),
        api("/api/discover/popular"),
        api("/api/library/recent"),
    ]);
    document.getElementById("trending").innerHTML = trending.length ? trending.map(titleCard).join("") : emptyInline("No trending titles yet.");
    document.getElementById("popular").innerHTML = popular.length ? popular.map(titleCard).join("") : emptyInline("No popular titles yet.");
    document.getElementById("recent").innerHTML = recent.length ? recent.map(libraryCard).join("") : emptyInline("Your library is empty. Search for a film to add one.");
    bindPosterFallbacks(main);
    bindQuickActions(main);
}

async function renderSearch() {
    const params = new URLSearchParams(location.search);
    const q = params.get("q") || "";
    const page = Number(params.get("page") || "1");
    main.innerHTML = `
        <h1 class="page-title">Search</h1>
        <p class="lede">Look up a movie or series, then add it to your library or watchlist.</p>
        ${searchMarkup("search-page", q)}
        <div id="results" class="section">${q ? skeletonsGrid(8) : emptyState("Start typing", "Use the search box to find a title.", null, null)}</div>
    `;
    bindSearch(document.getElementById("search-page"), true);
    if (!q) return;
    const data = await api(`/api/search?q=${encodeURIComponent(q)}&page=${page}`);
    const results = document.getElementById("results");
    if (!data.content.length) {
        results.innerHTML = emptyState("No matches", `Nothing turned up for “${q}”. Try another title.`, "/", "Browse trending");
        return;
    }
    results.innerHTML = `
        <div class="section-head"><h2>${data.totalElements} result${data.totalElements === 1 ? "" : "s"}</h2></div>
        <div class="grid">${data.content.map(titleCard).join("")}</div>
        <div class="toolbar">
            <button class="btn" ${page <= 1 ? "disabled" : ""} data-page="${page - 1}">Previous</button>
            <span class="meta">Page ${data.page} of ${data.totalPages}</span>
            <button class="btn" ${page >= data.totalPages ? "disabled" : ""} data-page="${page + 1}">Next</button>
        </div>
    `;
    results.querySelectorAll("[data-page]").forEach((btn) => {
        btn.addEventListener("click", () => navigate(`/search?q=${encodeURIComponent(q)}&page=${btn.dataset.page}`));
    });
    bindPosterFallbacks(results);
    bindQuickActions(results);
}

async function renderTitle(id) {
    const title = await api(`/api/titles/${encodeURIComponent(id)}`);
    const collections = title.inLibrary ? await api("/api/collections") : [];
    const libraryItem = title.libraryId ? await api(`/api/library/${title.libraryId}`) : null;
    const backdrop = title.backdrop || title.poster || "";
    main.innerHTML = `
        <article class="detail-page">
            <div class="detail-hero" style="${backdrop ? `background-image:url('${escapeAttr(backdrop)}')` : ""}"></div>
            <div class="detail">
                <div>${posterMarkup(title.poster, title.title, "poster")}</div>
                <div>
                    <p class="meta">${escapeHtml(title.type || "movie")} · ${title.year || "Year unknown"} · ${escapeHtml(title.runtime || "Runtime n/a")}</p>
                    <h1>${escapeHtml(title.title)}</h1>
                    <div class="chips">${(title.genre || "").split(",").filter(Boolean).map((g) => `<span class="chip">${escapeHtml(g.trim())}</span>`).join("")}</div>
                    <div class="ratings">
                        ${ratingPill("IMDb", title.imdbRating ?? "—")}
                        ${ratingPill("RT", title.rottenTomatoes || "—")}
                        ${ratingPill("Metacritic", title.metascore ?? "—")}
                    </div>
                    <p>${escapeHtml(title.plot || "No plot summary is available.")}</p>
                    <p class="meta"><strong>Director:</strong> ${escapeHtml(title.director || "Unknown")}</p>
                    <p class="meta"><strong>Cast:</strong> ${escapeHtml(title.actors || "Unknown")}</p>
                    ${title.trailerUrl ? `<p><a href="${escapeAttr(title.trailerUrl)}" target="_blank" rel="noopener noreferrer">Watch trailer</a></p>` : ""}
                    <div class="toolbar">
                        ${title.inLibrary
                            ? `<button class="btn" data-remove="${title.libraryId}">Remove from library</button>`
                            : `<button class="btn primary" data-add="${escapeAttr(title.imdbId)}">Add to library</button>
                               <button class="btn" data-watchlist="${escapeAttr(title.imdbId)}">Add to watchlist</button>`}
                    </div>
                    ${libraryItem ? libraryEditor(libraryItem, collections) : ""}
                </div>
            </div>
        </article>
    `;
    bindPosterFallbacks(main);
    bindQuickActions(main);
    if (libraryItem) bindLibraryEditor(libraryItem);
}

async function renderLibrary() {
    const params = new URLSearchParams(location.search);
    const query = {
        q: params.get("q") || "",
        genre: params.get("genre") || "",
        yearFrom: params.get("yearFrom") || "",
        yearTo: params.get("yearTo") || "",
        minRating: params.get("minRating") || "",
        watched: params.get("watched") || "",
        favorite: params.get("favorite") || "",
        collection: params.get("collection") || "",
        sort: params.get("sort") || "addedAt",
        order: params.get("order") || "desc",
        page: params.get("page") || "0",
    };
    const collections = await api("/api/collections");
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => { if (value !== "") search.set(key, value); });
    const data = await api(`/api/library?${search.toString()}`);
    main.innerHTML = `
        <div class="section-head">
            <h1 class="page-title">Library</h1>
            <div class="view-toggle">
                <button class="btn ${state.libraryView === "grid" ? "primary" : ""}" data-view="grid">Grid</button>
                <button class="btn ${state.libraryView === "list" ? "primary" : ""}" data-view="list">List</button>
            </div>
        </div>
        <form id="library-filters" class="filters">
            <label>Search <input class="field" name="q" value="${escapeAttr(query.q)}"></label>
            <label>Genre <input class="field" name="genre" value="${escapeAttr(query.genre)}"></label>
            <label>Year from <input class="field" name="yearFrom" type="number" value="${escapeAttr(query.yearFrom)}"></label>
            <label>Year to <input class="field" name="yearTo" type="number" value="${escapeAttr(query.yearTo)}"></label>
            <label>Min rating <input class="field" name="minRating" type="number" min="0" max="10" step="0.1" value="${escapeAttr(query.minRating)}"></label>
            <label>Watched
                <select name="watched">
                    <option value="">Any</option>
                    <option value="true" ${query.watched === "true" ? "selected" : ""}>Watched</option>
                    <option value="false" ${query.watched === "false" ? "selected" : ""}>Unwatched</option>
                </select>
            </label>
            <label>Favorites
                <select name="favorite">
                    <option value="">Any</option>
                    <option value="true" ${query.favorite === "true" ? "selected" : ""}>Favorites</option>
                </select>
            </label>
            <label>Collection
                <select name="collection">
                    <option value="">Any</option>
                    ${collections.map((c) => `<option value="${c.id}" ${String(c.id) === query.collection ? "selected" : ""}>${escapeHtml(c.name)}</option>`).join("")}
                </select>
            </label>
            <label>Sort
                <select name="sort">
                    ${[["addedAt", "Recently added"], ["title", "Title"], ["year", "Year"], ["rating", "IMDb rating"], ["personalRating", "Your rating"]].map(([value, label]) => `<option value="${value}" ${query.sort === value ? "selected" : ""}>${label}</option>`).join("")}
                </select>
            </label>
            <label>Order
                <select name="order">
                    <option value="desc" ${query.order === "desc" ? "selected" : ""}>Descending</option>
                    <option value="asc" ${query.order === "asc" ? "selected" : ""}>Ascending</option>
                </select>
            </label>
            <button class="btn primary" type="submit">Apply</button>
        </form>
        <div id="library-results"></div>
    `;
    document.getElementById("library-filters").addEventListener("submit", (event) => {
        event.preventDefault();
        const next = new URLSearchParams(new FormData(event.target));
        navigate(`/library?${next.toString()}`);
    });
    main.querySelectorAll("[data-view]").forEach((btn) => {
        btn.addEventListener("click", () => {
            state.libraryView = btn.dataset.view;
            localStorage.setItem("libraryView", state.libraryView);
            renderLibrary();
        });
    });
    const host = document.getElementById("library-results");
    if (!data.content.length) {
        host.innerHTML = emptyState("No movies in this view", "Add a title from search, or clear the filters.", "/search", "Search movies");
        return;
    }
    host.innerHTML = state.libraryView === "list"
        ? `<div class="list">${data.content.map(libraryListItem).join("")}</div>`
        : `<div class="grid">${data.content.map(libraryCard).join("")}</div>`;
    host.insertAdjacentHTML("beforeend", `
        <div class="toolbar">
            <button class="btn" ${data.page <= 0 ? "disabled" : ""} data-lib-page="${data.page - 1}">Previous</button>
            <span class="meta">Page ${data.page + 1} of ${Math.max(data.totalPages, 1)}</span>
            <button class="btn" ${data.page + 1 >= data.totalPages ? "disabled" : ""} data-lib-page="${data.page + 1}">Next</button>
        </div>
    `);
    host.querySelectorAll("[data-lib-page]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const next = new URLSearchParams(location.search);
            next.set("page", btn.dataset.libPage);
            navigate(`/library?${next.toString()}`);
        });
    });
    bindPosterFallbacks(host);
    bindQuickActions(host);
}

async function renderCollections() {
    const collections = await api("/api/collections");
    main.innerHTML = `
        <div class="section-head"><h1 class="page-title">Collections</h1></div>
        <form id="create-collection" class="toolbar">
            <label>Name <input class="field" name="name" maxlength="80" required placeholder="New collection name"></label>
            <label>Description <input class="field" name="description" maxlength="500" placeholder="Optional description"></label>
            <button class="btn primary" type="submit">Create</button>
        </form>
        <div class="collection-grid">
            ${collections.map(collectionCard).join("")}
        </div>
    `;
    document.getElementById("create-collection").addEventListener("submit", async (event) => {
        event.preventDefault();
        const form = new FormData(event.target);
        try {
            await api("/api/collections", { method: "POST", body: { name: form.get("name"), description: form.get("description") } });
            toast("Collection created");
            renderCollections();
        } catch (error) {
            toast(error.message, true);
        }
    });
    bindPosterFallbacks(main);
}

async function renderCollectionDetail(id) {
    const collection = await api(`/api/collections/${id}`);
    main.innerHTML = `
        <p><a href="/collections" data-link>← Collections</a></p>
        <div class="section-head">
            <div>
                <h1 class="page-title">${escapeHtml(collection.name)}</h1>
                <p class="lede">${escapeHtml(collection.description || "No description")}</p>
            </div>
            ${collection.systemCollection ? "" : `<button class="btn danger" id="delete-collection">Delete</button>`}
        </div>
        ${collection.systemCollection ? "" : `
            <form id="rename-collection" class="toolbar">
                <label>Name <input class="field" name="name" value="${escapeAttr(collection.name)}" maxlength="80" required></label>
                <label>Description <input class="field" name="description" value="${escapeAttr(collection.description || "")}" maxlength="500"></label>
                <button class="btn" type="submit">Save</button>
            </form>
        `}
        ${collection.movies.length
            ? `<div class="grid">${collection.movies.map(libraryCard).join("")}</div>`
            : emptyState("This collection is empty", "Add movies from a title page or your library.", "/library", "Open library")}
    `;
    const rename = document.getElementById("rename-collection");
    if (rename) {
        rename.addEventListener("submit", async (event) => {
            event.preventDefault();
            const form = new FormData(rename);
            try {
                await api(`/api/collections/${id}`, { method: "PUT", body: { name: form.get("name"), description: form.get("description") } });
                toast("Collection updated");
                renderCollectionDetail(id);
            } catch (error) {
                toast(error.message, true);
            }
        });
    }
    const del = document.getElementById("delete-collection");
    if (del) {
        del.addEventListener("click", async () => {
            if (!await confirmAction("Delete collection", `Delete “${collection.name}”? Movies stay in your library.`)) return;
            await api(`/api/collections/${id}`, { method: "DELETE" });
            toast("Collection deleted");
            navigate("/collections");
        });
    }
    bindPosterFallbacks(main);
    bindQuickActions(main);
}

async function renderStats() {
    const stats = await api("/api/stats");
    if (!stats.total) {
        main.innerHTML = emptyState("No stats yet", "Add a few movies to see genre and rating trends.", "/search", "Find a movie");
        return;
    }
    main.innerHTML = `
        <h1 class="page-title">Stats</h1>
        <div class="stats-grid">
            ${statCard("Titles", stats.total)}
            ${statCard("Watched", stats.watched)}
            ${statCard("Unwatched", stats.unwatched)}
            ${statCard("Favorites", stats.favorites)}
            ${statCard("Avg IMDb", stats.averageImdbRating ?? "—")}
            ${statCard("Avg yours", stats.averagePersonalRating ?? "—")}
        </div>
        <section class="section"><h2>Watched vs unwatched</h2>${donut(stats.watched, stats.unwatched)}</section>
        <section class="section"><h2>Genres</h2>${bars(stats.genres)}</section>
        <section class="section"><h2>Decades</h2>${bars(stats.decades)}</section>
    `;
}

function searchMarkup(id, value = "") {
    return `
        <div class="search-wrap">
            <form class="search-form" id="${id}" role="search">
                <input type="search" name="q" value="${escapeAttr(value)}" placeholder="Search movies and series" autocomplete="off"
                    role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="${id}-list" aria-label="Search movies and series">
                <button class="btn primary" type="submit">Search</button>
            </form>
            <div class="suggest hidden" id="${id}-list" role="listbox"></div>
        </div>
    `;
}

function bindSearch(form, stayOnPage = false) {
    const input = form.querySelector("input");
    const list = document.getElementById(`${form.id}-list`);
    let items = [];
    let active = -1;
    let timer = 0;

    const close = () => {
        list.classList.add("hidden");
        input.setAttribute("aria-expanded", "false");
        active = -1;
    };

    const paint = () => {
        if (!items.length) {
            close();
            return;
        }
        list.innerHTML = items.map((item, index) => `
            <div role="option" id="${form.id}-opt-${index}" aria-selected="${index === active}">
                ${posterMarkup(item.poster, item.title, "thumb")}
                <span>${escapeHtml(item.title)}</span>
                <span class="meta">${item.year || ""}</span>
            </div>
        `).join("");
        list.classList.remove("hidden");
        input.setAttribute("aria-expanded", "true");
        bindPosterFallbacks(list);
        [...list.children].forEach((option, index) => {
            option.addEventListener("mousedown", (event) => {
                event.preventDefault();
                choose(index);
            });
        });
    };

    const choose = (index) => {
        const item = items[index];
        if (!item) return;
        close();
        navigate(`/title/${encodeURIComponent(item.imdbId)}`);
    };

    input.addEventListener("input", () => {
        clearTimeout(timer);
        timer = setTimeout(async () => {
            const q = input.value.trim();
            if (q.length < 2) {
                items = [];
                close();
                return;
            }
            try {
                items = await api(`/api/search/suggest?q=${encodeURIComponent(q)}`);
                active = -1;
                paint();
            } catch {
                close();
            }
        }, 220);
    });

    input.addEventListener("keydown", (event) => {
        if (list.classList.contains("hidden")) return;
        if (event.key === "ArrowDown") {
            event.preventDefault();
            active = (active + 1) % items.length;
            paint();
        } else if (event.key === "ArrowUp") {
            event.preventDefault();
            active = (active - 1 + items.length) % items.length;
            paint();
        } else if (event.key === "Enter" && active >= 0) {
            event.preventDefault();
            choose(active);
        } else if (event.key === "Escape") {
            close();
        }
    });

    input.addEventListener("blur", () => setTimeout(close, 120));
    form.addEventListener("submit", (event) => {
        event.preventDefault();
        const q = input.value.trim();
        if (!q) return;
        navigate(`/search?q=${encodeURIComponent(q)}`);
        if (stayOnPage) render();
    });
}

function bindQuickActions(root) {
    root.querySelectorAll("[data-add]").forEach((btn) => {
        btn.addEventListener("click", async (event) => {
            event.preventDefault();
            await addTitle(btn.dataset.add);
        });
    });
    root.querySelectorAll("[data-watchlist]").forEach((btn) => {
        btn.addEventListener("click", async (event) => {
            event.preventDefault();
            await addTitle(btn.dataset.watchlist, true);
        });
    });
    root.querySelectorAll("[data-remove]").forEach((btn) => {
        btn.addEventListener("click", async (event) => {
            event.preventDefault();
            if (!await confirmAction("Remove movie", "Remove this title from your library?")) return;
            await api(`/api/library/${btn.dataset.remove}`, { method: "DELETE" });
            toast("Removed from library");
            render();
        });
    });
}

async function addTitle(imdbId, watchlist = false) {
    try {
        const saved = await api("/api/library", { method: "POST", body: { imdbId } });
        toast(watchlist ? `Added ${saved.title} to your watchlist` : `Added ${saved.title} to your library`);
        render();
    } catch (error) {
        toast(error.message, true);
    }
}

function libraryEditor(item, collections) {
    return `
        <section class="section">
            <h2>Your notes</h2>
            <label>Personal rating
                <select id="personal-rating">
                    <option value="">Unrated</option>
                    ${[0.5,1,1.5,2,2.5,3,3.5,4,4.5,5].map((n) => `<option value="${n}" ${item.personalRating === n ? "selected" : ""}>${n} stars</option>`).join("")}
                </select>
            </label>
            <label>Notes
                <textarea id="notes" rows="4" maxlength="2000">${escapeHtml(item.notes || "")}</textarea>
            </label>
            <div class="toolbar">
                <button class="btn" data-flag="watched">${item.watched ? "Mark unwatched" : "Mark watched"}</button>
                <button class="btn" data-flag="favorite">${item.favorite ? "Unfavorite" : "Favorite"}</button>
                <button class="btn primary" id="save-notes">Save notes</button>
            </div>
            <label>Add to collection
                <select id="collection-picker">
                    <option value="">Choose a collection</option>
                    ${collections.map((c) => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join("")}
                </select>
            </label>
        </section>
    `;
}

function bindLibraryEditor(item) {
    document.getElementById("personal-rating").addEventListener("change", async (event) => {
        const value = event.target.value;
        const body = value ? { personalRating: Number(value) } : { clearPersonalRating: true };
        await api(`/api/library/${item.id}`, { method: "PUT", body });
        toast("Rating saved");
        render();
    });
    document.getElementById("save-notes").addEventListener("click", async () => {
        await api(`/api/library/${item.id}`, { method: "PUT", body: { notes: document.getElementById("notes").value } });
        toast("Notes saved");
    });
    main.querySelectorAll("[data-flag]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const flag = btn.dataset.flag;
            await api(`/api/library/${item.id}`, { method: "PUT", body: { [flag]: !item[flag] } });
            toast(flag === "watched" ? "Watch status updated" : "Favorite updated");
            render();
        });
    });
    document.getElementById("collection-picker").addEventListener("change", async (event) => {
        if (!event.target.value) return;
        await api(`/api/collections/${event.target.value}/movies/${item.id}`, { method: "POST" });
        toast("Added to collection");
    });
}

function titleCard(item) {
    const href = `/title/${encodeURIComponent(item.imdbId)}`;
    return `
        <article class="card">
            ${item.imdbRating ? `<span class="badge">${item.imdbRating}</span>` : ""}
            <a class="poster-link" href="${href}" data-link>
                ${posterMarkup(item.poster, item.title, "poster")}
                <div class="card-body">
                    <h3>${escapeHtml(item.title)}</h3>
                    <div class="meta">${item.year || ""} ${item.type ? "· " + escapeHtml(item.type) : ""}</div>
                </div>
            </a>
            <div class="card-actions">
                <button class="btn primary" data-add="${escapeAttr(item.imdbId)}" aria-label="Add ${escapeAttr(item.title)}">+</button>
                <button class="btn" data-watchlist="${escapeAttr(item.imdbId)}">Watchlist</button>
            </div>
        </article>
    `;
}

function libraryCard(item) {
    return `
        <article class="card">
            ${item.imdbRating ? `<span class="badge">${item.imdbRating}</span>` : ""}
            <a class="poster-link" href="/title/${encodeURIComponent(item.imdbId)}" data-link>
                ${posterMarkup(item.poster, item.title, "poster")}
                <div class="card-body">
                    <h3>${escapeHtml(item.title)}</h3>
                    <div class="meta">${item.year || ""} ${item.watched ? "· Watched" : ""} ${item.favorite ? "· ★" : ""}</div>
                </div>
            </a>
            <div class="card-actions">
                <button class="btn" data-remove="${item.id}">Remove</button>
            </div>
        </article>
    `;
}

function libraryListItem(item) {
    return `
        <article class="list-item">
            ${posterMarkup(item.poster, item.title, "poster")}
            <div>
                <a href="/title/${encodeURIComponent(item.imdbId)}" data-link><strong>${escapeHtml(item.title)}</strong></a>
                <div class="meta">${item.year || ""} · ${escapeHtml(item.genre || "Genre n/a")} · ${item.personalRating ? item.personalRating + "★" : "Unrated"}</div>
            </div>
            <div class="row-actions">
                <button class="btn" data-remove="${item.id}">Remove</button>
            </div>
        </article>
    `;
}

function collectionCard(collection) {
    const posters = (collection.posters || []).filter(Boolean).slice(0, 4);
    const collage = posters.length
        ? posters.map((poster) => posterMarkup(poster, collection.name, "poster")).join("")
        : posterMarkup(null, "Empty collection", "poster");
    return `
        <a class="card" href="/collections/${collection.id}" data-link>
            <div class="collage ${posters.length ? "" : "empty-collage"}">
                ${collage}
            </div>
            <div class="card-body">
                <h3>${escapeHtml(collection.name)}</h3>
                <div class="meta">${collection.movieCount} title${collection.movieCount === 1 ? "" : "s"}</div>
            </div>
        </a>
    `;
}

function posterMarkup(src, title, className) {
    if (!src) return `<div class="poster-fallback ${className}" data-title="${escapeAttr(title)}">${escapeHtml(title)}</div>`;
    return `<img class="${className}" src="${escapeAttr(src)}" alt="${escapeAttr(title)} poster" data-title="${escapeAttr(title)}">`;
}

function bindPosterFallbacks(root) {
    root.querySelectorAll("img[data-title]").forEach((img) => {
        img.addEventListener("error", () => {
            const fallback = document.createElement("div");
            fallback.className = `poster-fallback ${img.className}`;
            fallback.textContent = img.dataset.title;
            img.replaceWith(fallback);
        }, { once: true });
    });
}

function ratingPill(label, value) {
    return `<div class="rating-pill"><div class="meta">${label}</div><strong>${escapeHtml(String(value))}</strong></div>`;
}

function statCard(label, value) {
    return `<div class="stat"><span class="meta">${label}</span><strong>${escapeHtml(String(value))}</strong></div>`;
}

function bars(map) {
    const entries = Object.entries(map || {});
    if (!entries.length) return `<p class="meta">No data yet.</p>`;
    const max = Math.max(...entries.map(([, value]) => value));
    return `<div class="bars">${entries.map(([label, value]) => `
        <div class="bar"><span>${escapeHtml(label)}</span><span class="track"><i style="width:${(value / max) * 100}%"></i></span><span>${value}</span></div>
    `).join("")}</div>`;
}

function donut(watched, unwatched) {
    const total = watched + unwatched || 1;
    const watchedPct = Math.round((watched / total) * 100);
    return `
        <div class="stat">
            <svg viewBox="0 0 36 36" width="140" height="140" aria-hidden="true">
                <circle cx="18" cy="18" r="15.9" fill="none" stroke="currentColor" opacity="0.15" stroke-width="3.8"></circle>
                <circle cx="18" cy="18" r="15.9" fill="none" stroke="var(--accent)" stroke-width="3.8"
                    stroke-dasharray="${watchedPct} ${100 - watchedPct}" stroke-dashoffset="25"></circle>
            </svg>
            <p>${watchedPct}% watched</p>
        </div>
    `;
}

function skeletons(count) {
    return Array.from({ length: count }, () => `<div class="skeleton"></div>`).join("");
}
function skeletonsGrid(count) {
    return `<div class="grid">${skeletons(count)}</div>`;
}
function emptyInline(text) {
    return `<p class="meta">${escapeHtml(text)}</p>`;
}
function emptyState(title, body, href, cta) {
    return `<div class="empty"><h2>${escapeHtml(title)}</h2><p>${escapeHtml(body)}</p>${href ? `<p><a class="btn primary" href="${href}" data-link>${escapeHtml(cta)}</a></p>` : ""}</div>`;
}
function errorState(error) {
    return `<div class="error"><h2>Something went wrong</h2><p>${escapeHtml(error.message || "Please try again.")}</p></div>`;
}

async function api(url, options = {}) {
    const response = await fetch(url, {
        method: options.method || "GET",
        headers: options.body ? { "Content-Type": "application/json" } : undefined,
        body: options.body ? JSON.stringify(options.body) : undefined,
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(data.message || `Request failed (${response.status})`);
    }
    return data;
}

function toast(message, isError = false) {
    const node = document.createElement("div");
    node.className = `toast${isError ? " error" : ""}`;
    node.textContent = message;
    toastHost.append(node);
    setTimeout(() => node.remove(), 3200);
}

function confirmAction(title, message) {
    document.getElementById("confirm-title").textContent = title;
    document.getElementById("confirm-message").textContent = message;
    confirmDialog.showModal();
    return new Promise((resolve) => {
        confirmDialog.addEventListener("close", () => resolve(confirmDialog.returnValue === "ok"), { once: true });
    });
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (ch) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
    }[ch]));
}
function escapeAttr(value) {
    return escapeHtml(value);
}
