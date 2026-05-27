package itc.healthtrackapp.service;

import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.List;

public class UserService {
    private final FirestoreService firestore = new FirestoreService();

    public Optional<UserProfile> findCurrentProfile(AuthSession session) throws IOException, InterruptedException {
        return firestore.getDocument("users/" + session.uid(), session.idToken())
                .map(fields -> fromFields(session.uid(), fields));
    }

    public UserProfile createProfile(AuthSession session, UserProfile profile) throws IOException, InterruptedException {
        profile.setUid(session.uid());
        profile.setCorreo(session.email());
        profile.setActivo(true);
        profile.setCreadoEn(Instant.now());
        if (profile.getRol() == Role.PACIENTE && (profile.getCodigoPaciente() == null || profile.getCodigoPaciente().isBlank())) {
            profile.setCodigoPaciente(generatePatientCode(profile.getNombre()));
        }
        firestore.setDocument("users/" + session.uid(), toFields(profile), session.idToken());
        return profile;
    }

    public void updateProfile(AuthSession session, UserProfile profile) throws IOException, InterruptedException {
        firestore.setDocument("users/" + session.uid(), toFields(profile), session.idToken());
    }

    public List<UserProfile> listUsers(AuthSession session) throws IOException, InterruptedException {
        return firestore.listDocuments("users", session.idToken()).stream()
                .map(doc -> fromFields(doc.id(), doc.fields()))
                .toList();
    }

    public void adminUpdateUser(AuthSession session, UserProfile profile) throws IOException, InterruptedException {
        firestore.updateDocument("users/" + profile.getUid(), toFields(profile), session.idToken());
    }

    public static UserProfile fromFields(String uid, Map<String, Object> fields) {
        UserProfile profile = new UserProfile();
        profile.setUid(uid);
        profile.setNombre(string(fields, "nombre"));
        profile.setCorreo(string(fields, "correo"));
        profile.setRol(Role.fromValue(string(fields, "rol")));
        profile.setActivo(bool(fields, "activo", true));
        profile.setCreadoEn(instant(fields, "creadoEn"));
        profile.setEdad(integer(fields, "edad"));
        profile.setSexo(string(fields, "sexo"));
        profile.setEstaturaCm(decimal(fields, "estaturaCm"));
        profile.setCiudad(string(fields, "ciudad"));
        profile.setCondicion(string(fields, "condicion"));
        profile.setCodigoPaciente(string(fields, "codigoPaciente"));
        return profile;
    }

    public static Map<String, Object> toFields(UserProfile profile) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("nombre", profile.getNombre());
        fields.put("correo", profile.getCorreo());
        fields.put("rol", profile.getRol().value());
        fields.put("activo", profile.isActivo());
        fields.put("creadoEn", profile.getCreadoEn() == null ? Instant.now() : profile.getCreadoEn());
        fields.put("edad", profile.getEdad());
        fields.put("sexo", profile.getSexo());
        fields.put("estaturaCm", profile.getEstaturaCm());
        fields.put("ciudad", profile.getCiudad());
        fields.put("condicion", profile.getCondicion());
        fields.put("codigoPaciente", profile.getCodigoPaciente());
        return fields;
    }

    private static String generatePatientCode(String name) {
        String cleaned = name == null ? "PAC" : name.replaceAll("[^A-Za-z]", "").toUpperCase();
        String prefix = cleaned.length() < 3 ? "PAC" : cleaned.substring(0, 3);
        int value = 1000 + new Random().nextInt(9000);
        return "HT-" + prefix + "-" + value;
    }

    static String string(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    static boolean bool(Map<String, Object> fields, String key, boolean fallback) {
        Object value = fields.get(key);
        return value instanceof Boolean b ? b : fallback;
    }

    static Integer integer(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    static Double decimal(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    static Instant instant(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        return value instanceof Instant i ? i : null;
    }
}
