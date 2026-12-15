package software.ulpgc.frontend.architecture.application;

import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.ports.Accounts;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** User names, remembering the ones already requested. */
public class PlayerNames {
    private final Accounts accounts;
    private final Map<String, String> names = new ConcurrentHashMap<>();

    public PlayerNames(Accounts accounts) {
        this.accounts = accounts;
    }

    public String of(String userId) {
        return names.computeIfAbsent(userId, this::ask);
    }

    private String ask(String userId) {
        try {
            return accounts.usernameOf(userId);
        } catch (NotFoundException e) {
            return "account removed";
        }
    }
}
