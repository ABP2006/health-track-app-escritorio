package itc.healthtrackapp.model;

public enum AlertLevel {
    NORMAL("normal", "Normal"),
    CUIDADO("cuidado", "Cuidado"),
    ATENCION("atencion", "Atencion");

    private final String value;
    private final String label;

    AlertLevel(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String value() {
        return value;
    }

    public String label() {
        return label;
    }

    public static AlertLevel max(AlertLevel a, AlertLevel b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }

    public static AlertLevel fromValue(String value) {
        if (value == null) {
            return NORMAL;
        }
        for (AlertLevel level : values()) {
            if (level.value.equalsIgnoreCase(value) || level.name().equalsIgnoreCase(value)) {
                return level;
            }
        }
        return NORMAL;
    }
}
