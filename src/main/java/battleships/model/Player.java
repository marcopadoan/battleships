package battleships.model;

public class Player {

    private final String name;
    private final BattleField field;

    public Player(String name, BattleField field) {
        this.name = name;
        this.field = field;
    }

    public String getName() {
        return name;
    }

    public BattleField getField() {
        return field;
    }
}
