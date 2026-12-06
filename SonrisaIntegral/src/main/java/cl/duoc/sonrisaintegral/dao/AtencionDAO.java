package cl.duoc.sonrisaintegral.dao;

import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.Paciente;

import java.util.List;

/**
 * Operaciones de almacenamiento de las atenciones odontológicas.
 * <p>
 * La interfaz trabaja siempre con la superclase {@link Atencion}. Un solo método
 * {@code insertar} sirve para Limpieza / Profilaxis y para Endodoncia / Restauración.
 * También entrega la lista de pacientes, que es la entidad relacionada con cada
 * atención. Si una operación no puede completarse, debe lanzar
 * {@link PersistenciaException} con un mensaje que indique qué ocurrió; la
 * ventana lo muestra al usuario.
 */
public interface AtencionDAO {

    /**
     * @return todas las atenciones almacenadas, cada una como su subclase
     *         correspondiente, con el paciente asociado y todos sus datos.
     */
    List<Atencion> obtenerTodas() throws PersistenciaException;

    /**
     * @return todos los pacientes registrados, ordenados por nombre. Se usan
     *         para llenar el ComboBox del formulario.
     */
    List<Paciente> obtenerPacientes() throws PersistenciaException;

    /**
     * Guarda un paciente nuevo. El RUT no puede repetirse y el teléfono debe
     * tener 9 dígitos.
     */
    void insertarPaciente(Paciente paciente) throws PersistenciaException;

    /**
     * Guarda una atención nueva. Antes de insertar valida las reglas de capacidad:
     * máximo 4 atenciones por paciente y máximo 12 limpiezas o 8 endodoncias
     * no cerradas.
     */
    void insertar(Atencion atencion) throws PersistenciaException;

    /**
     * Modifica todos los datos de la atención que tiene el mismo código.
     * Vuelve a validar las reglas de capacidad.
     */
    void actualizar(Atencion atencion) throws PersistenciaException;

    /**
     * Elimina la atención con el código indicado.
     */
    void eliminar(String codigo) throws PersistenciaException;
}
