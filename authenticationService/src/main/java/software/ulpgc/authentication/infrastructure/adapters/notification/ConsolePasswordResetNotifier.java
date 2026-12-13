package software.ulpgc.authentication.infrastructure.adapters.notification;

import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;

/**
 * En desarrollo no se envían emails: el enlace de recuperación se escribe en la consola.
 * El token va tras '#' porque el navegador no envía esa parte al servidor y así no queda en los logs.
 */
public class ConsolePasswordResetNotifier implements PasswordResetNotifier {
    private final String resetPageUrl;

    public ConsolePasswordResetNotifier(String resetPageUrl) {
        this.resetPageUrl = resetPageUrl;
    }

    @Override
    public void sendResetToken(String email, String resetToken) {
        System.out.println("[password-reset] Para " + email + ": " + resetPageUrl + "#token=" + resetToken);
    }
}
