package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaMetadata;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.LibraryScanner;
import com.personal.stream.domain.port.MediaProbe;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Directory-backed {@link LibraryScanner}. Each configured root maps to one
 * {@link MediaType} (films / series / music). A loose media file or an immediate
 * child folder becomes one {@link MediaItem}, probed for metadata via a
 * {@link MediaProbe}.
 */
@Singleton
public class DirectoryLibraryScanner implements LibraryScanner {

    private static final Logger LOG = LoggerFactory.getLogger(DirectoryLibraryScanner.class);

    private static final Set<String> VIDEO_EXTENSIONS = Set.of(
            "mp4", "mkv", "avi", "mov", "m4v", "webm", "ts", "mpg", "mpeg", "wmv", "flv", "m2ts");
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(
            "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav", "wma", "alac", "aiff");
    private static final Pattern YEAR_PATTERN = Pattern.compile(".*?((?:19|20)\\d{2}).*");

    private final Path filmsDir;
    private final Path seriesDir;
    private final Path musicDir;
    private final MediaProbe mediaProbe;

    public DirectoryLibraryScanner(@Value("${library.films-dir:}") String filmsDir,
                                   @Value("${library.series-dir:}") String seriesDir,
                                   @Value("${library.music-dir:}") String musicDir,
                                   MediaProbe mediaProbe) {
        this.filmsDir = pathOrNull(filmsDir);
        this.seriesDir = pathOrNull(seriesDir);
        this.musicDir = pathOrNull(musicDir);
        this.mediaProbe = mediaProbe;
    }

    @Override
    public List<MediaItem> scan() {
        List<MediaItem> items = new ArrayList<>();
        scanFilms(items);
        scanSeries(items);
        scanMusic(items);
        return items;
    }

    private void scanFilms(List<MediaItem> items) {
        if (filmsDir == null) {
            return;
        }
        for (Path child : listChildren(filmsDir)) {
            if (Files.isRegularFile(child) && hasExtension(child, VIDEO_EXTENSIONS)) {
                items.add(fileItem(child));
            } else if (Files.isDirectory(child)) {
                folderItem(MediaType.FILM, child, VIDEO_EXTENSIONS).ifPresent(items::add);
            }
        }
    }

    private void scanSeries(List<MediaItem> items) {
        if (seriesDir == null) {
            return;
        }
        for (Path child : listChildren(seriesDir)) {
            if (Files.isDirectory(child)) {
                folderItem(MediaType.SERIES, child, VIDEO_EXTENSIONS).ifPresent(items::add);
            }
        }
    }

    private void scanMusic(List<MediaItem> items) {
        if (musicDir == null) {
            return;
        }
        for (Path child : listChildren(musicDir)) {
            if (Files.isDirectory(child)) {
                folderItem(MediaType.MUSIC, child, AUDIO_EXTENSIONS).ifPresent(items::add);
            }
        }
    }

    private MediaItem fileItem(Path file) {
        MediaItem item = new MediaItem(MediaType.FILM, titleOf(stripExtension(file.getFileName().toString())),
                canonical(file));
        enrich(item, file);
        return item;
    }

    private Optional<MediaItem> folderItem(MediaType type, Path folder, Set<String> extensions) {
        Path file = representativeFile(folder, extensions);
        if (file == null) {
            return Optional.empty();
        }
        MediaItem item = new MediaItem(type, titleOf(folder.getFileName().toString()), canonical(folder));
        enrich(item, file);
        return Optional.of(item);
    }

    private void enrich(MediaItem item, Path file) {
        item.setYear(extractYear(item.getTitle()));
        try {
            item.setSizeBytes(Files.size(file));
            item.setMtime(Files.getLastModifiedTime(file).toInstant());
        } catch (IOException e) {
            LOG.warn("Could not read file attributes for {}", file, e);
        }
        MediaMetadata metadata = mediaProbe.probe(file).orElse(null);
        if (metadata != null) {
            item.setDurationSeconds(metadata.durationSeconds());
            item.setResolution(metadata.resolution());
            item.setCodec(metadata.codec());
        }
    }

    private Path representativeFile(Path dir, Set<String> extensions) {
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> hasExtension(p, extensions))
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            LOG.warn("Could not walk directory {}", dir, e);
            return null;
        }
    }

    private List<Path> listChildren(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> children = Files.list(dir)) {
            return children.sorted().toList();
        } catch (IOException e) {
            LOG.warn("Could not list directory {}", dir, e);
            return List.of();
        }
    }

    private boolean hasExtension(Path path, Set<String> extensions) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && extensions.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private String canonical(Path path) {
        return path.toAbsolutePath().normalize().toString();
    }

    private String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(0, dot) : name;
    }

    private String titleOf(String raw) {
        return raw.replace('_', ' ').replace('.', ' ').replaceAll("\\s+", " ").trim();
    }

    private Integer extractYear(String title) {
        Matcher matcher = YEAR_PATTERN.matcher(title);
        if (matcher.matches()) {
            try {
                return Integer.valueOf(matcher.group(1));
            } catch (NumberFormatException ignored) {
                // fall through to null
            }
        }
        return null;
    }

    private Path pathOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Path.of(value);
    }
}
