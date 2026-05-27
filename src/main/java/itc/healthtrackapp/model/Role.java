package itc.healthtrackapp.model;

public enum Role {
    PACIENTE("paciente", "Paciente"),
    MEDICO("medico", "Medico"),
    FAMILIAR("familiar", "Familiar"),
    ADMIN("admin", "Administrador");

    private final String value;
    private final String label;

    Role(String value, String label) {
        this.value = value;
        this.label = label;
    }

    public String value() {
        return value;
    }

    public String label() {
        return label;
    }

    public static Role fromValue(String value) {
        if (value == null) {
            return PACIENTE;
        }
        for (Role role : values()) {
            if (role.value.equalsIgnoreCase(value) || role.name().equalsIgnoreCase(value)) {
                return role;
            }
        }
        return PACIENTE;
    }
}
