package com.personal.stream.application.playback;

import com.personal.stream.domain.model.MediaExtensions;
import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.port.MediaFileResolver;
import jakarta.inject.Singleton;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Resolves the playable files of a media item into a list of
 * {@link PlayableFile} entries with their playback URLs.
 */
@Singleton
public class ListMediaFiles {

    private final MediaFileResolver mediaFileResolver;
    private final PlaybackPolicy playbackPolicy;

    public ListMediaFiles(MediaFileResolver mediaFileResolver, PlaybackPolicy playbackPolicy) {
        this.mediaFileResolver = mediaFileResolver;
        this.playbackPolicy = playbackPolicy;
    }

    public List<PlayableFile> list(MediaItem item) {
        return mediaFileResolver.listFiles(item).stream()
                .map(file -> toPlayable(item.getId(), file))
                .toList();
    }

    private PlayableFile toPlayable(Long itemId, MediaFile file) {
        boolean direct = playbackPolicy.isDirectPlayable(file.name());
        String kind = MediaExtensions.isAudio(file.name()) ? "audio" : "video";
        String encoded = encodePathSegment(file.name());
        String url = direct
                ? "/api/play/" + itemId + "/" + encoded
                : "/api/hls/" + itemId + "/" + encoded + "/index.m3u8";
        return new PlayableFile(file.name(), file.sizeBytes(), direct, url, kind);
    }

    private String encodePathSegment(String name) {
        return URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
