package software.ulpgc.authentication.infrastructure.adapters.security;

import software.ulpgc.authentication.architecture.ports.TokenGenerator;

import java.security.SecureRandom;
import java.util.Base64;

public class SecureRandomTokenGenerator implements TokenGenerator {
    private final SecureRandom random = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
