package cl.duoc.sonrisaintegral.dao;

import cl.duoc.sonrisaintegral.conexion.ConexionBD;
import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.EndodonciaRestauracion;
import cl.duoc.sonrisaintegral.model.LimpiezaProfilaxis;
import cl.duoc.sonrisaintegral.model.Paciente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación de {@link AtencionDAO} sobre MySQL mediante JDBC.
 * <p>
 * La tabla {@code atencion} guarda toda la jerarquía en una sola tabla
 * (<i>single table inheritance</i>): las columnas comunes están siempre, y las
 * columnas propias de Limpieza o de Endodoncia quedan en {@code NULL} cuando no
 * corresponden. La columna {@code id_tipo} es el discriminador que permite saber
 * qué subclase crear al leer.
 */
public class AtencionJdbcDAO implements AtencionDAO {

    // Identificadores del catálogo tipo_atencion (datos iniciales del script).
    private static final int TIPO_LIMPIEZA = 1;
    private static final int TIPO_ENDODONCIA = 2;

    // Identificador del estado "Cerrada" en el catálogo estado_atencion.
    private static final int ID_ESTADO_CERRADA = 4;

    // Reglas de capacidad de la ficha del proyecto.
    private static final int MAX_ATENCIONES_POR_PACIENTE = 4;
    private static final int MAX_LIMPIEZAS_NO_CERRADAS = 12;
    private static final int MAX_ENDODONCIAS_NO_CERRADAS = 8;

    private static final String SQL_SELECT =
            "SELECT a.codigo, a.fecha_atencion, a.profesional, a.id_tipo, a.id_estado, "
            + "a.cuadrantes, a.aplica_fluor, a.conductos, a.radiografia_periapical, "
            + "p.rut, p.nombre_completo, p.telefono "
            + "FROM atencion a JOIN paciente p ON p.rut = a.rut_paciente "
            + "ORDER BY a.codigo";

    private static final String SQL_SELECT_PACIENTES =
            "SELECT rut, nombre_completo, telefono FROM paciente ORDER BY nombre_completo";

    private static final String SQL_INSERT_PACIENTE =
            "INSERT INTO paciente (rut, nombre_completo, telefono) VALUES (?, ?, ?)";

    private static final String SQL_INSERT =
            "INSERT INTO atencion (codigo, rut_paciente, id_tipo, fecha_atencion, profesional, "
            + "id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE atencion SET codigo = ?, rut_paciente = ?, id_tipo = ?, fecha_atencion = ?, "
            + "profesional = ?, id_estado = ?, cuadrantes = ?, aplica_fluor = ?, conductos = ?, "
            + "radiografia_periapical = ? WHERE codigo = ?";

    private static final String SQL_DELETE =
            "DELETE FROM atencion WHERE codigo = ?";

    private static final String SQL_CONTAR_PACIENTE =
            "SELECT COUNT(*) FROM atencion WHERE rut_paciente = ?";

    private static final String SQL_CONTAR_TIPO_NO_CERRADAS =
            "SELECT COUNT(*) FROM atencion WHERE id_tipo = ? AND id_estado <> ?";

    @Override
    public List<Atencion> obtenerTodas() throws PersistenciaException {
        List<Atencion> atenciones = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                atenciones.add(crearAtencion(rs));
            }
            return atenciones;
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible leer las atenciones.", e);
        }
    }

    @Override
    public List<Paciente> obtenerPacientes() throws PersistenciaException {
        List<Paciente> pacientes = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_SELECT_PACIENTES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pacientes.add(new Paciente(
                        rs.getString("rut"),
                        rs.getString("nombre_completo"),
                        rs.getString("telefono")));
            }
            return pacientes;
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible leer los pacientes.", e);
        }
    }

    @Override
    public void insertarPaciente(Paciente paciente) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_INSERT_PACIENTE)) {
            ps.setString(1, paciente.getRut());
            ps.setString(2, paciente.getNombreCompleto());
            ps.setString(3, paciente.getTelefono());
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new PersistenciaException("Ya existe un paciente con el RUT "
                    + paciente.getRut() + ".", e);
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar el paciente.", e);
        }
    }

    @Override
    public void insertar(Atencion atencion) throws PersistenciaException {        try (Connection conexion = ConexionBD.getConnection()) {
            validarCapacidad(conexion, atencion, false);
            try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERT)) {
                asignarParametros(ps, atencion);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar la atención. "
                    + "Verifica que el código no esté repetido y que el paciente exista.", e);
        }
    }

    @Override
    public void actualizar(Atencion atencion) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection()) {
            validarCapacidad(conexion, atencion, true);
            try (PreparedStatement ps = conexion.prepareStatement(SQL_UPDATE)) {
                asignarParametros(ps, atencion);
                ps.setString(11, atencion.getCodigo());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar la atención.", e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_DELETE)) {
            ps.setString(1, codigo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar la atención.", e);
        }
    }

    // ------------------------------------------------------------- apoyo

    /**
     * Crea un LimpiezaProfilaxis o un EndodonciaRestauracion a partir de la fila
     * actual, según el discriminador id_tipo. También reconstruye el Paciente
     * asociado con los datos obtenidos del JOIN.
     */
    private Atencion crearAtencion(ResultSet rs) throws SQLException {
        Paciente paciente = new Paciente(
                rs.getString("rut"),
                rs.getString("nombre_completo"),
                rs.getString("telefono"));

        String estado = obtenerEstado(rs.getInt("id_estado"));

        if (rs.getInt("id_tipo") == TIPO_LIMPIEZA) {
            return new LimpiezaProfilaxis(
                    rs.getString("codigo"),
                    paciente,
                    rs.getDate("fecha_atencion").toLocalDate(),
                    rs.getString("profesional"),
                    estado,
                    rs.getInt("cuadrantes"),
                    rs.getBoolean("aplica_fluor"));
        }
        return new EndodonciaRestauracion(
                rs.getString("codigo"),
                paciente,
                rs.getDate("fecha_atencion").toLocalDate(),
                rs.getString("profesional"),
                estado,
                rs.getInt("conductos"),
                rs.getBoolean("radiografia_periapical"));
    }

    /**
     * Asigna los parámetros 1 a 10, comunes a INSERT y UPDATE.
     * Las columnas de la otra subclase se envían como NULL explícito.
     */
    private void asignarParametros(PreparedStatement ps, Atencion atencion) throws SQLException {
        ps.setString(1, atencion.getCodigo());
        ps.setString(2, atencion.getPaciente().getRut());
        ps.setDate(4, java.sql.Date.valueOf(atencion.getFechaAtencion()));
        ps.setString(5, atencion.getProfesional());
        ps.setInt(6, obtenerIdEstado(atencion.getEstado()));

        if (atencion instanceof LimpiezaProfilaxis limpieza) {
            ps.setInt(3, TIPO_LIMPIEZA);
            ps.setInt(7, limpieza.getCantidadCuadrantes());
            ps.setBoolean(8, limpieza.isAplicaFluor());
            ps.setNull(9, Types.INTEGER);
            ps.setNull(10, Types.BOOLEAN);
        } else {
            EndodonciaRestauracion endodoncia = (EndodonciaRestauracion) atencion;
            ps.setInt(3, TIPO_ENDODONCIA);
            ps.setNull(7, Types.INTEGER);
            ps.setNull(8, Types.BOOLEAN);
            ps.setInt(9, endodoncia.getCantidadConductos());
            ps.setBoolean(10, endodoncia.isRequiereRadiografia());
        }
    }

    /**
     * Convierte el id del catálogo estado_atencion en el texto que usa el modelo.
     * Los ids 1 a 4 coinciden con el orden de {@link Atencion#ESTADOS}.
     */
    private String obtenerEstado(int idEstado) throws SQLException {
        if (idEstado >= 1 && idEstado <= Atencion.ESTADOS.size()) {
            return Atencion.ESTADOS.get(idEstado - 1);
        }
        throw new SQLException("Estado de atención desconocido: " + idEstado);
    }

    /**
     * Convierte el estado del modelo en el id del catálogo estado_atencion.
     */
    private int obtenerIdEstado(String estado) throws SQLException {
        int indice = Atencion.ESTADOS.indexOf(estado);
        if (indice < 0) {
            throw new SQLException("Estado de atención desconocido: " + estado);
        }
        return indice + 1;
    }

    /**
     * Valida las reglas de capacidad antes de guardar:
     * <ul>
     *   <li>máximo 4 atenciones por paciente;</li>
     *   <li>máximo 12 limpiezas y 8 endodoncias no cerradas en total.</li>
     * </ul>
     * En una actualización se excluye la propia atención del conteo para no
     * contarla dos veces.
     */
    private void validarCapacidad(Connection conexion, Atencion atencion, boolean actualizando)
            throws SQLException, PersistenciaException {
        String sqlPaciente = SQL_CONTAR_PACIENTE + (actualizando ? " AND codigo <> ?" : "");
        int atencionesDelPaciente = actualizando
                ? contar(conexion, sqlPaciente, atencion.getPaciente().getRut(), atencion.getCodigo())
                : contar(conexion, sqlPaciente, atencion.getPaciente().getRut());

        if (atencionesDelPaciente >= MAX_ATENCIONES_POR_PACIENTE) {
            throw new PersistenciaException("El paciente " + atencion.getPaciente().getNombreCompleto()
                    + " ya tiene " + MAX_ATENCIONES_POR_PACIENTE + " atenciones registradas (máximo permitido).");
        }

        // Las atenciones cerradas no consumen cupo del tipo.
        if (atencion.estaCerrada()) {
            return;
        }

        int idTipo;
        int maximo;
        if (atencion instanceof LimpiezaProfilaxis) {
            idTipo = TIPO_LIMPIEZA;
            maximo = MAX_LIMPIEZAS_NO_CERRADAS;
        } else if (atencion instanceof EndodonciaRestauracion) {
            idTipo = TIPO_ENDODONCIA;
            maximo = MAX_ENDODONCIAS_NO_CERRADAS;
        } else {
            throw new PersistenciaException("El tipo de atención no está reconocido.");
        }

        String sqlTipo = SQL_CONTAR_TIPO_NO_CERRADAS + (actualizando ? " AND codigo <> ?" : "");
        int abiertasDelTipo = actualizando
                ? contar(conexion, sqlTipo, idTipo, ID_ESTADO_CERRADA, atencion.getCodigo())
                : contar(conexion, sqlTipo, idTipo, ID_ESTADO_CERRADA);

        if (abiertasDelTipo >= maximo) {
            throw new PersistenciaException("Ya existen " + maximo + " atenciones de "
                    + atencion.getTipoAtencion() + " no cerradas (máximo permitido). "
                    + "Cierra una atención para liberar cupo.");
        }
    }

    /** Ejecuta un SELECT COUNT(*) con la cantidad de parámetros indicada. */
    private int contar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
