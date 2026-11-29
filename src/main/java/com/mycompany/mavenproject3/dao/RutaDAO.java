/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Ruta;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class RutaDAO {

    public List<Ruta> listarTodas() throws SQLException {
        List<Ruta> lista = new ArrayList<>();
        String sql = "SELECT idruta, nombreruta, terminalorigen, terminaldestino, "
                   + "distancia_km, duracion_estimada::text AS duracion_texto, estado "
                   + "FROM ruta ORDER BY nombreruta";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Ruta r = new Ruta();
                r.setIdRuta(rs.getInt("idruta"));
                r.setNombreRuta(rs.getString("nombreruta"));
                r.setTerminalOrigen(rs.getInt("terminalorigen"));
                r.setTerminalDestino(rs.getInt("terminaldestino"));
                r.setDistanciaKm(rs.getBigDecimal("distancia_km"));
                r.setDuracionEstimada(parsearDuracionTexto(rs.getString("duracion_texto")));
                r.setEstado(rs.getString("estado"));
                lista.add(r);
            }
        }
        return lista;
    }

    public boolean insertar(Ruta ruta) throws SQLException {
        String sql = "INSERT INTO ruta (nombreruta, terminalorigen, terminaldestino, "
                   + "distancia_km, duracion_estimada, estado) "
                   + "VALUES (?, ?, ?, ?, ?::interval, ?) RETURNING idruta";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ruta.getNombreRuta());
            ps.setInt(2, ruta.getTerminalOrigen());
            ps.setInt(3, ruta.getTerminalDestino());
            ps.setBigDecimal(4, ruta.getDistanciaKm());

            String intervalo = ruta.getDuracionEstimada() != null
                    ? ruta.getDuracionEstimada().toString()
                    : "00:00:00";
            ps.setString(5, intervalo);

            ps.setString(6, ruta.getEstado() != null && !ruta.getEstado().isBlank()
                    ? ruta.getEstado() : "Activa");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ruta.setIdRuta(rs.getInt(1));
                    return true;
                }
                return false;
            }
        }
    }

    public boolean actualizarEstado(int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE ruta SET estado = ? WHERE idruta = ?";
        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    private LocalTime parsearDuracionTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.trim();
        if (limpio.matches("\\d{1,2}:\\d{2}(:\\d{2})?")) {
            if (limpio.length() == 4 || limpio.length() == 5) {
                limpio = (limpio.length() == 4 ? "0" + limpio : limpio) + ":00";
            } else if (limpio.length() == 7) {
                limpio = "0" + limpio;
            }
            return LocalTime.parse(limpio);
        }
        return null;
    }
}