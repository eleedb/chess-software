package software.ulpgc.authentication.architecture.ports;

/** Hace llegar al usuario el token para restablecer su contraseña (email, SMS, consola...). */
public interface PasswordResetNotifier {
    void sendResetToken(String email, String resetToken);
}
