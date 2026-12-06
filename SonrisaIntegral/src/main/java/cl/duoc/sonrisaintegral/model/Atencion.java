package cl.duoc.sonrisaintegral.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Datos comunes de todas las atenciones odontológicas de la clínica.
 * <p>
 * Una atención siempre es de un tipo concreto ({@link LimpiezaProfilaxis} o
 * {@link EndodonciaRestauracion}). Por eso esta clase es <b>abstracta</b>:
 * reúne lo común, valida los datos y deja que cada subclase calcule su costo base.
 * <p>
 * El código es el identificador único y tiene el formato {@code ODO-} seguido de
 * cuatro dígitos (por ejemplo, {@code ODO-1024}). Los métodos set rechazan los
 * datos inválidos con una {@link IllegalArgumentException} cuyo mensaje explica
 * el motivo.
 */
public abstract class Atencion implements Arancelable {

    public static final String PREFIJO_CODIGO = "ODO-";
    private static final String PATRON_CODIGO = "^ODO-\\d{4}$";

    // Estados permitidos, en el orden definido por la ficha del proyecto.
    public static final String ESTADO_AGENDADA = "Agendada";
    public static final String ESTADO_EN_ATENCION = "En atención";
    public static final String ESTADO_ALTA_CLINICA = "Alta clínica";
    public static final String ESTADO_CERRADA = "Cerrada";
    public static final List<String> ESTADOS = List.of(
            ESTADO_AGENDADA, ESTADO_EN_ATENCION, ESTADO_ALTA_CLINICA, ESTADO_CERRADA);

    private String codigo;
    private Paciente paciente;
    private LocalDate fechaAtencion;
    private String profesional;
    private String estado;

    protected Atencion(String codigo, Paciente paciente, LocalDate fechaAtencion,
                       String profesional, String estado) {
        setCodigo(codigo);
        setPaciente(paciente);
        setFechaAtencion(fechaAtencion);
        setProfesional(profesional);
        setEstado(estado);
    }

    public String getCodigo() {
        return codigo;
    }

    /** @param codigo identificador con el formato ODO- y cuatro dígitos. */
    public void setCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de atención no puede estar vacío.");
        }
        String normalizado = codigo.trim().toUpperCase(Locale.ROOT);
        if (!normalizado.matches(PATRON_CODIGO)) {
            throw new IllegalArgumentException("El código debe tener el formato ODO-1024 (ODO- y cuatro dígitos).");
        }
        this.codigo = normalizado;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    /** @param paciente paciente al que pertenece la atención; no puede ser nulo. */
    public void setPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new IllegalArgumentException("Debes seleccionar el paciente de la atención.");
        }
        this.paciente = paciente;
    }

    public LocalDate getFechaAtencion() {
        return fechaAtencion;
    }

    /** @param fechaAtencion fecha de la atención; no puede ser nula. */
    public void setFechaAtencion(LocalDate fechaAtencion) {
        if (fechaAtencion == null) {
            throw new IllegalArgumentException("Debes seleccionar la fecha de la atención.");
        }
        this.fechaAtencion = fechaAtencion;
    }

    public String getProfesional() {
        return profesional;
    }

    /** @param profesional nombre del profesional tratante; no puede ser nulo ni vacío. */
    public void setProfesional(String profesional) {
        if (profesional == null || profesional.isBlank()) {
            throw new IllegalArgumentException("El profesional tratante no puede estar vacío.");
        }
        this.profesional = profesional.trim();
    }

    public String getEstado() {
        return estado;
    }

    /** @param estado uno de los valores de {@link #ESTADOS}. */
    public void setEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException("Debes seleccionar el estado de la atención.");
        }
        String normalizado = estado.trim();
        if (!ESTADOS.contains(normalizado)) {
            throw new IllegalArgumentException("El estado debe ser: " + String.join(", ", ESTADOS) + ".");
        }
        this.estado = normalizado;
    }

    /** @return true si la atención está cerrada y, por lo tanto, no ocupa cupo. */
    public boolean estaCerrada() {
        return ESTADO_CERRADA.equals(estado);
    }

    /** @return nombre del tipo de atención: "Limpieza / Profilaxis" o "Endodoncia / Restauración". */
    public abstract String getTipoAtencion();

    /**
     * Calcula la parte del costo que depende solo del tipo de atención.
     * Es {@code protected} porque es un detalle interno del cálculo.
     */
    protected abstract double calcularCostoBase();

    /**
     * Costo estimado de la atención: costo base del tipo más el recargo clínico.
     * El recargo lo entrega {@link #calcularRecargoClinico()} de la interfaz
     * {@link Arancelable}, implementada por cada subclase.
     *
     * @return costo estimado en pesos.
     */
    public double calcularCostoEstimado() {
        return calcularCostoBase() + calcularRecargoClinico();
    }
}
