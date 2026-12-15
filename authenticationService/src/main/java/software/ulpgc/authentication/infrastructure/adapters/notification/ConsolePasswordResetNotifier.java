package software.ulpgc.authentication.infrastructure.adapters.notification;

import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;

/** No emails are sent in development: the recovery code is written to the console. */
public class ConsolePasswordResetNotifier implements PasswordResetNotifier {
    @Override
    public void sendResetToken(String email, String resetToken) {
        System.out.println("[password-reset] Code for " + email + ": " + resetToken);
    }
}
