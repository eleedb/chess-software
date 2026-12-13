package software.ulpgc.register.architecture;

public interface Operation {
    Output execute(Input input);

    interface Input {
        String SESSION_TOKEN = "sessionToken";

        String get(String key);
    }

    interface Output {
        int status();

        Object body();
    }
}
