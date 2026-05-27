package itc.healthtrackapp.model;

import java.time.Instant;

public class PatientLink {
    private String id;
    private String pacienteUid;
    private String pacienteNombre;
    private String pacienteCondicion;
    private String usuarioVinculadoUid;
    private Role rolVinculado;
    private String codigoPaciente;
    private String estado;
    private Instant fechaInicio;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPacienteUid() {
        return pacienteUid;
    }

    public void setPacienteUid(String pacienteUid) {
        this.pacienteUid = pacienteUid;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public String getPacienteCondicion() {
        return pacienteCondicion;
    }

    public void setPacienteCondicion(String pacienteCondicion) {
        this.pacienteCondicion = pacienteCondicion;
    }

    public String getUsuarioVinculadoUid() {
        return usuarioVinculadoUid;
    }

    public void setUsuarioVinculadoUid(String usuarioVinculadoUid) {
        this.usuarioVinculadoUid = usuarioVinculadoUid;
    }

    public Role getRolVinculado() {
        return rolVinculado == null ? Role.FAMILIAR : rolVinculado;
    }

    public void setRolVinculado(Role rolVinculado) {
        this.rolVinculado = rolVinculado;
    }

    public String getCodigoPaciente() {
        return codigoPaciente;
    }

    public void setCodigoPaciente(String codigoPaciente) {
        this.codigoPaciente = codigoPaciente;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Instant getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(Instant fechaInicio) {
        this.fechaInicio = fechaInicio;
    }
}
