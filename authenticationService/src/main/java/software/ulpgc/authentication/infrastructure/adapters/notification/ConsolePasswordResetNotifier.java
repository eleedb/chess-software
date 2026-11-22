package software.ulpgc.authentication.infrastructure.adapters.notification;

import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Adaptador de desarrollo: escribe el enlace de recuperación en la consola.
 * Para producción basta con otro adaptador (SMTP, SendGrid...) que implemente el mismo puerto.
 */
public class ConsolePasswordResetNotifier implements PasswordResetNotifier {
    private final String resetPageUrl;

    public ConsolePasswordResetNotifier(String resetPageUrl) {
        this.resetPageUrl = resetPageUrl;
    }

    /** El token va tras '#': el navegador no envía esa parte al servidor, así que no queda en los logs de nginx. */
    @Override
    public void sendResetToken(String email, String resetToken) {
        System.out.println("[password-reset] Para " + email + ": " + resetPageUrl
                + "#token=" + URLEncoder.encode(resetToken, StandardCharsets.UTF_8));
    }
}
