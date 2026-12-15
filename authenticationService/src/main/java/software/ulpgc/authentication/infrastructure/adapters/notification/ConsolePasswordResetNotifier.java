package software.ulpgc.authentication.infrastructure.adapters.notification;

import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;

/** En desarrollo no se envían emails: el código de recuperación se escribe en la consola. */
public class ConsolePasswordResetNotifier implements PasswordResetNotifier {
    @Override
    public void sendResetToken(String email, String resetToken) {
        System.out.println("[password-reset] Código para " + email + ": " + resetToken);
    }
}
