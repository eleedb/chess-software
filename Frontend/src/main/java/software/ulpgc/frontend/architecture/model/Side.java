package software.ulpgc.frontend.architecture.model;

public enum Side {
    WHITE("Blancas"), BLACK("Negras");

    private final String label;

    Side(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public Side opposite() {
        return this == WHITE ? BLACK : WHITE;
    }
}
