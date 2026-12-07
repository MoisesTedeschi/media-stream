package com.personal.stream.infrastructure.media;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FfmpegHlsTranscoderTest {

    @TempDir
    Path temp;

    @Test
    void recordsFailureCounterAndDurationWhenFfmpegUnavailable() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        FfmpegHlsTranscoder transcoder = new FfmpegHlsTranscoder("/nonexistent/ffmpeg", registry);

        Optional<Path> result = transcoder.transcode(Path.of("/nonexistent/movie.mkv"), temp);

        assertTrue(result.isEmpty());
        assertEquals(0.0,
                registry.get("media_stream_hls_transcodes").tag("result", "success").counter().count());
        assertEquals(1.0,
                registry.get("media_stream_hls_transcodes").tag("result", "failure").counter().count());
        assertEquals(1L, registry.get("media_stream_hls_transcode_duration").timer().count());
    }
}
