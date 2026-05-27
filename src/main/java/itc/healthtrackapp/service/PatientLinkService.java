package itc.healthtrackapp.service;

import itc.healthtrackapp.model.PatientLink;
import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PatientLinkService {
    private final FirestoreService firestore = new FirestoreService();
    private final UserService userService = new UserService();

    public PatientLink linkByPatientCode(AuthSession session, String rawCode) throws IOException, InterruptedException {
        String code = rawCode == null ? "" : rawCode.trim().toUpperCase();
        if (code.isBlank()) {
            throw new IllegalArgumentException("Escribe el codigo del paciente.");
        }
        UserProfile patient = userService.listUsers(session).stream()
                .filter(user -> user.getRol() == Role.PACIENTE)
                .filter(user -> code.equalsIgnoreCase(user.getCodigoPaciente()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No encontre un paciente con ese codigo."));

        boolean exists = listLinkedPatients(session).stream()
                .anyMatch(link -> patient.getUid().equals(link.getPacienteUid()));
        if (exists) {
            throw new IllegalArgumentException("Ese paciente ya esta vinculado a tu cuenta.");
        }

        PatientLink link = new PatientLink();
        link.setPacienteUid(patient.getUid());
        link.setPacienteNombre(patient.getNombre());
        link.setPacienteCondicion(patient.getCondicion());
        link.setUsuarioVinculadoUid(session.uid());
        link.setRolVinculado(session.profile().getRol());
        link.setCodigoPaciente(patient.getCodigoPaciente());
        link.setEstado("activo");
        link.setFechaInicio(Instant.now());

        String id = session.uid() + "_" + patient.getUid();
        firestore.setDocument("relaciones/" + id, toFields(link), session.idToken());
        link.setId(id);
        return link;
    }

    public List<PatientLink> listLinkedPatients(AuthSession session) throws IOException, InterruptedException {
        List<PatientLink> links = firestore.listDocuments("relaciones", session.idToken()).stream()
                .map(doc -> fromFields(doc.id(), doc.fields()))
                .filter(link -> session.uid().equals(link.getUsuarioVinculadoUid()))
                .sorted(Comparator.comparing(PatientLink::getFechaInicio, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        migrateLegacyIds(session, links);
        return links;
    }

    private void migrateLegacyIds(AuthSession session, List<PatientLink> links) {
        List<PatientLink> pending = new ArrayList<>(links);
        for (PatientLink link : pending) {
            String expectedId = session.uid() + "_" + link.getPacienteUid();
            if (link.getPacienteUid() == null || expectedId.equals(link.getId())) {
                continue;
            }
            try {
                firestore.setDocument("relaciones/" + expectedId, toFields(link), session.idToken());
                link.setId(expectedId);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            } catch (IOException ignored) {
                return;
            } catch (RuntimeException ignored) {
                return;
            }
        }
    }

    public static Map<String, Object> toFields(PatientLink link) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("pacienteUid", link.getPacienteUid());
        fields.put("pacienteNombre", link.getPacienteNombre());
        fields.put("pacienteCondicion", link.getPacienteCondicion());
        fields.put("usuarioVinculadoUid", link.getUsuarioVinculadoUid());
        fields.put("rolVinculado", link.getRolVinculado().value());
        fields.put("codigoPaciente", link.getCodigoPaciente());
        fields.put("estado", link.getEstado());
        fields.put("fechaInicio", link.getFechaInicio());
        return fields;
    }

    public static PatientLink fromFields(String id, Map<String, Object> fields) {
        PatientLink link = new PatientLink();
        link.setId(id);
        link.setPacienteUid(UserService.string(fields, "pacienteUid"));
        link.setPacienteNombre(UserService.string(fields, "pacienteNombre"));
        link.setPacienteCondicion(UserService.string(fields, "pacienteCondicion"));
        link.setUsuarioVinculadoUid(UserService.string(fields, "usuarioVinculadoUid"));
        link.setRolVinculado(Role.fromValue(UserService.string(fields, "rolVinculado")));
        link.setCodigoPaciente(UserService.string(fields, "codigoPaciente"));
        link.setEstado(UserService.string(fields, "estado"));
        link.setFechaInicio(UserService.instant(fields, "fechaInicio"));
        return link;
    }
}
