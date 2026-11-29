package cl.duoc.viviendas.dao;

import cl.duoc.viviendas.conexion.ConexionBD;
import cl.duoc.viviendas.model.Casa;
import cl.duoc.viviendas.model.Departamento;
import cl.duoc.viviendas.model.Vivienda;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;


public class ViviendaDAOOracle implements ViviendaDAO {

    private static final int ID_TIPO_DEPARTAMENTO = 1;
    private static final int ID_TIPO_CASA = 2;

    @Override
    public List<Vivienda> obtenerTodos() throws PersistenciaException {
        String sql = "SELECT id, id_tipo, codigo, superficie, habitaciones, "
                + "piso, gasto_comun_al_dia, estacionamiento, patio "
                + "FROM vivienda ORDER BY id";

        List<Vivienda> viviendas = new ArrayList<>();

        try (Connection conn = ConexionBD.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    int id = rs.getInt("id");
                    int idTipo = rs.getInt("id_tipo");
                    String codigo = rs.getString("codigo");
                    double superficie = rs.getDouble("superficie");
                    int habitaciones = rs.getInt("habitaciones");

                    Vivienda vivienda;
                    if (idTipo == ID_TIPO_DEPARTAMENTO) {
                        int piso = rs.getInt("piso");
                        boolean gastoComunAlDia = rs.getInt("gasto_comun_al_dia") == 1;
                        boolean estacionamiento = rs.getInt("estacionamiento") == 1;
                        vivienda = new Departamento(
                                codigo, superficie, habitaciones,
                                piso, gastoComunAlDia, estacionamiento
                        );
                    } else if (idTipo == ID_TIPO_CASA) {
                        boolean patio = rs.getInt("patio") == 1;
                        vivienda = new Casa(codigo, superficie, habitaciones, patio);
                    } else {
                        throw new PersistenciaException("Tipo de vivienda no valida: " + idTipo);
                    }

                    vivienda.setId(id);
                    viviendas.add(vivienda);
                }
            } catch (SQLException e) {
                throw new PersistenciaException("No fue posible consultar la vivienda", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible conectarse a la base de datos.", e);
        }

        return viviendas;
    }

    @Override
    public void insertar(Vivienda vivienda) throws PersistenciaException {
        if (vivienda == null) {
            throw new PersistenciaException("No se puede registrar una vivienda vacia.");
        }

        String sql = "INSERT INTO vivienda (id_tipo, codigo, superficie, habitaciones, "
                + "piso, gasto_comun_al_dia, estacionamiento, patio) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConexionBD.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql, new String[]{"id"})) {
                cargarParametrosVivienda(ps, vivienda);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        vivienda.setId(keys.getInt(1));
                    }
                }
            } catch (SQLException e) {
                throw new PersistenciaException("No fue posible registrar la vivienda.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible conectarse a la base de datos.", e);
        }
    }

    @Override
    public void actualizar(Vivienda vivienda) throws PersistenciaException {
        if (vivienda == null || vivienda.getId() <= 0) {
            throw new PersistenciaException("La vivienda a actualizar no tiene un identificador válido.");
        }

        String sql = "UPDATE vivienda SET id_tipo = ?, codigo = ?, superficie = ?, habitaciones = ?, "
                + "piso = ?, gasto_comun_al_dia = ?, estacionamiento = ?, patio = ? "
                + "WHERE id = ?";

        try (Connection conn = ConexionBD.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                cargarParametrosVivienda(ps, vivienda);
                ps.setInt(9, vivienda.getId());

                int filasAfectadas = ps.executeUpdate();
                if (filasAfectadas == 0) {
                    throw new PersistenciaException("No se encontró la vivienda con ID " + vivienda.getId() + " para actualizar.");
                }
            } catch (SQLException e) {
                throw new PersistenciaException("No fue posible actualizar la vivienda.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible conectarse a la base de datos.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        if (id <= 0) {
            throw new PersistenciaException("El identificador de la vivienda no es válido.");
        }

        String sql = "DELETE FROM vivienda WHERE id = ?";

        try (Connection conn = ConexionBD.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);

                int filasAfectadas = ps.executeUpdate();
                if (filasAfectadas == 0) {
                    throw new PersistenciaException("No se encontró la vivienda con ID " + id + " para eliminar.");
                }
            } catch (SQLException e) {
                throw new PersistenciaException("No fue posible eliminar la vivienda.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible conectarse a la base de datos.", e);
        }
    }

    private void cargarParametrosVivienda(PreparedStatement ps, Vivienda vivienda)
            throws SQLException, PersistenciaException {
        if (vivienda instanceof Departamento depto) {
            ps.setInt(1, ID_TIPO_DEPARTAMENTO);
            ps.setString(2, depto.getCodigo());
            ps.setDouble(3, depto.getSuperficie());
            ps.setInt(4, depto.getHabitaciones());
            ps.setInt(5, depto.getPiso());
            ps.setInt(6, depto.isGastoComunAlDia() ? 1 : 0);
            ps.setInt(7, depto.isEstacionamiento() ? 1 : 0);
            ps.setNull(8, Types.INTEGER);
        } else if (vivienda instanceof Casa casa) {
            ps.setInt(1, ID_TIPO_CASA);
            ps.setString(2, casa.getCodigo());
            ps.setDouble(3, casa.getSuperficie());
            ps.setInt(4, casa.getHabitaciones());
            ps.setNull(5, Types.INTEGER);
            ps.setNull(6, Types.INTEGER);
            ps.setNull(7, Types.INTEGER);
            ps.setInt(8, casa.isPatio() ? 1 : 0);
        } else {
            throw new PersistenciaException("Tipo de vivienda no soportado: " + vivienda.getClass().getSimpleName());
        }
    }
}