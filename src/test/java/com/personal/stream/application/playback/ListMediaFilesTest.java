package com.personal.stream.application.playback;

import com.personal.stream.domain.model.MediaFile;
import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.MediaFileResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListMediaFilesTest {

    private MediaFileResolver resolver;
    private ListMediaFiles listMediaFiles;

    @BeforeEach
    void setUp() {
        resolver = mock(MediaFileResolver.class);
        listMediaFiles = new ListMediaFiles(resolver, new PlaybackPolicy());
    }

    @Test
    void directFileGetsPlayUrl() {
        MediaItem item = itemWithId(7L);
        when(resolver.listFiles(item)).thenReturn(List.of(new MediaFile("movie.mp4", "/x/movie.mp4", 100)));

        List<PlayableFile> files = listMediaFiles.list(item);

        assertEquals(1, files.size());
        PlayableFile file = files.get(0);
        assertTrue(file.directPlayable());
        assertEquals("video", file.kind());
        assertEquals("/api/play/7/movie.mp4", file.playUrl());
    }

    @Test
    void hlsFileGetsHlsPlaylistUrl() {
        MediaItem item = itemWithId(7L);
        when(resolver.listFiles(item)).thenReturn(List.of(new MediaFile("movie.mkv", "/x/movie.mkv", 100)));

        PlayableFile file = listMediaFiles.list(item).get(0);

        assertFalse(file.directPlayable());
        assertEquals("video", file.kind());
        assertEquals("/api/hls/7/movie.mkv/index.m3u8", file.playUrl());
    }

    @Test
    void audioFileIsDirectWithAudioKind() {
        MediaItem item = itemWithId(7L);
        when(resolver.listFiles(item)).thenReturn(List.of(new MediaFile("song.flac", "/x/song.flac", 100)));

        PlayableFile file = listMediaFiles.list(item).get(0);

        assertTrue(file.directPlayable());
        assertEquals("audio", file.kind());
        assertEquals("/api/play/7/song.flac", file.playUrl());
    }

    @Test
    void encodesSpecialCharactersInUrl() {
        MediaItem item = itemWithId(7L);
        when(resolver.listFiles(item)).thenReturn(List.of(new MediaFile("my movie.mp4", "/x/my movie.mp4", 100)));

        PlayableFile file = listMediaFiles.list(item).get(0);

        assertTrue(file.directPlayable());
        assertEquals("video", file.kind());
        assertEquals("/api/play/7/my%20movie.mp4", file.playUrl());
    }

    private MediaItem itemWithId(long id) {
        MediaItem item = new MediaItem(MediaType.FILM, "Film", "/x");
        item.setId(id);
        return item;
    }
}
