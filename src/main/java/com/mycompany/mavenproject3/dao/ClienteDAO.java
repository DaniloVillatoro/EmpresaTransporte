/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Cliente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO {

    public List<Cliente> listarTodos() throws SQLException {
        List<Cliente> lista = new ArrayList<>();
        String sql = "SELECT idcliente, nombre, apellido, identidad, telefono, correo, direccion, fecharegistro, estado "
                   + "FROM cliente ORDER BY nombre, apellido";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Cliente c = new Cliente();
                c.setIdCliente(rs.getInt("idcliente"));
                c.setNombre(rs.getString("nombre"));
                c.setApellido(rs.getString("apellido"));
                c.setIdentidad(rs.getString("identidad"));
                c.setTelefono(rs.getString("telefono"));
                c.setCorreo(rs.getString("correo"));
                c.setDireccion(rs.getString("direccion"));

                Timestamp ts = rs.getTimestamp("fecharegistro");
                c.setFechaRegistro(ts != null ? ts.toLocalDateTime() : null);

                c.setEstado(rs.getString("estado"));
                lista.add(c);
            }
        }
        return lista;
    }

    public boolean insertar(Cliente cliente) throws SQLException {
        String sql = "INSERT INTO cliente (nombre, apellido, identidad, telefono, correo, direccion, fecharegistro, estado) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING idcliente";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, cliente.getNombre());
            ps.setString(2, cliente.getApellido());
            ps.setString(3, cliente.getIdentidad());
            ps.setString(4, cliente.getTelefono());
            ps.setString(5, cliente.getCorreo());
            ps.setString(6, cliente.getDireccion());

            if (cliente.getFechaRegistro() != null) {
                ps.setTimestamp(7, Timestamp.valueOf(cliente.getFechaRegistro()));
            } else {
                ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            }

            ps.setString(8, cliente.getEstado() != null && !cliente.getEstado().isBlank()
                    ? cliente.getEstado() : "Activo");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cliente.setIdCliente(rs.getInt(1));
                    return true;
                }
                return false;
            }
        }
    }

    public boolean actualizarEstado(int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE cliente SET estado = ? WHERE idcliente = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }
}