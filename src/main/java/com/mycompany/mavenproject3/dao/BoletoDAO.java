/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.dao;

import com.mycompany.mavenproject3.modelo.Boleto;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BoletoDAO {

    public List<Boleto> listarTodos() throws SQLException {
        List<Boleto> lista = new ArrayList<>();
        String sql = "SELECT idboleto, codigoboleto, idcliente, iddisponibilidad, idempleado, "
                   + "fechacompra, precio, metodocompra, estado FROM boleto ORDER BY idboleto DESC";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Boleto b = new Boleto();
                b.setIdBoleto(rs.getInt("idboleto"));
                b.setCodigoBoleto(rs.getString("codigoboleto"));
                b.setIdCliente(rs.getInt("idcliente"));
                b.setIdDisponibilidad(rs.getInt("iddisponibilidad"));

                int idEmp = rs.getInt("idempleado");
                b.setIdEmpleado(rs.wasNull() ? null : idEmp);

                Timestamp ts = rs.getTimestamp("fechacompra");
                b.setFechaCompra(ts != null ? ts.toLocalDateTime() : null);

                b.setPrecio(rs.getBigDecimal("precio"));
                b.setMetodoCompra(rs.getString("metodocompra"));
                b.setEstado(rs.getString("estado"));
                lista.add(b);
            }
        }
        return lista;
    }

    public boolean registrarBoletoConAsiento(Boleto boleto, String nuevoEstadoAsiento) throws SQLException {
        return registrarBoletoConAsientoYPago(boleto, nuevoEstadoAsiento, "Efectivo", null);
    }

    public boolean registrarBoletoConAsientoYPago(Boleto boleto,
                                                 String nuevoEstadoAsiento,
                                                 String metodoPago,
                                                 String referenciaPago) throws SQLException {
        String sqlBoleto = "INSERT INTO boleto (codigoboleto, idcliente, iddisponibilidad, idempleado, "
                       + "fechacompra, precio, metodocompra, estado) "
                       + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING idboleto";
        String sqlDisp = "UPDATE disponibilidad_asiento SET estado = ?, fechaactualizacion = ? "
                       + "WHERE iddisponibilidad = ?";
        String sqlBuscarMetodo = "SELECT idmetodopago FROM metodo_pago WHERE LOWER(nombre) LIKE LOWER(?) LIMIT 1";
        String sqlPrimerMetodo = "SELECT idmetodopago FROM metodo_pago ORDER BY idmetodopago ASC LIMIT 1";
        String sqlInsertarMetodo = "INSERT INTO metodo_pago (nombre, descripcion, estado) "
                             + "VALUES (?, ?, 'Activo') RETURNING idmetodopago";
        String sqlPago = "INSERT INTO pago (idboleto, idmetodopago, monto, fechapago, referenciapago, estadopago) "
                     + "VALUES (?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = ConexionBD.obtenerConexion();
            conn.setAutoCommit(false);

            int idGenerado = 0;
            Timestamp ahora = Timestamp.valueOf(LocalDateTime.now());

            try (PreparedStatement psBoleto = conn.prepareStatement(sqlBoleto)) {
                psBoleto.setString(1, boleto.getCodigoBoleto());
                psBoleto.setInt(2, boleto.getIdCliente());
                psBoleto.setInt(3, boleto.getIdDisponibilidad());

                if (boleto.getIdEmpleado() != null) {
                    psBoleto.setInt(4, boleto.getIdEmpleado());
                } else {
                    psBoleto.setNull(4, Types.INTEGER);
                }

                psBoleto.setTimestamp(5, Timestamp.valueOf(
                        boleto.getFechaCompra() != null ? boleto.getFechaCompra() : LocalDateTime.now()));
                psBoleto.setBigDecimal(6, boleto.getPrecio());

                String metodoCompra = boleto.getMetodoCompra();
                if (metodoCompra == null || metodoCompra.isBlank()
                        || (!"Taquilla".equalsIgnoreCase(metodoCompra.trim())
                        && !"En linea".equalsIgnoreCase(metodoCompra.trim()))) {
                    metodoCompra = "Taquilla";
                }
                psBoleto.setString(7, metodoCompra);
                psBoleto.setString(8, boleto.getEstado() != null ? boleto.getEstado() : "Pagado");

                try (ResultSet rs = psBoleto.executeQuery()) {
                    if (rs.next()) {
                        idGenerado = rs.getInt(1);
                        boleto.setIdBoleto(idGenerado);
                    }
                }
            }

            int filasDisp;
            try (PreparedStatement psDisp = conn.prepareStatement(sqlDisp)) {
                psDisp.setString(1, nuevoEstadoAsiento != null ? nuevoEstadoAsiento : "Ocupado");
                psDisp.setTimestamp(2, ahora);
                psDisp.setInt(3, boleto.getIdDisponibilidad());
                filasDisp = psDisp.executeUpdate();
            }

            int idMetodoPago = 0;
            String metodoLimpio = (metodoPago != null && !metodoPago.isBlank()) ? metodoPago.trim() : "Efectivo";

            try (PreparedStatement psMetodo = conn.prepareStatement(sqlBuscarMetodo)) {
                psMetodo.setString(1, "%" + metodoLimpio + "%");
                try (ResultSet rs = psMetodo.executeQuery()) {
                    if (rs.next()) {
                        idMetodoPago = rs.getInt(1);
                    }
                }
            }

            if (idMetodoPago <= 0) {
                try (PreparedStatement psPrimero = conn.prepareStatement(sqlPrimerMetodo);
                     ResultSet rs = psPrimero.executeQuery()) {
                    if (rs.next()) {
                        idMetodoPago = rs.getInt(1);
                    }
                }
            }

            if (idMetodoPago <= 0) {
                try (PreparedStatement psCrearMetodo = conn.prepareStatement(sqlInsertarMetodo)) {
                    psCrearMetodo.setString(1, metodoLimpio);
                    psCrearMetodo.setString(2, "Método registrado automáticamente");
                    try (ResultSet rs = psCrearMetodo.executeQuery()) {
                        if (rs.next()) {
                            idMetodoPago = rs.getInt(1);
                        }
                    }
                }
            }

            String refFinal = (referenciaPago != null && !referenciaPago.isBlank())
                    ? referenciaPago.trim()
                    : ("REC-" + boleto.getCodigoBoleto());
            String estadoPago = "Pagado".equalsIgnoreCase(boleto.getEstado()) ? "Aprobado" : "Pendiente";
            BigDecimal monto = boleto.getPrecio() != null ? boleto.getPrecio() : BigDecimal.ZERO;

            int filasPago;
            try (PreparedStatement psPago = conn.prepareStatement(sqlPago)) {
                psPago.setInt(1, idGenerado);
                psPago.setInt(2, idMetodoPago);
                psPago.setBigDecimal(3, monto);
                psPago.setTimestamp(4, ahora);
                psPago.setString(5, refFinal);
                psPago.setString(6, estadoPago);
                filasPago = psPago.executeUpdate();
            }

            if (idGenerado > 0 && filasDisp > 0 && filasPago > 0) {
                conn.commit();
                return true;
            } else {
                conn.rollback();
                return false;
            }
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public boolean anularBoleto(Integer idBoleto, String codigoBoleto) throws SQLException {
        String sqlBuscarPorId = "SELECT idboleto, iddisponibilidad, estado FROM boleto WHERE idboleto = ?";
        String sqlBuscarPorCodigo = "SELECT idboleto, iddisponibilidad, estado FROM boleto WHERE codigoboleto = ?";
        String sqlActBoleto = "UPDATE boleto SET estado = 'Reembolsado' WHERE idboleto = ?";
        String sqlActDisp = "UPDATE disponibilidad_asiento SET estado = 'Disponible', fechaactualizacion = ? "
                        + "WHERE iddisponibilidad = ?";
        String sqlActPago = "UPDATE pago SET estadopago = 'Reembolsado' WHERE idboleto = ?";

        Connection conn = null;
        try {
            conn = ConexionBD.obtenerConexion();
            conn.setAutoCommit(false);

            int idResuelto = 0;
            int idDisp = 0;
            String estadoActual = null;

            String query = (idBoleto != null && idBoleto > 0) ? sqlBuscarPorId : sqlBuscarPorCodigo;
            try (PreparedStatement ps = conn.prepareStatement(query)) {
                if (idBoleto != null && idBoleto > 0) {
                    ps.setInt(1, idBoleto);
                } else {
                    ps.setString(1, codigoBoleto.trim());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        idResuelto = rs.getInt("idboleto");
                        idDisp = rs.getInt("iddisponibilidad");
                        estadoActual = rs.getString("estado");
                    }
                }
            }

            if (idResuelto <= 0) {
                conn.rollback();
                return false;
            }

            if ("Reembolsado".equalsIgnoreCase(estadoActual) || "Cancelado".equalsIgnoreCase(estadoActual)) {
                conn.rollback();
                return false;
            }

            int filasBoleto;
            try (PreparedStatement psBol = conn.prepareStatement(sqlActBoleto)) {
                psBol.setInt(1, idResuelto);
                filasBoleto = psBol.executeUpdate();
            }

            try (PreparedStatement psDisp = conn.prepareStatement(sqlActDisp)) {
                psDisp.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                psDisp.setInt(2, idDisp);
                psDisp.executeUpdate();
            }

            try (PreparedStatement psPago = conn.prepareStatement(sqlActPago)) {
                psPago.setInt(1, idResuelto);
                psPago.executeUpdate();
            }

            if (filasBoleto > 0) {
                conn.commit();
                return true;
            } else {
                conn.rollback();
                return false;
            }
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }
}