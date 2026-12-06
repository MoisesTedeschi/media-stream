package com.personal.stream.web.library;

import com.personal.stream.application.library.LibraryPage;
import com.personal.stream.application.library.ListLibrary;
import com.personal.stream.application.library.ScanLibrary;
import com.personal.stream.domain.model.MediaType;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

/**
 * Library listing and scan endpoints. Both require an authenticated session.
 */
@Controller("/api/library")
@Secured(SecurityRule.IS_AUTHENTICATED)
@Tag(name = "library")
public class LibraryController {

    private static final Logger LOG = LoggerFactory.getLogger(LibraryController.class);

    private final ListLibrary listLibrary;
    private final ScanLibrary scanLibrary;

    public LibraryController(ListLibrary listLibrary, ScanLibrary scanLibrary) {
        this.listLibrary = listLibrary;
        this.scanLibrary = scanLibrary;
    }

    @Get
    public LibraryPage list(@QueryValue @Nullable MediaType type,
                            @QueryValue @Nullable String q,
                            @QueryValue(defaultValue = "0") int page,
                            @QueryValue(defaultValue = "50") int size) {
        return listLibrary.list(type, q, page, size);
    }

    @Post("/scan")
    public HttpResponse<?> scan() {
        CompletableFuture<Integer> future = scanLibrary.scan();
        future.whenComplete((count, error) -> {
            if (error != null) {
                LOG.error("Library scan failed", error);
            } else {
                LOG.info("Library scan completed with {} item(s)", count);
            }
        });
        return HttpResponse.accepted();
    }
}
