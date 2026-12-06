package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectoryMediaFileResolverTest {

    @TempDir
    Path temp;

    private final DirectoryMediaFileResolver resolver = new DirectoryMediaFileResolver();

    @Test
    void looseFileResolvesToItself() throws IOException {
        Path file = temp.resolve("movie.mp4");
        Files.writeString(file, "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", file.toString());

        List<MediaFile> files = resolver.listFiles(item);

        assertEquals(1, files.size());
        assertEquals("movie.mp4", files.get(0).name());
    }

    @Test
    void seriesFolderListsEpisodesSortedIgnoringOtherFiles() throws IOException {
        Path series = temp.resolve("show");
        Files.createDirectories(series);
        Files.writeString(series.resolve("S01E02.mkv"), "x");
        Files.writeString(series.resolve("S01E01.mkv"), "x");
        Files.writeString(series.resolve("poster.jpg"), "x");
        MediaItem item = new MediaItem(MediaType.SERIES, "Show", series.toString());

        List<MediaFile> files = resolver.listFiles(item);

        assertEquals(2, files.size());
        assertEquals("S01E01.mkv", files.get(0).name());
        assertEquals("S01E02.mkv", files.get(1).name());
    }

    @Test
    void musicFolderListsOnlyAudioFiles() throws IOException {
        Path album = temp.resolve("album");
        Files.createDirectories(album);
        Files.writeString(album.resolve("01.flac"), "x");
        Files.writeString(album.resolve("cover.mp4"), "x");
        MediaItem item = new MediaItem(MediaType.MUSIC, "Album", album.toString());

        List<MediaFile> files = resolver.listFiles(item);

        assertEquals(1, files.size());
        assertEquals("01.flac", files.get(0).name());
    }

    @Test
    void findReturnsMatchingFile() throws IOException {
        Path series = temp.resolve("show");
        Files.createDirectories(series);
        Files.writeString(series.resolve("S01E01.mkv"), "x");
        MediaItem item = new MediaItem(MediaType.SERIES, "Show", series.toString());

        Optional<MediaFile> found = resolver.find(item, "S01E01.mkv");

        assertTrue(found.isPresent());
        assertEquals("S01E01.mkv", found.get().name());
    }

    @Test
    void findUnknownNameReturnsEmpty() throws IOException {
        Path series = temp.resolve("show");
        Files.createDirectories(series);
        Files.writeString(series.resolve("S01E01.mkv"), "x");
        MediaItem item = new MediaItem(MediaType.SERIES, "Show", series.toString());

        assertTrue(resolver.find(item, "nope.mkv").isEmpty());
    }
}
