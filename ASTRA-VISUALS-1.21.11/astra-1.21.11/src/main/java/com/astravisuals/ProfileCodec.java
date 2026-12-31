package com.astravisuals.profile;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Compact share-code helper.
 * Serialize AstraConfig to JSON first, then encode with encodeJson().
 * Validate and parse the returned JSON with your project's JSON library.
 */
public final class ProfileCodec {
    private ProfileCodec() {}

    public static String encodeJson(String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        return "ASTRA1-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String decodeToJson(String code) {
        if (code == null || !code.startsWith("ASTRA1-")) {
            throw new IllegalArgumentException("Invalid ASTRA profile code");
        }
        byte[] bytes = Base64.getUrlDecoder().decode(code.substring("ASTRA1-".length()));
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
