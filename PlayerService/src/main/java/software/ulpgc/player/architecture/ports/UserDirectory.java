package software.ulpgc.player.architecture.ports;

/** Puerto hacia RegisterService, dueño de las cuentas de usuario. */
public interface UserDirectory {
    boolean exists(String userId);
}
