
public enum ChickenState {
    SATIATED("TOK"),
    HUNGRY("ACIKTI"),
    EATING("YIYOR"),
    DEAD("ÖLÜ");

    private final String labelTr;

    ChickenState(String labelTr) {
        this.labelTr = labelTr;
    }

    public String getLabelTr() {
        return labelTr;
    }
}
