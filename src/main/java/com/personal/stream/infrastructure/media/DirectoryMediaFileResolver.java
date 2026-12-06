package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaExtensions;
import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.port.MediaFileResolver;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Directory-backed {@link MediaFileResolver}. A loose file maps to itself; a
 * folder item is walked for every media file of its type (episodes / tracks).
 */
@Singleton
public class DirectoryMediaFileResolver implements MediaFileResolver {

    private static final Logger LOG = LoggerFactory.getLogger(DirectoryMediaFileResolver.class);

    @Override
    public List<MediaFile> listFiles(MediaItem item) {
        Path root = Path.of(item.getPath());
        if (Files.isRegularFile(root)) {
            return List.of(toFile(root));
        }
        var extensions = MediaExtensions.forType(item.getType());
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> MediaExtensions.hasExtension(p, extensions))
                    .sorted()
                    .map(this::toFile)
                    .toList();
        } catch (IOException e) {
            LOG.warn("Could not list media files under {}", root, e);
            return List.of();
        }
    }

    @Override
    public Optional<MediaFile> find(MediaItem item, String fileName) {
        return listFiles(item).stream()
                .filter(file -> file.name().equals(fileName))
                .findFirst();
    }

    private MediaFile toFile(Path path) {
        long size = 0;
        try {
            size = Files.size(path);
        } catch (IOException e) {
            LOG.warn("Could not read size of {}", path, e);
        }
        return new MediaFile(path.getFileName().toString(), path.toAbsolutePath().normalize().toString(), size);
    }
}
