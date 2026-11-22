package software.ulpgc.authentication.architecture.ports;

public interface TokenGenerator {
    /** Genera un token aleatorio, impredecible y apto para URL. */
    String generate();
}
