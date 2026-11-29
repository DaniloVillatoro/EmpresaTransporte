/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuditoriaDAO {

    public List listarRecientes(int limite) throws SQLException {
        List lista = new ArrayList<>();
        String sql = "SELECT idauditoria, tablaafectada, idregistro, accion, valoranterior, "
                   + "valornuevo, usuario, fechacambio, equipo, aplicacion "
                   + "FROM auditoria ORDER BY idauditoria DESC LIMIT ?";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limite > 0 ? limite : 100);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tabla = rs.getString("tablaafectada");
                    Timestamp ts = rs.getTimestamp("fechacambio");
                    String fechaStr = ts != null ? ts.toLocalDateTime().toString() : "";

                    Map<String, Object> fila = new HashMap<>();
                    fila.put("idAuditoria", rs.getLong("idauditoria"));
                    fila.put("idRegistro", rs.getLong("idregistro"));
                    fila.put("tablaAfectada", tabla);
                    fila.put("tabla", tabla);
                    fila.put("tabla_afectada", tabla);
                    fila.put("accion", rs.getString("accion"));
                    fila.put("valorAnterior", rs.getString("valoranterior"));
                    fila.put("valorNuevo", rs.getString("valornuevo"));
                    fila.put("usuario", rs.getString("usuario"));
                    fila.put("fechaCambio", fechaStr);
                    fila.put("fecha", fechaStr);
                    fila.put("equipo", rs.getString("equipo"));
                    fila.put("aplicacion", rs.getString("aplicacion"));
                    lista.add(fila);
                }
            }
        }
        return lista;
    }

    public boolean registrar(String tablaAfectada, long idRegistro, String accion,
                             String valorAnterior, String valorNuevo, String usuario,
                             String equipo, String aplicacion) throws SQLException {
        String sql = "INSERT INTO auditoria (tablaafectada, idregistro, accion, valoranterior, "
                   + "valornuevo, usuario, fechacambio, equipo, aplicacion) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tablaAfectada);
            ps.setLong(2, idRegistro);
            ps.setString(3, accion);
            ps.setString(4, valorAnterior);
            ps.setString(5, valorNuevo);
            ps.setString(6, usuario);
            ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(8, equipo);
            ps.setString(9, aplicacion);

            return ps.executeUpdate() > 0;
        }
    }
}