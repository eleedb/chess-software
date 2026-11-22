package software.ulpgc.player.architecture.ports;

/** Puerto hacia el servicio dueño de las cuentas (RegisterService). */
public interface UserDirectory {
    boolean exists(String userId);
}
