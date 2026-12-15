package software.ulpgc.frontend.architecture.application;

import java.util.List;

/** What the user has selected on the board: a square, its legal targets and, if a pawn is promoting, where to. */
class Selection {
    private String square;
    private List<String> legalTargets = List.of();
    private String promotionTarget;

    void select(String square) {
        clear();
        this.square = square;
    }

    void clear() {
        square = null;
        legalTargets = List.of();
        promotionTarget = null;
    }

    /** Returns false if another square has been selected since they were requested. */
    boolean showTargets(String from, List<String> targets) {
        if (!from.equals(square)) return false;
        legalTargets = targets;
        return true;
    }

    boolean canMoveTo(String target) {
        return legalTargets.contains(target);
    }

    /** The pawn reaches the last rank: the promotion piece is still unknown. */
    void startPromotion(String target) {
        promotionTarget = target;
    }

    void endPromotion() {
        promotionTarget = null;
    }

    boolean isPromoting() {
        return promotionTarget != null;
    }

    String square() { return square; }
    List<String> legalTargets() { return legalTargets; }
    String promotionTarget() { return promotionTarget; }
}
