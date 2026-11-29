/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Mantenimiento;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MantenimientoDAO {

    public List<Mantenimiento> listarTodos() throws SQLException {
        List<Mantenimiento> lista = new ArrayList<>();
        String sql = "SELECT idmantenimiento, idbus, idempleado, fecha, tipo, descripcion, "
                   + "kilometraje, costo, estado FROM mantenimiento ORDER BY fecha DESC, idmantenimiento DESC";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Mantenimiento m = new Mantenimiento();
                m.setIdMantenimiento(rs.getInt("idmantenimiento"));
                m.setIdBus(rs.getInt("idbus"));

                int idEmp = rs.getInt("idempleado");
                m.setIdEmpleado(rs.wasNull() ? null : idEmp);

                Date fecha = rs.getDate("fecha");
                m.setFecha(fecha != null ? fecha.toLocalDate() : null);

                m.setTipo(rs.getString("tipo"));
                m.setDescripcion(rs.getString("descripcion"));

                int km = rs.getInt("kilometraje");
                m.setKilometraje(rs.wasNull() ? null : km);

                m.setCosto(rs.getBigDecimal("costo"));
                m.setEstado(rs.getString("estado"));
                lista.add(m);
            }
        }
        return lista;
    }

    public boolean insertar(Mantenimiento m) throws SQLException {
        String sql = "INSERT INTO mantenimiento (idbus, idempleado, fecha, tipo, descripcion, "
                   + "kilometraje, costo, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING idmantenimiento";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, m.getIdBus());

            if (m.getIdEmpleado() != null) {
                ps.setInt(2, m.getIdEmpleado());
            } else {
                ps.setNull(2, Types.INTEGER);
            }

            ps.setDate(3, Date.valueOf(m.getFecha()));
            ps.setString(4, m.getTipo());
            ps.setString(5, m.getDescripcion());

            if (m.getKilometraje() != null) {
                ps.setInt(6, m.getKilometraje());
            } else {
                ps.setNull(6, Types.INTEGER);
            }

            ps.setBigDecimal(7, m.getCosto() != null ? m.getCosto() : BigDecimal.ZERO);
            ps.setString(8, m.getEstado() != null && !m.getEstado().isBlank()
                    ? m.getEstado() : "Pendiente");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    m.setIdMantenimiento(rs.getInt(1));
                    return true;
                }
                return false;
            }
        }
    }

    public boolean cambiarEstado(int idMantenimiento, String nuevoEstado) throws SQLException {
        try (Connection conn = ConexionBD.obtenerConexion()) {
            conn.setAutoCommit(false);
            try {
                int filas;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE mantenimiento SET estado = ? WHERE idmantenimiento = ?")) {
                    ps.setString(1, nuevoEstado);
                    ps.setInt(2, idMantenimiento);
                    filas = ps.executeUpdate();
                }

                String estadoBus = "En proceso".equals(nuevoEstado) ? "Mantenimiento"
                                 : "Finalizado".equals(nuevoEstado) ? "Disponible" : null;

                if (estadoBus != null) {
                    try (PreparedStatement pb = conn.prepareStatement(
                            "UPDATE bus SET estado = ? WHERE idbus = "
                            + "(SELECT idbus FROM mantenimiento WHERE idmantenimiento = ?)")) {
                        pb.setString(1, estadoBus);
                        pb.setInt(2, idMantenimiento);
                        pb.executeUpdate();
                    }
                }

                conn.commit();
                return filas > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}