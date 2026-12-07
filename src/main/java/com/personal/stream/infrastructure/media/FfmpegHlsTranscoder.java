package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.port.HlsTranscoder;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * FFmpeg-backed {@link HlsTranscoder}. Produces a VOD HLS playlist plus
 * {@code .ts} segments into {@code outputDir}. Tolerant: any failure yields
 * {@link Optional#empty()} so playback can fall back to an error response.
 */
@Singleton
public class FfmpegHlsTranscoder implements HlsTranscoder {

    private static final Logger LOG = LoggerFactory.getLogger(FfmpegHlsTranscoder.class);
    private static final String PLAYLIST = "index.m3u8";
    private static final long TIMEOUT_MINUTES = 30;

    private final String ffmpegPath;
    private final Counter transcodeSuccess;
    private final Counter transcodeFailure;
    private final Timer transcodeDuration;

    public FfmpegHlsTranscoder(@Value("${library.ffmpeg-path:ffmpeg}") String ffmpegPath,
                               MeterRegistry meterRegistry) {
        this.ffmpegPath = ffmpegPath;
        this.transcodeSuccess = Counter.builder("media_stream_hls_transcodes")
                .description("HLS transcodes completed, by outcome")
                .tag("result", "success")
                .register(meterRegistry);
        this.transcodeFailure = Counter.builder("media_stream_hls_transcodes")
                .description("HLS transcodes completed, by outcome")
                .tag("result", "failure")
                .register(meterRegistry);
        this.transcodeDuration = Timer.builder("media_stream_hls_transcode_duration")
                .description("HLS transcode wall-clock duration")
                .register(meterRegistry);
    }

    @Override
    public Optional<Path> transcode(Path file, Path outputDir) {
        long start = System.nanoTime();
        boolean success = false;
        try {
            Path playlist = outputDir.resolve(PLAYLIST);
            Process process = new ProcessBuilder(
                    ffmpegPath, "-y", "-i", file.toString(),
                    "-loglevel", "error", "-nostats",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
                    "-c:a", "aac", "-b:a", "128k",
                    "-f", "hls",
                    "-hls_time", "4",
                    "-hls_list_size", "0",
                    "-hls_playlist_type", "vod",
                    "-hls_segment_filename", outputDir.resolve("seg%05d.ts").toString(),
                    playlist.toString())
                    .redirectErrorStream(true)
                    .start();

            String log = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                LOG.warn("HLS transcode timed out for {}", file);
                return Optional.empty();
            }
            if (process.exitValue() != 0) {
                LOG.debug("FFmpeg HLS transcode failed for {}: {}", file, log.trim());
                return Optional.empty();
            }
            success = true;
            return Optional.of(playlist);
        } catch (Exception e) {
            LOG.warn("HLS transcode unavailable for {}: {}", file, e.getMessage());
            return Optional.empty();
        } finally {
            transcodeDuration.record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
            (success ? transcodeSuccess : transcodeFailure).increment();
        }
    }
}
