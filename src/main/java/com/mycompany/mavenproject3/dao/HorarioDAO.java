/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Horario;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

public class HorarioDAO {

    public List<Horario> listarTodos() throws SQLException {
        List<Horario> lista = new ArrayList<>();
        String sql = "SELECT idhorario, idruta, idbus, idconductor, "
                   + "fechasalida, horasalida, fechallegada, horallegada, estado "
                   + "FROM horario ORDER BY fechasalida DESC, horasalida DESC";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Horario h = new Horario();
                h.setIdHorario(rs.getInt("idhorario"));
                h.setIdRuta(rs.getInt("idruta"));
                h.setIdBus(rs.getInt("idbus"));
                h.setIdConductor(rs.getInt("idconductor"));

                Date fSalida = rs.getDate("fechasalida");
                h.setFechaSalida(fSalida != null ? fSalida.toLocalDate() : null);

                Time hSalida = rs.getTime("horasalida");
                h.setHoraSalida(hSalida != null ? hSalida.toLocalTime() : null);

                Date fLlegada = rs.getDate("fechallegada");
                h.setFechaLlegada(fLlegada != null ? fLlegada.toLocalDate() : null);

                Time hLlegada = rs.getTime("horallegada");
                h.setHoraLlegada(hLlegada != null ? hLlegada.toLocalTime() : null);

                h.setEstado(rs.getString("estado"));
                lista.add(h);
            }
        }
        return lista;
    }

    public boolean insertar(Horario horario) throws SQLException {
        String sql = "INSERT INTO horario (idruta, idbus, idconductor, "
                   + "fechasalida, horasalida, fechallegada, horallegada, estado) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING idhorario";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, horario.getIdRuta());
            ps.setInt(2, horario.getIdBus());
            ps.setInt(3, horario.getIdConductor());
            ps.setDate(4, Date.valueOf(horario.getFechaSalida()));
            ps.setTime(5, Time.valueOf(horario.getHoraSalida()));
            ps.setDate(6, Date.valueOf(horario.getFechaLlegada()));
            ps.setTime(7, Time.valueOf(horario.getHoraLlegada()));
            ps.setString(8, horario.getEstado() != null && !horario.getEstado().isBlank()
                    ? horario.getEstado() : "Programado");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    horario.setIdHorario(rs.getInt(1));
                    return true;
                }
                return false;
            }
        }
    }

    public boolean actualizarEstado(int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE horario SET estado = ? WHERE idhorario = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int insertarConDisponibilidad(Horario h) throws SQLException {
        String sqlH = "INSERT INTO horario (idruta, idbus, idconductor, "
                    + "fechasalida, horasalida, fechallegada, horallegada, estado) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING idhorario";

        String sqlD = "INSERT INTO disponibilidad_asiento (idhorario, idasiento, estado, fechaactualizacion) "
            + "SELECT ?, idasiento, 'Disponible', CURRENT_TIMESTAMP "
            + "FROM asiento WHERE idbus = ? AND estado = 'Disponible'";

        try (Connection conn = ConexionBD.obtenerConexion()) {
            conn.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = conn.prepareStatement(sqlH)) {
                    ps.setInt(1, h.getIdRuta());
                    ps.setInt(2, h.getIdBus());
                    ps.setInt(3, h.getIdConductor());
                    ps.setDate(4, Date.valueOf(h.getFechaSalida()));
                    ps.setTime(5, Time.valueOf(h.getHoraSalida()));
                    ps.setDate(6, Date.valueOf(h.getFechaLlegada()));
                    ps.setTime(7, Time.valueOf(h.getHoraLlegada()));
                    ps.setString(8, h.getEstado() != null && !h.getEstado().isBlank()
                            ? h.getEstado() : "Programado");

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("No se obtuvo el idhorario generado.");
                        }
                        id = rs.getInt(1);
                    }
                }

                try (PreparedStatement pd = conn.prepareStatement(sqlD)) {
                    pd.setInt(1, id);
                    pd.setInt(2, h.getIdBus());
                    pd.executeUpdate();
                }

                conn.commit();
                h.setIdHorario(id);
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}