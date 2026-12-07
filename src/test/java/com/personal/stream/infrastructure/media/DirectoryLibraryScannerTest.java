package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaMetadata;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.MediaProbe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectoryLibraryScannerTest {

    private static final MediaProbe FAKE_PROBE = file ->
            Optional.of(new MediaMetadata(120, "1920x1080", "h264"));

    @TempDir
    Path temp;

    @Test
    void scansFilmFolderWithProbedMetadata() throws IOException {
        Path films = temp.resolve("films");
        Files.createDirectories(films.resolve("The Matrix (1999)"));
        Files.writeString(films.resolve("The Matrix (1999)/movie.mkv"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(films.toString(), null, null, FAKE_PROBE);

        List<MediaItem> items = scanner.scan();

        assertEquals(1, items.size());
        MediaItem item = items.get(0);
        assertEquals(MediaType.FILM, item.getType());
        assertEquals("The Matrix (1999)", item.getTitle());
        assertEquals(Integer.valueOf(1999), item.getYear());
        assertEquals(Integer.valueOf(120), item.getDurationSeconds());
        assertEquals("1920x1080", item.getResolution());
        assertEquals("h264", item.getCodec());
    }

    @Test
    void scansLooseFilmFile() throws IOException {
        Path films = temp.resolve("films");
        Files.createDirectories(films);
        Files.writeString(films.resolve("Inception.2010.mkv"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(films.toString(), null, null, FAKE_PROBE);

        List<MediaItem> items = scanner.scan();
        assertEquals(1, items.size());
        assertEquals(MediaType.FILM, items.get(0).getType());
        assertEquals("Inception 2010", items.get(0).getTitle());
    }

    @Test
    void scansLooseMusicFile() throws IOException {
        Path music = temp.resolve("music");
        Files.createDirectories(music);
        Files.writeString(music.resolve("Lonely Track.mp3"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(null, null, music.toString(), FAKE_PROBE);

        List<MediaItem> items = scanner.scan();
        assertEquals(1, items.size());
        assertEquals(MediaType.MUSIC, items.get(0).getType());
        assertEquals("Lonely Track", items.get(0).getTitle());
    }

    @Test
    void scansSeriesAndMusicFolders() throws IOException {
        Path series = temp.resolve("series");
        Files.createDirectories(series.resolve("Breaking Bad"));
        Files.writeString(series.resolve("Breaking Bad/S01E01.mkv"), "x");

        Path music = temp.resolve("music");
        Files.createDirectories(music.resolve("Dark Side of the Moon"));
        Files.writeString(music.resolve("Dark Side of the Moon/01 - Speak to Me.flac"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(null, series.toString(), music.toString(), FAKE_PROBE);

        List<MediaItem> items = scanner.scan();

        assertEquals(2, items.size());
        assertTrue(items.stream().anyMatch(i -> i.getType() == MediaType.SERIES && i.getTitle().equals("Breaking Bad")));
        assertTrue(items.stream().anyMatch(i -> i.getType() == MediaType.MUSIC && i.getTitle().equals("Dark Side of the Moon")));
    }

    @Test
    void ignoresNonMediaDirectories() throws IOException {
        Path films = temp.resolve("films");
        Files.createDirectories(films.resolve("Docs"));
        Files.writeString(films.resolve("Docs/readme.txt"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(films.toString(), null, null, FAKE_PROBE);

        assertTrue(scanner.scan().isEmpty());
    }

    @Test
    void disabledRootsYieldNothing() {
        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(null, null, null, FAKE_PROBE);
        assertTrue(scanner.scan().isEmpty());
    }

    @Test
    void toleratesProbeFailure() throws IOException {
        Path films = temp.resolve("films");
        Files.createDirectories(films.resolve("Some Film"));
        Files.writeString(films.resolve("Some Film/movie.mkv"), "x");

        DirectoryLibraryScanner scanner = new DirectoryLibraryScanner(films.toString(), null, null, file -> Optional.empty());

        List<MediaItem> items = scanner.scan();
        assertEquals(1, items.size());
        assertNull(items.get(0).getDurationSeconds());
    }
}
