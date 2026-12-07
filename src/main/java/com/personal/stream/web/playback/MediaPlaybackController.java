package com.personal.stream.web.playback;

import com.personal.stream.application.playback.ListMediaFiles;
import com.personal.stream.application.playback.PlayableFile;
import com.personal.stream.application.playback.PlaybackPolicy;
import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.Poster;
import com.personal.stream.domain.port.HlsTranscoder;
import com.personal.stream.domain.port.MediaFileResolver;
import com.personal.stream.domain.port.MediaPosterResolver;
import com.personal.stream.domain.port.MediaRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.server.types.files.SystemFile;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Playback endpoints: lists the playable files of an item and streams them
 * directly (HTTP Range) or as on-the-fly HLS. All routes require a session.
 */
@Controller("/api")
@Secured(SecurityRule.IS_AUTHENTICATED)
@Tag(name = "playback")
public class MediaPlaybackController {

    private static final Logger LOG = LoggerFactory.getLogger(MediaPlaybackController.class);
    private static final MediaType HLS_PLAYLIST = MediaType.of("application/vnd.apple.mpegurl");
    private static final MediaType MPEG_TS = MediaType.of("video/mp2t");

    private final MediaRepository mediaRepository;
    private final MediaFileResolver mediaFileResolver;
    private final MediaPosterResolver mediaPosterResolver;
    private final HlsTranscoder hlsTranscoder;
    private final ListMediaFiles listMediaFiles;
    private final PlaybackPolicy playbackPolicy;
    private final Counter playRequests;

    private final Map<String, Path> hlsCache = new ConcurrentHashMap<>();

    public MediaPlaybackController(MediaRepository mediaRepository,
                                   MediaFileResolver mediaFileResolver,
                                   MediaPosterResolver mediaPosterResolver,
                                   HlsTranscoder hlsTranscoder,
                                   ListMediaFiles listMediaFiles,
                                   PlaybackPolicy playbackPolicy,
                                   MeterRegistry meterRegistry) {
        this.mediaRepository = mediaRepository;
        this.mediaFileResolver = mediaFileResolver;
        this.mediaPosterResolver = mediaPosterResolver;
        this.hlsTranscoder = hlsTranscoder;
        this.listMediaFiles = listMediaFiles;
        this.playbackPolicy = playbackPolicy;
        this.playRequests = Counter.builder("media_stream_play_requests")
                .description("Direct play requests served")
                .register(meterRegistry);
    }

    @Get("/media/{id}/files")
    public HttpResponse<?> files(@PathVariable long id) {
        Optional<MediaItem> item = mediaRepository.findById(id);
        if (item.isEmpty()) {
            return notFound("Media item " + id + " not found");
        }
        List<PlayableFile> files = listMediaFiles.list(item.get());
        return HttpResponse.ok(files);
    }

    @Get("/media/{id}/poster")
    public HttpResponse<?> poster(@PathVariable long id) {
        Optional<MediaItem> item = mediaRepository.findById(id);
        if (item.isEmpty()) {
            return notFound("Media item " + id + " not found");
        }
        Optional<Poster> poster = mediaPosterResolver.findPoster(item.get());
        if (poster.isEmpty()) {
            return notFound("No poster for media item " + id);
        }
        return HttpResponse.ok(new SystemFile(
                new File(poster.get().path()), MediaType.of(poster.get().contentType())));
    }

    @Get("/play/{id}/{fileName}")
    public HttpResponse<?> play(@PathVariable long id, @PathVariable String fileName) {
        Optional<MediaItem> item = mediaRepository.findById(id);
        if (item.isEmpty()) {
            return notFound("Media item " + id + " not found");
        }
        Optional<MediaFile> file = mediaFileResolver.find(item.get(), fileName);
        if (file.isEmpty()) {
            return notFound("File " + fileName + " not found");
        }
        if (!playbackPolicy.isDirectPlayable(file.get().name())) {
            return HttpResponse.badRequest(Map.of("message", "File requires HLS streaming"));
        }
        playRequests.increment();
        return HttpResponse.ok(new SystemFile(
                new File(file.get().path()), playbackPolicy.mediaTypeOf(file.get().name())));
    }

    @Get("/hls/{id}/{fileName}/index.m3u8")
    public HttpResponse<?> hlsPlaylist(@PathVariable long id, @PathVariable String fileName) {
        Optional<MediaItem> item = mediaRepository.findById(id);
        if (item.isEmpty()) {
            return notFound("Media item " + id + " not found");
        }
        Optional<MediaFile> file = mediaFileResolver.find(item.get(), fileName);
        if (file.isEmpty()) {
            return notFound("File " + fileName + " not found");
        }
        Optional<Path> playlist = hlsPlaylist(item.get(), file.get());
        if (playlist.isEmpty()) {
            return HttpResponse.serverError(Map.of("message", "HLS transcode failed"));
        }
        return HttpResponse.ok(new SystemFile(playlist.get().toFile(), HLS_PLAYLIST));
    }

    @Get("/hls/{id}/{fileName}/{segment}")
    public HttpResponse<?> hlsSegment(@PathVariable long id, @PathVariable String fileName,
                                      @PathVariable String segment) {
        String key = key(id, fileName);
        Path playlist = hlsCache.get(key);
        if (playlist == null) {
            Optional<MediaItem> item = mediaRepository.findById(id);
            if (item.isEmpty()) {
                return notFound("Media item " + id + " not found");
            }
            Optional<MediaFile> file = mediaFileResolver.find(item.get(), fileName);
            if (file.isEmpty()) {
                return notFound("File " + fileName + " not found");
            }
            Optional<Path> transcode = hlsPlaylist(item.get(), file.get());
            if (transcode.isEmpty()) {
                return HttpResponse.serverError(Map.of("message", "HLS transcode failed"));
            }
            playlist = transcode.get();
        }
        Path dir = playlist.getParent();
        Path segmentFile = dir.resolve(segment).normalize();
        if (!segmentFile.startsWith(dir) || !Files.isRegularFile(segmentFile)) {
            return notFound("Segment " + segment + " not found");
        }
        return HttpResponse.ok(new SystemFile(segmentFile.toFile(), MPEG_TS));
    }

    private Optional<Path> hlsPlaylist(MediaItem item, MediaFile file) {
        String key = key(item.getId(), file.name());
        Path cached = hlsCache.get(key);
        if (cached != null) {
            return Optional.of(cached);
        }
        Path dir;
        try {
            dir = Files.createTempDirectory("hls-" + item.getId() + "-");
        } catch (IOException e) {
            LOG.error("Cannot create HLS working directory", e);
            return Optional.empty();
        }
        Optional<Path> playlist = hlsTranscoder.transcode(Path.of(file.path()), dir);
        playlist.ifPresent(path -> hlsCache.put(key, path));
        return playlist;
    }

    private String key(Long id, String fileName) {
        return id + "/" + fileName;
    }

    private HttpResponse<?> notFound(String message) {
        return HttpResponse.notFound(Map.of("message", message));
    }
}
