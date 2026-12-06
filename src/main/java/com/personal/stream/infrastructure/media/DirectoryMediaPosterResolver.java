package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaExtensions;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.Poster;
import com.personal.stream.domain.port.MediaPosterResolver;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Directory-backed {@link MediaPosterResolver}. A poster is a {@code poster.*} or
 * {@code cover.*} image sitting directly inside the item's folder (or, for a
 * loose file, beside it). {@code poster} wins over {@code cover}; files are
 * otherwise sorted by name for determinism.
 */
@Singleton
public class DirectoryMediaPosterResolver implements MediaPosterResolver {

    private static final Logger LOG = LoggerFactory.getLogger(DirectoryMediaPosterResolver.class);
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    @Override
    public Optional<Poster> findPoster(MediaItem item) {
        Path root = Path.of(item.getPath());
        Path dir = Files.isDirectory(root) ? root : root.getParent();
        if (dir == null || !Files.isDirectory(dir)) {
            return Optional.empty();
        }
        try (Stream<Path> entries = Files.list(dir)) {
            return entries
                    .filter(Files::isRegularFile)
                    .filter(this::isPoster)
                    .sorted(Comparator.comparingInt(this::basePriority).thenComparing(Path::toString))
                    .findFirst()
                    .map(this::toPoster);
        } catch (IOException e) {
            LOG.warn("Could not look for a poster under {}", dir, e);
            return Optional.empty();
        }
    }

    private boolean isPoster(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        String base = name.substring(0, dot);
        String extension = name.substring(dot + 1);
        return IMAGE_EXTENSIONS.contains(extension)
                && ("poster".equals(base) || "cover".equals(base));
    }

    private int basePriority(Path path) {
        return "poster".equals(baseName(path)) ? 0 : 1;
    }

    private String baseName(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private Poster toPoster(Path path) {
        String contentType = switch (MediaExtensions.extensionOf(path.getFileName().toString())) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
        return new Poster(path.toAbsolutePath().normalize().toString(), contentType);
    }
}
