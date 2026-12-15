package software.ulpgc.player.architecture.ports;

/** Port to RegisterService, the owner of the user accounts. */
public interface UserDirectory {
    boolean exists(String userId);
}
