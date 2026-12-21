package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.outbox.TraceContextProvider;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;

import java.util.HashMap;
import java.util.Map;


public class MicrometerTraceContextProvider implements TraceContextProvider {

    private final Tracer tracer;
    private final Propagator propagator;

    public MicrometerTraceContextProvider(Tracer tracer, Propagator propagator) {
        this.tracer = tracer;
        this.propagator = propagator;
    }

    @Override
    public String currentTraceparent() {
        Span span = tracer.currentSpan();
        if (span == null) {
            return null;
        }
        Map<String, String> headers = new HashMap<>();
        propagator.inject(span.context(), headers, Map::put);
        return headers.get("traceparent");
    }
}

