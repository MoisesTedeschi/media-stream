package com.personal.stream.web.profile;

import com.personal.stream.domain.model.Profile;
import com.personal.stream.domain.port.ProfileRepository;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.time.Instant;
import java.util.List;

/**
 * Viewing profiles scoped to the authenticated user.
 */
@Controller("/api/profiles")
public class ProfileController {

    private final ProfileRepository profileRepository;

    public ProfileController(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Get
    @Secured(SecurityRule.IS_AUTHENTICATED)
    public List<Profile> list(Authentication authentication) {
        return profileRepository.findByUserId(currentUserId(authentication));
    }

    @Post
    @Secured(SecurityRule.IS_AUTHENTICATED)
    public HttpResponse<Profile> create(@Body @Valid ProfileRequest body, Authentication authentication) {
        Profile profile = new Profile(currentUserId(authentication), body.name(), Instant.now());
        return HttpResponse.created(profileRepository.save(profile));
    }

    private Long currentUserId(Authentication authentication) {
        return ((Number) authentication.getAttributes().get("userId")).longValue();
    }
}
