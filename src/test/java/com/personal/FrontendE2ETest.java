package com.personal;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.model.WatchProgress;
import com.personal.stream.domain.port.FavoriteRepository;
import com.personal.stream.domain.port.MediaRepository;
import com.personal.stream.domain.port.UserRepository;
import com.personal.stream.domain.port.WatchProgressRepository;
import io.micronaut.context.annotation.Property;
import io.micronaut.runtime.server.EmbeddedServer;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives the real single-page frontend with a headless Chromium via Playwright
 * against an in-process Micronaut server and a Testcontainers PostgreSQL.
 * Covers the login → library → player flow and its edge cases.
 *
 * Requires a running Docker daemon and the Playwright Chromium browser
 * ({@code ./gradlew installPlaywright}).
 */
@MicronautTest(transactional = false)
@Tag("e2e")
@Property(name = "admin.password", value = "admin-pass-123")
@Property(name = "micronaut.server.port", value = "-1")
class FrontendE2ETest {

    private static final byte[] CONTENT = "0123456789".repeat(200).getBytes(StandardCharsets.UTF_8);
    private static final byte[] PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00,
            0x1F, 0x15, (byte) 0xC4, (byte) 0x89,
            0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54,
            0x78, (byte) 0x9C, 0x63, 0x00, 0x01, 0x00, 0x00, 0x05, 0x00, 0x01,
            0x0D, 0x0A, 0x2D, (byte) 0xB4,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
            (byte) 0xAE, 0x42, 0x60, (byte) 0x82
    };
    private static final String PASSWORD = "admin-pass-123";

    @Inject
    EmbeddedServer server;

    @Inject
    MediaRepository mediaRepository;

    @Inject
    WatchProgressRepository watchProgressRepository;

    @Inject
    FavoriteRepository favoriteRepository;

    @Inject
    UserRepository userRepository;

    @TempDir
    Path temp;

    static Playwright playwright;
    static Browser browser;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    static void closeBrowser() {
        browser.close();
        playwright.close();
    }

    @BeforeEach
    void cleanLibrary() {
        favoriteRepository.deleteAll();
        watchProgressRepository.deleteAll();
        mediaRepository.deleteAll();
    }

    @Test
    void unauthenticatedUserSeesLoginForm() {
        Page page = browser.newPage();
        page.navigate(url("/"));
        page.waitForSelector("#login-view", visible());
        assertTrue(page.isVisible("#login-view"));
        assertFalse(page.isVisible("#library-view"));
        page.close();
    }

    @Test
    void loginWithValidCredentialsShowsLibrary() {
        Page page = browser.newPage();
        login(page);
        assertTrue(page.isVisible("#library-view"));
        assertTrue(page.isVisible("#user-name"));
        assertEquals("admin", page.textContent("#user-name").trim());
        page.close();
    }

    @Test
    void loginWithInvalidCredentialsShowsError() {
        Page page = browser.newPage();
        page.navigate(url("/"));
        page.waitForSelector("#login-view", visible());
        page.fill("#username", "admin");
        page.fill("#password", "wrong-password");
        page.click("#login-form button[type=submit]");
        page.waitForSelector("#login-error", visible());
        assertEquals("Invalid username or password.", page.textContent("#login-error").trim());
        assertFalse(page.isVisible("#library-view"));
        page.close();
    }

    @Test
    void emptyLibraryShowsEmptyMessage() {
        Page page = browser.newPage();
        login(page);
        page.waitForSelector("#library-empty", visible());
        assertTrue(page.isVisible("#library-empty"));
        page.close();
    }

    @Test
    void libraryListsSeededFilm() throws IOException {
        seedItem(MediaType.FILM, "My Test Film", "movie.mp4");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());
        assertTrue(page.textContent("#library-grid").contains("My Test Film"));
        page.close();
    }

    @Test
    void posterLoadsForFolderItem() throws IOException {
        seedFolderItemWithPoster("Poster Film", "poster-film");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());
        page.waitForFunction(
                "() => { const i = document.querySelector('.item-poster img'); return i && i.naturalWidth > 0; }");
        page.close();
    }

    @Test
    void missingPosterFallsBackToInitial() throws IOException {
        seedItem(MediaType.FILM, "No Poster Film", "movie.mp4");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item-poster.no-poster", visible());
        assertEquals("N", page.textContent(".item-poster").trim());
        page.close();
    }

    @Test
    void continueWatchingShowsSavedProgress() throws IOException {
        MediaItem item = seedItem(MediaType.FILM, "Resume Film", "movie.mp4");
        long adminId = userRepository.findByUsername("admin").orElseThrow().getId();
        watchProgressRepository.save(new WatchProgress(adminId, item.getId(), "movie.mp4", 120, 600, Instant.now()));

        Page page = browser.newPage();
        login(page);
        page.waitForSelector("#continue-watching", visible());
        assertTrue(page.textContent("#continue-watching-list").contains("Resume Film"));
        page.close();
    }

    @Test
    void favoriteToggleFiltersLibrary() throws IOException {
        seedItem(MediaType.FILM, "Star Film", "star.mp4");
        seedItem(MediaType.FILM, "Plain Film", "plain.mp4");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());

        // Favorite the "Star Film" card via its toggle button.
        page.locator(".card:has-text('Star Film')").locator(".favorite-toggle").click();
        page.waitForSelector(".card:has-text('Star Film') .favorite-toggle.favorited", visible());

        // The Favorites filter narrows the grid to just the favorited item.
        page.click("#favorites-filter");
        page.waitForFunction(
                "() => document.querySelectorAll('.item').length === 1"
                        + " && document.querySelector('#library-grid').textContent.includes('Star Film')");

        assertEquals(1, page.locator(".item").count());
        assertTrue(page.textContent("#library-grid").contains("Star Film"));
        assertFalse(page.textContent("#library-grid").contains("Plain Film"));
        page.close();
    }

    @Test
    void searchFiltersLibraryByTitle() throws IOException {
        seedItem(MediaType.FILM, "Search Target", "target.mp4");
        seedItem(MediaType.FILM, "Other Film", "other.mp4");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());
        page.fill("#search-input", "target");

        // The input is debounced (~250ms), then the grid narrows to the match.
        page.waitForFunction(
                "() => document.querySelectorAll('.item').length === 1"
                        + " && document.querySelector('#library-grid').textContent.includes('Search Target')");

        assertEquals(1, page.locator(".item").count());
        assertTrue(page.textContent("#library-grid").contains("Search Target"));
        assertFalse(page.textContent("#library-grid").contains("Other Film"));
        page.close();
    }

    @Test
    void openingFilmShowsDirectPlayableVideo() throws IOException {
        seedItem(MediaType.FILM, "Direct Film", "movie.mp4");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());
        page.click(".item");
        page.waitForSelector("figure.media video[src]", visible());

        String src = page.getAttribute("figure.media video", "src");
        assertNotNull(src);
        assertTrue(src.contains("/api/play/"), "unexpected src: " + src);
        assertTrue(src.endsWith("/movie.mp4"), "unexpected src: " + src);
        page.close();
    }

    @Test
    void openingNonDirectFileUsesHlsFallback() throws IOException {
        seedItem(MediaType.SERIES, "HLS Series", "episode.mkv");
        Page page = browser.newPage();
        login(page);
        page.waitForSelector(".item", visible());
        page.click(".item");
        page.waitForSelector("figure.media video", visible());

        assertEquals(1, page.locator("figure.media video").count());
        String src = page.getAttribute("figure.media video", "src");
        // A non-direct file is driven by hls.js (a MediaSource blob URL), never
        // by a direct /api/play URL.
        assertTrue(src == null || !src.contains("/api/play/"),
                "a non-direct file must not use a direct play URL, got: " + src);
        page.close();
    }

    @Test
    void logoutReturnsToLogin() {
        Page page = browser.newPage();
        login(page);
        page.click("#logout-button");
        page.waitForSelector("#login-view", visible());
        assertTrue(page.isVisible("#login-view"));
        assertFalse(page.isVisible("#library-view"));
        page.close();
    }

    @Test
    void sessionPersistsAcrossReload() {
        Page page = browser.newPage();
        login(page);
        page.reload();
        page.waitForSelector("#library-view", visible());
        assertTrue(page.isVisible("#library-view"));
        page.close();
    }

    private MediaItem seedItem(MediaType type, String title, String fileName) throws IOException {
        Path file = temp.resolve(fileName);
        Files.write(file, CONTENT);
        return mediaRepository.save(new MediaItem(type, title, file.toString()));
    }

    private void seedFolderItemWithPoster(String title, String folderName) throws IOException {
        Path folder = temp.resolve(folderName);
        Files.createDirectories(folder);
        Files.write(folder.resolve("movie.mp4"), CONTENT);
        Files.write(folder.resolve("poster.png"), PNG);
        mediaRepository.save(new MediaItem(MediaType.FILM, title, folder.toString()));
    }

    private void login(Page page) {
        page.navigate(url("/"));
        page.waitForSelector("#login-view", visible());
        page.fill("#username", "admin");
        page.fill("#password", PASSWORD);
        page.click("#login-form button[type=submit]");
        page.waitForSelector("#library-view", visible());
    }

    private String url(String path) {
        return server.getURL().toString().replaceAll("/+$", "") + path;
    }

    private static Page.WaitForSelectorOptions visible() {
        return new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE);
    }
}
