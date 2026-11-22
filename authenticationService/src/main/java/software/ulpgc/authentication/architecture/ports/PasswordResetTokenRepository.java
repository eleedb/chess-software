package software.ulpgc.authentication.architecture.ports;

import software.ulpgc.authentication.architecture.model.PasswordResetToken;

import java.util.Optional;

public interface PasswordResetTokenRepository {
    void save(PasswordResetToken token);

    Optional<PasswordResetToken> find(String token);

    void remove(String token);

    void removeAllOf(String userId);
}
