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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportesDAO {

    public Map<String, Object> obtenerResumenGeneral(String fechaInicio, String fechaFin) throws SQLException {
        Map<String, Object> resumen = new HashMap<>();

        String sqlBoletos = "SELECT "
                + "COUNT(*) FILTER (WHERE LOWER(COALESCE(estado, '')) <> 'anulado' AND LOWER(COALESCE(estado, '')) <> 'reembolsado') AS boletos_activos, "
                + "COUNT(*) FILTER (WHERE LOWER(COALESCE(estado, '')) IN ('anulado', 'reembolsado')) AS boletos_anulados, "
                + "COALESCE(SUM(precio) FILTER (WHERE LOWER(COALESCE(estado, '')) <> 'anulado' AND LOWER(COALESCE(estado, '')) <> 'reembolsado'), 0) AS total_ventas_boletos "
                + "FROM boleto WHERE 1=1";

        if (fechaInicio != null && !fechaInicio.isBlank()) {
            sqlBoletos += " AND fechacompra >= ?";
        }
        if (fechaFin != null && !fechaFin.isBlank()) {
            sqlBoletos += " AND fechacompra < (?::date + INTERVAL '1 day')";
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sqlBoletos)) {

            int idx = 1;
            if (fechaInicio != null && !fechaInicio.isBlank()) {
                ps.setTimestamp(idx++, Timestamp.valueOf(LocalDate.parse(fechaInicio).atStartOfDay()));
            }
            if (fechaFin != null && !fechaFin.isBlank()) {
                ps.setString(idx++, fechaFin);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    resumen.put("boletosActivos", rs.getLong("boletos_activos"));
                    resumen.put("boletosAnulados", rs.getLong("boletos_anulados"));
                    resumen.put("totalVentasBoletos", rs.getBigDecimal("total_ventas_boletos"));
                }
            }
        }

        String sqlMantenimiento = "SELECT "
                + "COUNT(*) AS total_mantenimientos, "
                + "COALESCE(SUM(costo), 0) AS costo_total_mantenimiento "
                + "FROM mantenimiento";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sqlMantenimiento);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                resumen.put("totalMantenimientos", rs.getLong("total_mantenimientos"));
                resumen.put("costoTotalMantenimiento", rs.getBigDecimal("costo_total_mantenimiento"));
            }
        }

        return resumen;
    }

    public List ventasPorRuta(String fechaInicio, String fechaFin) throws SQLException {
        List lista = new ArrayList<>();

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT r.idruta, ")
           .append("COALESCE(r.nombre, r.origen || ' - ' || r.destino, 'Ruta #' || r.idruta) AS ruta, ")
           .append("COUNT(b.idboleto) AS total_boletos, ")
           .append("COUNT(b.idboleto) FILTER (WHERE LOWER(COALESCE(b.estado, '')) IN ('anulado', 'reembolsado')) AS boletos_anulados, ")
           .append("COALESCE(SUM(b.precio) FILTER (WHERE LOWER(COALESCE(b.estado, '')) NOT IN ('anulado', 'reembolsado')), 0) AS ingresos_netos ")
           .append("FROM ruta r ")
           .append("LEFT JOIN horario h ON h.idruta = r.idruta ")
           .append("LEFT JOIN disponibilidad_asiento da ON da.idhorario = h.idhorario ")
           .append("LEFT JOIN boleto b ON b.iddisponibilidad = da.iddisponibilidad ");

        List<Object> params = new ArrayList<>();
        boolean tieneFiltroFecha = (fechaInicio != null && !fechaInicio.isBlank())
                || (fechaFin != null && !fechaFin.isBlank());

        if (tieneFiltroFecha) {
            sql.append("AND (b.idboleto IS NULL ");
            if (fechaInicio != null && !fechaInicio.isBlank()) {
                sql.append("AND b.fechacompra >= ? ");
                params.add(Timestamp.valueOf(LocalDate.parse(fechaInicio).atStartOfDay()));
            }
            if (fechaFin != null && !fechaFin.isBlank()) {
                sql.append("AND b.fechacompra < (?::date + INTERVAL '1 day') ");
                params.add(fechaFin);
            }
            sql.append(") ");
        }

        sql.append("GROUP BY r.idruta, ruta ORDER BY ingresos_netos DESC, r.idruta ASC");

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Timestamp) {
                    ps.setTimestamp(i + 1, (Timestamp) p);
                } else {
                    ps.setString(i + 1, p.toString());
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> fila = new HashMap<>();
                    fila.put("idRuta", rs.getLong("idruta"));
                    fila.put("ruta", rs.getString("ruta"));
                    fila.put("totalBoletos", rs.getLong("total_boletos"));
                    fila.put("boletosAnulados", rs.getLong("boletos_anulados"));
                    fila.put("ingresosNetos", rs.getBigDecimal("ingresos_netos"));
                    lista.add(fila);
                }
            }
        }

        return lista;
    }

    public List mantenimientoPorBus() throws SQLException {
        List lista = new ArrayList<>();

        String sql = "SELECT bu.idbus, "
                   + "COALESCE(bu.placa, 'Bus #' || bu.idbus) AS placa, "
                   + "COALESCE(bu.estado, 'Activo') AS estado_bus, "
                   + "COUNT(m.idmantenimiento) AS cantidad_mantenimientos, "
                   + "COALESCE(SUM(m.costo), 0) AS costo_total "
                   + "FROM bus bu "
                   + "LEFT JOIN mantenimiento m ON m.idbus = bu.idbus "
                   + "GROUP BY bu.idbus, bu.placa, bu.estado "
                   + "ORDER BY costo_total DESC, bu.idbus ASC";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("idBus", rs.getLong("idbus"));
                fila.put("placa", rs.getString("placa"));
                fila.put("estadoBus", rs.getString("estado_bus"));
                fila.put("cantidadMantenimientos", rs.getLong("cantidad_mantenimientos"));
                fila.put("costoTotal", rs.getBigDecimal("costo_total"));
                lista.add(fila);
            }
        }

        return lista;
    }
}
