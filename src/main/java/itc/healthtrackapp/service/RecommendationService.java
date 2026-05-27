package itc.healthtrackapp.service;

import itc.healthtrackapp.model.AlertLevel;
import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.UserProfile;

import java.util.ArrayList;
import java.util.List;

public class RecommendationService {

    public HealthMetric evaluate(HealthMetric metric, UserProfile profile) {
        AlertLevel level = AlertLevel.NORMAL;
        List<String> recommendations = new ArrayList<>();

        if (metric.getPresionSistolica() != null || metric.getPresionDiastolica() != null) {
            int sys = metric.getPresionSistolica() == null ? -1 : metric.getPresionSistolica();
            int dia = metric.getPresionDiastolica() == null ? -1 : metric.getPresionDiastolica();
            if (sys >= 180 || dia >= 120) {
                level = AlertLevel.ATENCION;
                recommendations.add("Presion muy alta: descansa y contacta a tu medico si se mantiene.");
            } else if (sys >= 140 || dia >= 90) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Presion elevada: reduce sodio, evita esfuerzo intenso y registra otra medicion.");
            }
            if ((sys > 0 && sys < 90) || (dia > 0 && dia < 60)) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Presion baja: sientate, hidrátate y vuelve a medir. Si hay mareo o debilidad, busca apoyo medico.");
            }
            if ((sys > 0 && sys < 70) || (dia > 0 && dia < 40)) {
                level = AlertLevel.ATENCION;
                recommendations.add("Presion demasiado baja: evita levantarte rapido y contacta a un medico si te sientes mal.");
            }
        }

        if (metric.getGlucosa() != null) {
            if (metric.getGlucosa() >= 250) {
                level = AlertLevel.ATENCION;
                recommendations.add("Glucosa muy alta: evita azucar y consulta a tu medico si no baja.");
            } else if (metric.getGlucosa() >= 140) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Glucosa alta: toma agua, evita alimentos azucarados y monitorea.");
            } else if (metric.getGlucosa() > 0 && metric.getGlucosa() < 54) {
                level = AlertLevel.ATENCION;
                recommendations.add("Glucosa demasiado baja: busca apoyo medico si hay confusion, debilidad o sudoracion.");
            } else if (metric.getGlucosa() > 0 && metric.getGlucosa() < 70) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Glucosa baja: toma una fuente de carbohidrato rapido y vuelve a medir.");
            }
        }

        if (metric.getImc() != null) {
            if (metric.getImc() >= 35) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("IMC elevado: prioriza actividad ligera y seguimiento nutricional.");
            } else if (metric.getImc() >= 30) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("IMC en rango de obesidad: una caminata suave puede ayudar si te sientes bien.");
            }
        }

        if (metric.getFrecuenciaCardiaca() != null) {
            if (metric.getFrecuenciaCardiaca() >= 120) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Pulso alto: descansa y evita ejercicio intenso por ahora.");
            } else if (metric.getFrecuenciaCardiaca() > 0 && metric.getFrecuenciaCardiaca() < 50) {
                level = AlertLevel.max(level, AlertLevel.CUIDADO);
                recommendations.add("Pulso bajo: descansa y consulta si tienes mareo, dolor o debilidad.");
            }
        }

        if (recommendations.isEmpty()) {
            recommendations.add("Tus valores registrados se ven estables. Sigue monitoreando tu salud.");
        }

        metric.setNivelAlerta(level);
        metric.setRecomendacion(String.join(" ", recommendations));
        return metric;
    }

    public String conditionFocus(UserProfile profile) {
        String condition = profile == null ? "" : profile.getCondicion().toLowerCase();
        if (condition.contains("hipert")) {
            return "Hoy prioriza presion arterial y pulso.";
        }
        if (condition.contains("diabet")) {
            return "Hoy prioriza glucosa y registra como te sientes.";
        }
        if (condition.contains("obes")) {
            return "Hoy prioriza peso, IMC y actividad ligera.";
        }
        return "Registra cualquier dato que tengas disponible.";
    }
}
