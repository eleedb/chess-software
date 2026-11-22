package software.ulpgc.match.infrastructure.adapters;

import software.ulpgc.match.architecture.ports.RoomCodeGenerator;

import java.security.SecureRandom;

/** Códigos de 4 caracteres sin los que se confunden al dictarlos (0/O, 1/I). */
public class RandomRoomCodeGenerator implements RoomCodeGenerator {
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 4;
    private final SecureRandom random = new SecureRandom();

    @Override
    public String next() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) code.append(CHARS.charAt(random.nextInt(CHARS.length())));
        return code.toString();
    }
}
