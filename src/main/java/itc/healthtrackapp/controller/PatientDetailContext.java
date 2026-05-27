package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.PatientLink;

public final class PatientDetailContext {
    private static PatientLink selected;

    private PatientDetailContext() {
    }

    public static PatientLink selected() {
        return selected;
    }

    public static void select(PatientLink link) {
        selected = link;
    }

    public static void clear() {
        selected = null;
    }
}
