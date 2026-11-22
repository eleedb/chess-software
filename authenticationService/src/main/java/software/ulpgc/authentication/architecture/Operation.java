package software.ulpgc.authentication.architecture;

/**
 * Puerto de entrada: cada caso de uso del servicio es una Operation.
 * La infraestructura traduce la petición a un Input y el Output a la respuesta HTTP.
 */
public interface Operation {
    Output execute(Input input);

    interface Input {
        /** Clave con la que la infraestructura expone el token de sesión (cabecera Authorization: Bearer ...). */
        String SESSION_TOKEN = "sessionToken";

        String get(String key);
    }

    interface Output {
        int status();

        /** Cuerpo de la respuesta (Map, List, record...) o null si no hay cuerpo. */
        Object body();
    }
}
