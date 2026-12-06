package com.personal.stream.application.playback;

import io.micronaut.http.MediaType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaybackPolicyTest {

    private final PlaybackPolicy policy = new PlaybackPolicy();

    @Test
    void nativeVideoContainersAreDirectPlayable() {
        assertTrue(policy.isDirectPlayable("movie.mp4"));
        assertTrue(policy.isDirectPlayable("movie.m4v"));
        assertTrue(policy.isDirectPlayable("clip.webm"));
    }

    @Test
    void nonNativeVideoRequiresHls() {
        assertFalse(policy.isDirectPlayable("movie.mkv"));
        assertFalse(policy.isDirectPlayable("movie.avi"));
        assertFalse(policy.isDirectPlayable("movie.mov"));
    }

    @Test
    void allAudioIsDirectPlayable() {
        assertTrue(policy.isDirectPlayable("song.mp3"));
        assertTrue(policy.isDirectPlayable("song.flac"));
        assertTrue(policy.isDirectPlayable("song.wma"));
    }

    @Test
    void missingExtensionIsNotDirectPlayable() {
        assertFalse(policy.isDirectPlayable("noextension"));
    }

    @Test
    void mapsKnownMediaTypes() {
        assertEquals(MediaType.of("video/mp4"), policy.mediaTypeOf("x.mp4"));
        assertEquals(MediaType.of("audio/mpeg"), policy.mediaTypeOf("x.mp3"));
        assertEquals(MediaType.of("audio/flac"), policy.mediaTypeOf("x.flac"));
        assertEquals(MediaType.of("audio/mp4"), policy.mediaTypeOf("x.m4a"));
    }
}
