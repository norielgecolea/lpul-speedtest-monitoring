package org.nors.dev.codes.lpu.security;

import java.util.List;

/** Browser origins allowed to call the API during local development. */
public final class CorsOrigins {

    public static final List<String> PATTERNS = List.of(
            "http://localhost:*",
            "http://127.0.0.1:*"
    );

    private CorsOrigins() {
    }
}
