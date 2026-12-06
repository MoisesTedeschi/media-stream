package com.personal.stream.web.favorite;

import com.personal.stream.application.library.ToggleFavorite;
import com.personal.stream.domain.port.MediaRepository;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Put;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Favorite endpoints. Favorites are stored per user, so each account keeps its
 * own list.
 */
@Controller("/api/favorites")
@Secured(SecurityRule.IS_AUTHENTICATED)
@Tag(name = "favorites")
public class FavoriteController {

    private final ToggleFavorite toggleFavorite;
    private final MediaRepository mediaRepository;

    public FavoriteController(ToggleFavorite toggleFavorite, MediaRepository mediaRepository) {
        this.toggleFavorite = toggleFavorite;
        this.mediaRepository = mediaRepository;
    }

    @Put("/{mediaId}")
    public HttpResponse<?> add(@PathVariable long mediaId, Authentication authentication) {
        if (!mediaRepository.existsById(mediaId)) {
            return HttpResponse.notFound();
        }
        toggleFavorite.add(userId(authentication), mediaId);
        return HttpResponse.noContent();
    }

    @Delete("/{mediaId}")
    public HttpResponse<?> remove(@PathVariable long mediaId, Authentication authentication) {
        toggleFavorite.remove(userId(authentication), mediaId);
        return HttpResponse.noContent();
    }

    private long userId(Authentication authentication) {
        return ((Number) authentication.getAttributes().get("userId")).longValue();
    }
}
