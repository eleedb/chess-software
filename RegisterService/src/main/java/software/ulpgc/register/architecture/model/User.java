package software.ulpgc.register.architecture.model;

import java.time.Instant;

/**
 * Cuenta de usuario. Cualquier usuario puede ver partidas (espectador);
 * solo se convierte en jugador (PlayerService) cuando juega su primera partida.
 */
public record User(String id, String username, String email, Instant registeredAt) {

    public boolean conflictsWith(User other) {
        return id.equals(other.id)
                || username.equalsIgnoreCase(other.username)
                || email.equalsIgnoreCase(other.email);
    }
}
