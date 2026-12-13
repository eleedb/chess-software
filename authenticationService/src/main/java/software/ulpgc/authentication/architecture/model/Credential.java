package software.ulpgc.authentication.architecture.model;

public record Credential(String userId, String username, String email, String passwordHash) {

    public boolean identifiedBy(String login) {
        return username.equalsIgnoreCase(login) || email.equalsIgnoreCase(login);
    }

    public Credential withPasswordHash(String newHash) {
        return new Credential(userId, username, email, newHash);
    }
}
