package itc.healthtrackapp.service;

import itc.healthtrackapp.model.Medication;

import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MedicationService {
    private final FirestoreService firestore = new FirestoreService();

    public Medication save(AuthSession session, Medication medication) throws IOException, InterruptedException {
        medication.setCreadoEn(Instant.now());
        medication.setActivo(true);
        String id = firestore.addDocument("users/" + session.uid() + "/medicamentos", toFields(medication), session.idToken());
        medication.setId(id);
        return medication;
    }

    public List<Medication> list(AuthSession session) throws IOException, InterruptedException {
        return listForPatient(session, session.uid());
    }

    public List<Medication> listForPatient(AuthSession session, String patientUid) throws IOException, InterruptedException {
        if (patientUid == null || patientUid.isBlank()) {
            return List.of();
        }
        return firestore.listDocuments("users/" + patientUid + "/medicamentos", session.idToken()).stream()
                .map(doc -> fromFields(doc.id(), doc.fields()))
                .sorted(Comparator.comparing(Medication::getCreadoEn, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private static Map<String, Object> toFields(Medication medication) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("nombre", medication.getNombre());
        fields.put("dosis", medication.getDosis());
        fields.put("frecuencia", medication.getFrecuencia());
        fields.put("hora", medication.getHora());
        fields.put("notas", medication.getNotas());
        fields.put("activo", medication.isActivo());
        fields.put("creadoEn", medication.getCreadoEn());
        return fields;
    }

    private static Medication fromFields(String id, Map<String, Object> fields) {
        Medication medication = new Medication();
        medication.setId(id);
        medication.setNombre(UserService.string(fields, "nombre"));
        medication.setDosis(UserService.string(fields, "dosis"));
        medication.setFrecuencia(UserService.string(fields, "frecuencia"));
        medication.setHora(UserService.string(fields, "hora"));
        medication.setNotas(UserService.string(fields, "notas"));
        medication.setActivo(UserService.bool(fields, "activo", true));
        medication.setCreadoEn(UserService.instant(fields, "creadoEn"));
        return medication;
    }
}
