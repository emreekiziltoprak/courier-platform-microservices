package com.emrekiziltoprak.courier.outbox;

public interface TraceContextProvider {
    String currentTraceparent();
}
