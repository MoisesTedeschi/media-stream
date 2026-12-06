package com.personal.stream.web.progress;

import com.personal.stream.application.progress.ContinueWatchingItem;
import com.personal.stream.application.progress.GetProgress;
import com.personal.stream.application.progress.ListContinueWatching;
import com.personal.stream.application.progress.ProgressPosition;
import com.personal.stream.application.progress.SaveProgress;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Put;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Optional;

/**
 * Playback progress endpoints. Positions are stored per user, media item and
 * file, so each account keeps its own "continue watching" shelf.
 */
@Controller("/api/progress")
@Secured(SecurityRule.IS_AUTHENTICATED)
@Tag(name = "progress")
public class ProgressController {

    private final SaveProgress saveProgress;
    private final ListContinueWatching listContinueWatching;
    private final GetProgress getProgress;

    public ProgressController(SaveProgress saveProgress,
                              ListContinueWatching listContinueWatching,
                              GetProgress getProgress) {
        this.saveProgress = saveProgress;
        this.listContinueWatching = listContinueWatching;
        this.getProgress = getProgress;
    }

    @Put("/{mediaItemId}/{fileName}")
    public HttpResponse<?> save(@PathVariable long mediaItemId,
                                @PathVariable String fileName,
                                @Body ProgressRequest body,
                                Authentication authentication) {
        saveProgress.save(userId(authentication), mediaItemId, fileName,
                body.positionSeconds(), body.durationSeconds());
        return HttpResponse.noContent();
    }

    @Get
    public List<ContinueWatchingItem> list(Authentication authentication) {
        return listContinueWatching.list(userId(authentication));
    }

    @Get("/{mediaItemId}/{fileName}")
    public HttpResponse<?> get(@PathVariable long mediaItemId,
                               @PathVariable String fileName,
                               Authentication authentication) {
        Optional<ProgressPosition> position =
                getProgress.get(userId(authentication), mediaItemId, fileName);
        if (position.isPresent()) {
            return HttpResponse.ok(position.get());
        }
        return HttpResponse.notFound();
    }

    private long userId(Authentication authentication) {
        return ((Number) authentication.getAttributes().get("userId")).longValue();
    }
}
