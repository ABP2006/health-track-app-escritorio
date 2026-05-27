package itc.healthtrackapp.service;

import itc.healthtrackapp.model.AlertLevel;
import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.UserProfile;

import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HealthMetricService {
    private final FirestoreService firestore = new FirestoreService();
    private final RecommendationService recommendationService = new RecommendationService();

    public HealthMetric save(AuthSession session, HealthMetric metric) throws IOException, InterruptedException {
        UserProfile profile = session.profile();
        metric.setFecha(Instant.now());
        calculateBmi(metric, profile);
        recommendationService.evaluate(metric, profile);

        String id = firestore.addDocument("users/" + session.uid() + "/metricas", toFields(metric), session.idToken());
        metric.setId(id);
        if (metric.getNivelAlerta() != AlertLevel.NORMAL) {
            saveAlert(session, metric);
        }
        return metric;
    }

    public List<HealthMetric> list(AuthSession session) throws IOException, InterruptedException {
        return listForPatient(session, session.uid());
    }

    public List<HealthMetric> listForPatient(AuthSession session, String patientUid) throws IOException, InterruptedException {
        if (patientUid == null || patientUid.isBlank()) {
            return List.of();
        }
        return firestore.listDocuments("users/" + patientUid + "/metricas", session.idToken()).stream()
                .map(doc -> fromFields(doc.id(), doc.fields()))
                .sorted(Comparator.comparing(HealthMetric::getFecha, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private void saveAlert(AuthSession session, HealthMetric metric) throws IOException, InterruptedException {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("fecha", metric.getFecha());
        fields.put("nivel", metric.getNivelAlerta().value());
        fields.put("titulo", metric.getNivelAlerta() == AlertLevel.ATENCION ? "Atencion requerida" : "Valor para cuidar");
        fields.put("mensaje", metric.getRecomendacion());
        fields.put("recomendacion", metric.getRecomendacion());
        fields.put("metricaId", metric.getId() == null ? "" : metric.getId());
        fields.put("vista", false);
        firestore.addDocument("users/" + session.uid() + "/alertas", fields, session.idToken());
    }

    private static void calculateBmi(HealthMetric metric, UserProfile profile) {
        if (metric.getPeso() == null || profile == null || profile.getEstaturaCm() == null || profile.getEstaturaCm() <= 0) {
            return;
        }
        double meters = profile.getEstaturaCm() / 100.0;
        double bmi = metric.getPeso() / (meters * meters);
        metric.setImc(Math.round(bmi * 10.0) / 10.0);
    }

    public static Map<String, Object> toFields(HealthMetric metric) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("fecha", metric.getFecha());
        fields.put("presionSistolica", metric.getPresionSistolica());
        fields.put("presionDiastolica", metric.getPresionDiastolica());
        fields.put("glucosa", metric.getGlucosa());
        fields.put("peso", metric.getPeso());
        fields.put("imc", metric.getImc());
        fields.put("frecuenciaCardiaca", metric.getFrecuenciaCardiaca());
        fields.put("nota", metric.getNota());
        fields.put("nivelAlerta", metric.getNivelAlerta().value());
        fields.put("recomendacion", metric.getRecomendacion());
        return fields;
    }

    public static HealthMetric fromFields(String id, Map<String, Object> fields) {
        HealthMetric metric = new HealthMetric();
        metric.setId(id);
        metric.setFecha(UserService.instant(fields, "fecha"));
        metric.setPresionSistolica(UserService.integer(fields, "presionSistolica"));
        metric.setPresionDiastolica(UserService.integer(fields, "presionDiastolica"));
        metric.setGlucosa(UserService.integer(fields, "glucosa"));
        metric.setPeso(UserService.decimal(fields, "peso"));
        metric.setImc(UserService.decimal(fields, "imc"));
        metric.setFrecuenciaCardiaca(UserService.integer(fields, "frecuenciaCardiaca"));
        metric.setNota(UserService.string(fields, "nota"));
        metric.setNivelAlerta(AlertLevel.fromValue(UserService.string(fields, "nivelAlerta")));
        metric.setRecomendacion(UserService.string(fields, "recomendacion"));
        return metric;
    }
}
