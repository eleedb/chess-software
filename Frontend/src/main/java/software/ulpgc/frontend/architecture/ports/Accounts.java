package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.User;

/** Accounts and session. After {@link #login}, the other calls are made on behalf of that user. */
public interface Accounts {
    User login(String usernameOrEmail, String password);

    void logout();

    void register(String username, String email, String password);

    void delete(String userId);

    void requestPasswordReset(String email);

    void resetPassword(String code, String newPassword);

    String usernameOf(String userId);
}
