package com.personal.stream.infrastructure.media;

import com.personal.stream.domain.model.MediaMetadata;
import com.personal.stream.domain.port.MediaProbe;
import io.micronaut.context.annotation.Value;
import io.micronaut.core.type.Argument;
import io.micronaut.json.JsonMapper;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * {@link MediaProbe} backed by the {@code ffprobe} command line. Failures (tool
 * missing, unreadable file, timeout) are non-fatal and yield an empty result.
 */
@Singleton
public class FfmpegMediaProbe implements MediaProbe {

    private static final Logger LOG = LoggerFactory.getLogger(FfmpegMediaProbe.class);
    private static final long TIMEOUT_SECONDS = 30;

    private final String ffprobePath;
    private final JsonMapper jsonMapper;

    public FfmpegMediaProbe(@Value("${library.ffprobe-path:ffprobe}") String ffprobePath,
                            JsonMapper jsonMapper) {
        this.ffprobePath = ffprobePath;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Optional<MediaMetadata> probe(Path file) {
        Process process = null;
        try {
            process = new ProcessBuilder(ffprobePath,
                    "-v", "error",
                    "-show_entries", "format=duration:stream=codec_type,codec_name,width,height",
                    "-of", "json",
                    file.toString())
                    .redirectErrorStream(true)
                    .start();

            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                LOG.warn("ffprobe timed out for {}", file);
                return Optional.empty();
            }

            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                LOG.debug("ffprobe failed for {}: {}", file, output.trim());
                return Optional.empty();
            }
            return parse(output);
        } catch (IOException e) {
            LOG.debug("ffprobe unavailable for {}: {}", file, e.getMessage());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            return Optional.empty();
        }
    }

    private Optional<MediaMetadata> parse(String json) {
        try {
            Map<String, Object> root = jsonMapper.readValue(json, Argument.mapOf(String.class, Object.class));
            Integer duration = durationSeconds(root);
            String resolution = null;
            String codec = null;

            if (root.get("streams") instanceof List<?> streams) {
                for (Object stream : streams) {
                    if (stream instanceof Map<?, ?> map && "video".equals(map.get("codec_type"))) {
                        codec = asString(map.get("codec_name"));
                        if (map.get("width") instanceof Number width && map.get("height") instanceof Number height) {
                            resolution = width.intValue() + "x" + height.intValue();
                        }
                        break;
                    }
                }
            }
            return Optional.of(new MediaMetadata(duration, resolution, codec));
        } catch (Exception e) {
            LOG.debug("Could not parse ffprobe output: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Integer durationSeconds(Map<String, Object> root) {
        if (root.get("format") instanceof Map<?, ?> format && format.get("duration") instanceof Number number) {
            return (int) Math.round(number.doubleValue());
        }
        if (root.get("format") instanceof Map<?, ?> format && format.get("duration") instanceof String text) {
            try {
                return (int) Math.round(Double.parseDouble(text));
            } catch (NumberFormatException ignored) {
                // fall through to null
            }
        }
        return null;
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }
}
