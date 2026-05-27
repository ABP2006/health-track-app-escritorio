package itc.healthtrackapp.model;

import java.time.Instant;

public class HealthMetric {
    private String id;
    private Instant fecha;
    private Integer presionSistolica;
    private Integer presionDiastolica;
    private Integer glucosa;
    private Double peso;
    private Double imc;
    private Integer frecuenciaCardiaca;
    private String nota;
    private AlertLevel nivelAlerta;
    private String recomendacion;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Instant getFecha() {
        return fecha;
    }

    public void setFecha(Instant fecha) {
        this.fecha = fecha;
    }

    public Integer getPresionSistolica() {
        return presionSistolica;
    }

    public void setPresionSistolica(Integer presionSistolica) {
        this.presionSistolica = presionSistolica;
    }

    public Integer getPresionDiastolica() {
        return presionDiastolica;
    }

    public void setPresionDiastolica(Integer presionDiastolica) {
        this.presionDiastolica = presionDiastolica;
    }

    public Integer getGlucosa() {
        return glucosa;
    }

    public void setGlucosa(Integer glucosa) {
        this.glucosa = glucosa;
    }

    public Double getPeso() {
        return peso;
    }

    public void setPeso(Double peso) {
        this.peso = peso;
    }

    public Double getImc() {
        return imc;
    }

    public void setImc(Double imc) {
        this.imc = imc;
    }

    public Integer getFrecuenciaCardiaca() {
        return frecuenciaCardiaca;
    }

    public void setFrecuenciaCardiaca(Integer frecuenciaCardiaca) {
        this.frecuenciaCardiaca = frecuenciaCardiaca;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public AlertLevel getNivelAlerta() {
        return nivelAlerta == null ? AlertLevel.NORMAL : nivelAlerta;
    }

    public void setNivelAlerta(AlertLevel nivelAlerta) {
        this.nivelAlerta = nivelAlerta;
    }

    public String getRecomendacion() {
        return recomendacion;
    }

    public void setRecomendacion(String recomendacion) {
        this.recomendacion = recomendacion;
    }
}
