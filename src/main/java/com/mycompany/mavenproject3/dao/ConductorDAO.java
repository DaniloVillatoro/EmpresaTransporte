/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Conductor;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConductorDAO {

    public boolean insertar(Conductor conductor) throws SQLException {
        String sql = "INSERT INTO conductor (nombre, apellido, identidad, telefono, direccion, "
                   + "licencia, fechavencimientolicencia, fechacontratacion, estado) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING idconductor";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, conductor.getNombre());
            ps.setString(2, conductor.getApellido());
            ps.setString(3, conductor.getIdentidad());
            ps.setString(4, conductor.getTelefono());
            ps.setString(5, conductor.getDireccion());
            ps.setString(6, conductor.getLicencia());
            ps.setDate(7, conductor.getFechaVencimientoLicencia() != null
                    ? Date.valueOf(conductor.getFechaVencimientoLicencia()) : null);
            ps.setDate(8, conductor.getFechaContratacion() != null
                    ? Date.valueOf(conductor.getFechaContratacion()) : null);
            ps.setString(9, conductor.getEstado() != null && !conductor.getEstado().isBlank()
                    ? conductor.getEstado() : "Activo");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    conductor.setIdConductor(rs.getInt(1));
                    return true;
                }
                return false;
            }
        }
    }

    public List<Conductor> listarTodos() throws SQLException {
        List<Conductor> lista = new ArrayList<>();
        String sql = "SELECT idconductor, nombre, apellido, identidad, telefono, direccion, "
                   + "licencia, fechavencimientolicencia, fechacontratacion, estado "
                   + "FROM conductor ORDER BY nombre, apellido";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Conductor c = new Conductor();
                c.setIdConductor(rs.getInt("idconductor"));
                c.setNombre(rs.getString("nombre"));
                c.setApellido(rs.getString("apellido"));
                c.setIdentidad(rs.getString("identidad"));
                c.setTelefono(rs.getString("telefono"));
                c.setDireccion(rs.getString("direccion"));
                c.setLicencia(rs.getString("licencia"));

                Date vence = rs.getDate("fechavencimientolicencia");
                if (vence != null) {
                    c.setFechaVencimientoLicencia(vence.toLocalDate());
                }

                Date contratado = rs.getDate("fechacontratacion");
                if (contratado != null) {
                    c.setFechaContratacion(contratado.toLocalDate());
                }

                c.setEstado(rs.getString("estado"));
                lista.add(c);
            }
        }
        return lista;
    }

    public Conductor buscarPorId(int idConductor) throws SQLException {
        String sql = "SELECT idconductor, nombre, apellido, identidad, telefono, direccion, "
                   + "licencia, fechavencimientolicencia, fechacontratacion, estado "
                   + "FROM conductor WHERE idconductor = ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idConductor);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Conductor c = new Conductor();
                    c.setIdConductor(rs.getInt("idconductor"));
                    c.setNombre(rs.getString("nombre"));
                    c.setApellido(rs.getString("apellido"));
                    c.setIdentidad(rs.getString("identidad"));
                    c.setTelefono(rs.getString("telefono"));
                    c.setDireccion(rs.getString("direccion"));
                    c.setLicencia(rs.getString("licencia"));

                    Date vence = rs.getDate("fechavencimientolicencia");
                    if (vence != null) {
                        c.setFechaVencimientoLicencia(vence.toLocalDate());
                    }

                    Date contratado = rs.getDate("fechacontratacion");
                    if (contratado != null) {
                        c.setFechaContratacion(contratado.toLocalDate());
                    }

                    c.setEstado(rs.getString("estado"));
                    return c;
                }
            }
        }
        return null;
    }

    public boolean actualizar(Conductor conductor) throws SQLException {
        String sql = "UPDATE conductor SET nombre = ?, apellido = ?, identidad = ?, telefono = ?, "
                   + "direccion = ?, licencia = ?, fechavencimientolicencia = ?, "
                   + "fechacontratacion = ?, estado = ? WHERE idconductor = ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, conductor.getNombre());
            ps.setString(2, conductor.getApellido());
            ps.setString(3, conductor.getIdentidad());
            ps.setString(4, conductor.getTelefono());
            ps.setString(5, conductor.getDireccion());
            ps.setString(6, conductor.getLicencia());
            ps.setDate(7, conductor.getFechaVencimientoLicencia() != null
                    ? Date.valueOf(conductor.getFechaVencimientoLicencia()) : null);
            ps.setDate(8, conductor.getFechaContratacion() != null
                    ? Date.valueOf(conductor.getFechaContratacion()) : null);
            ps.setString(9, conductor.getEstado());
            ps.setInt(10, conductor.getIdConductor());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarEstado(int idConductor, String estado) throws SQLException {
        String sql = "UPDATE conductor SET estado = ? WHERE idconductor = ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, estado);
            ps.setInt(2, idConductor);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminar(int idConductor) throws SQLException {
        String sql = "DELETE FROM conductor WHERE idconductor = ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idConductor);
            return ps.executeUpdate() > 0;
        }
    }
}