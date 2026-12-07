package com.personal.stream.web.http;

import io.micronaut.context.propagation.slf4j.MdcPropagationContext;
import io.micronaut.core.propagation.MutablePropagatedContext;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.RequestFilter;
import io.micronaut.http.annotation.ResponseFilter;
import io.micronaut.http.annotation.ServerFilter;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * Assigns a correlation id to every request. Accepts an incoming
 * {@code X-Request-Id}, otherwise generates one, exposes it in the MDC for
 * structured logs and echoes it back on the response.
 *
 * <p>The MDC value is snapshotted into a {@link MdcPropagationContext} so
 * Micronaut carries it across the thread hop to the blocking controller on the
 * I/O pool — otherwise the correlation id would only be visible on the filter's
 * own thread.</p>
 */
@ServerFilter("/**")
public class CorrelationIdFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String ATTR = "correlationId";
    public static final String MDC_KEY = "correlationId";

    @RequestFilter
    public void before(HttpRequest<?> request, MutablePropagatedContext mutablePropagatedContext) {
        String id = request.getHeaders().get(HEADER, String.class)
                .filter(value -> !value.isBlank())
                .orElseGet(() -> UUID.randomUUID().toString());
        request.getAttributes().put(ATTR, id);
        try {
            MDC.put(MDC_KEY, id);
            mutablePropagatedContext.add(new MdcPropagationContext());
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    @ResponseFilter
    public void after(HttpRequest<?> request, MutableHttpResponse<?> response) {
        request.getAttributes().get(ATTR, String.class)
                .ifPresent(id -> response.getHeaders().add(HEADER, id));
    }
}
