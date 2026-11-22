package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.domain.exception.InvalidMatchException;
import software.ulpgc.match.architecture.domain.exception.PlayerNotEligibleException;
import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.domain.service.MatchMaker;

/** Empareja directamente a dos usuarios indicando quién lleva blancas y quién negras. */
public class CreateMatchOperation implements Operation {
    private final MatchMaker matchMaker;

    public CreateMatchOperation(MatchMaker matchMaker) {
        this.matchMaker = matchMaker;
    }

    @Override
    public Output execute(Input input) {
        try {
            return Response.created(MatchView.of(
                    matchMaker.create(input.get("whitePlayerId"), input.get("blackPlayerId"))));
        } catch (InvalidMatchException e) {
            return Response.error(400, e.getMessage());
        } catch (PlayerNotEligibleException e) {
            return Response.error(404, e.getMessage());
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo crear la partida, inténtalo más tarde");
        }
    }
}
