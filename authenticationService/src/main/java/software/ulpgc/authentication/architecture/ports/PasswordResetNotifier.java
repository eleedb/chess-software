package software.ulpgc.authentication.architecture.ports;

public interface PasswordResetNotifier {
    void sendResetToken(String email, String resetToken);
}
