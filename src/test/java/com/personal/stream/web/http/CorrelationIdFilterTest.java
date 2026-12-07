package com.personal.stream.web.http;

import io.micronaut.context.propagation.slf4j.MdcPropagationContext;
import io.micronaut.core.convert.value.MutableConvertibleValues;
import io.micronaut.core.convert.value.MutableConvertibleValuesMap;
import io.micronaut.core.propagation.MutablePropagatedContext;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MutableHttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void cleanMdc() {
        MDC.clear();
    }

    @Test
    void usesIncomingRequestId() {
        HttpRequest<?> request = HttpRequest.GET("/").header(CorrelationIdFilter.HEADER, "trace-123");
        MutablePropagatedContext ctx = mock(MutablePropagatedContext.class);
        when(ctx.add(any())).thenReturn(ctx);

        filter.before(request, ctx);

        assertEquals("trace-123", request.getAttributes().get(CorrelationIdFilter.ATTR, String.class).orElse(null));
        verify(ctx).add(any(MdcPropagationContext.class));
        assertNull(MDC.get(CorrelationIdFilter.MDC_KEY), "filter thread MDC is cleaned after the snapshot");
    }

    @Test
    void generatesUuidWhenHeaderAbsent() {
        HttpRequest<?> request = HttpRequest.GET("/");
        MutablePropagatedContext ctx = mock(MutablePropagatedContext.class);
        when(ctx.add(any())).thenReturn(ctx);

        filter.before(request, ctx);

        String id = request.getAttributes().get(CorrelationIdFilter.ATTR, String.class).orElseThrow();
        assertDoesNotThrow(() -> UUID.fromString(id));
    }

    @Test
    void generatesUuidWhenHeaderBlank() {
        HttpRequest<?> request = mock(HttpRequest.class);
        HttpHeaders headers = mock(HttpHeaders.class);
        when(request.getHeaders()).thenReturn(headers);
        when(headers.get(CorrelationIdFilter.HEADER, String.class)).thenReturn(Optional.of("   "));
        MutableConvertibleValues<Object> attributes = new MutableConvertibleValuesMap<>();
        when(request.getAttributes()).thenReturn(attributes);
        MutablePropagatedContext ctx = mock(MutablePropagatedContext.class);
        when(ctx.add(any())).thenReturn(ctx);

        filter.before(request, ctx);

        String id = attributes.get(CorrelationIdFilter.ATTR, String.class).orElseThrow();
        assertDoesNotThrow(() -> UUID.fromString(id));
    }

    @Test
    void snapshotsCorrelationIdIntoPropagationContext() {
        HttpRequest<?> request = HttpRequest.GET("/").header(CorrelationIdFilter.HEADER, "trace-abc");
        MutablePropagatedContext ctx = mock(MutablePropagatedContext.class);
        doAnswer(invocation -> {
            assertEquals("trace-abc", MDC.get(CorrelationIdFilter.MDC_KEY));
            return ctx;
        }).when(ctx).add(any(MdcPropagationContext.class));

        filter.before(request, ctx);
    }

    @Test
    void echoesHeaderOnResponse() {
        HttpRequest<?> request = HttpRequest.GET("/").header(CorrelationIdFilter.HEADER, "trace-xyz");
        MutablePropagatedContext ctx = mock(MutablePropagatedContext.class);
        when(ctx.add(any())).thenReturn(ctx);
        filter.before(request, ctx);

        MutableHttpResponse<?> response = HttpResponse.ok();
        filter.after(request, response);

        assertEquals("trace-xyz", response.getHeaders().get(CorrelationIdFilter.HEADER));
    }
}
