package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.User;

/** Cuentas y sesión. Después de {@link #login} las demás llamadas van identificadas con ese usuario. */
public interface Accounts {
    User login(String usernameOrEmail, String password);

    void logout();

    void register(String username, String email, String password);

    void delete(String userId);

    void requestPasswordReset(String email);

    void resetPassword(String code, String newPassword);

    String usernameOf(String userId);
}
