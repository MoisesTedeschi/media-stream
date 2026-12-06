package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.model.Poster;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectoryMediaPosterResolverTest {

    @TempDir
    Path temp;

    private final DirectoryMediaPosterResolver resolver = new DirectoryMediaPosterResolver();

    @Test
    void posterInFolderIsResolved() throws IOException {
        Path folder = temp.resolve("movie");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("movie.mkv"), "x");
        Files.writeString(folder.resolve("poster.jpg"), "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", folder.toString());

        Optional<Poster> poster = resolver.findPoster(item);

        assertTrue(poster.isPresent());
        assertTrue(poster.get().path().endsWith("poster.jpg"), poster.get().path());
        assertEquals("image/jpeg", poster.get().contentType());
    }

    @Test
    void coverIsUsedWhenNoPoster() throws IOException {
        Path folder = temp.resolve("album");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("01.flac"), "x");
        Files.writeString(folder.resolve("cover.png"), "x");
        MediaItem item = new MediaItem(MediaType.MUSIC, "Album", folder.toString());

        Optional<Poster> poster = resolver.findPoster(item);

        assertTrue(poster.isPresent());
        assertTrue(poster.get().path().endsWith("cover.png"), poster.get().path());
        assertEquals("image/png", poster.get().contentType());
    }

    @Test
    void posterWinsOverCover() throws IOException {
        Path folder = temp.resolve("movie");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("cover.webp"), "x");
        Files.writeString(folder.resolve("poster.jpg"), "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", folder.toString());

        Optional<Poster> poster = resolver.findPoster(item);

        assertTrue(poster.isPresent());
        assertTrue(poster.get().path().endsWith("poster.jpg"), poster.get().path());
    }

    @Test
    void looseFileLooksInParentFolder() throws IOException {
        Path dir = temp.resolve("films");
        Files.createDirectories(dir);
        Path file = dir.resolve("movie.mp4");
        Files.writeString(file, "x");
        Files.writeString(dir.resolve("poster.webp"), "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", file.toString());

        Optional<Poster> poster = resolver.findPoster(item);

        assertTrue(poster.isPresent());
        assertTrue(poster.get().path().endsWith("poster.webp"), poster.get().path());
        assertEquals("image/webp", poster.get().contentType());
    }

    @Test
    void missingPosterReturnsEmpty() throws IOException {
        Path folder = temp.resolve("movie");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("movie.mkv"), "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", folder.toString());

        assertTrue(resolver.findPoster(item).isEmpty());
    }

    @Test
    void nonImagePosterIsIgnored() throws IOException {
        Path folder = temp.resolve("movie");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("poster.txt"), "x");
        MediaItem item = new MediaItem(MediaType.FILM, "Movie", folder.toString());

        assertTrue(resolver.findPoster(item).isEmpty());
    }
}
