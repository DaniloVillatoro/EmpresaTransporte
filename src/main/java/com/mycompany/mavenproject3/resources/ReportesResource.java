/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.ConexionBD;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Path("reportes")
public class ReportesResource {

    @GET
    public Response generarReporte(
            @QueryParam("reporte") String reporte,
            @QueryParam("formato") String formato,
            @QueryParam("desde") String desde,
            @QueryParam("hasta") String hasta) {

        String tipo = (reporte == null || reporte.isBlank()) ? "boletos" : reporte.trim().toLowerCase();
        String fmt = (formato == null || formato.isBlank()) ? "csv" : formato.trim().toLowerCase();

        try {
            List<String[]> filas = new ArrayList<>();
            String[] cabeceras;
            String titulo;

            if (tipo.contains("venta")) {
                titulo = "Ventas por ruta";
                cabeceras = new String[]{"ID Ruta", "Ruta", "Boletos", "Anulados", "Ingresos Netos"};
                cargarVentasPorRuta(filas, desde, hasta);
            } else if (tipo.contains("mantenimiento")) {
                titulo = "Mantenimiento de buses";
                cabeceras = new String[]{"ID Bus", "Placa", "Estado Bus", "Mantenimientos", "Costo Total"};
                cargarMantenimientoPorBus(filas);
            } else {
                titulo = "Boletos vendidos";
                cabeceras = new String[]{"ID Boleto", "Codigo", "Fecha Compra", "Precio", "Metodo", "Estado"};
                cargarBoletos(filas, desde, hasta);
            }

            if ("pdf".equals(fmt)) {
                byte[] pdfBytes = construirPdfDark(titulo, desde, hasta, cabeceras, filas);
                return Response.ok(pdfBytes, "application/pdf")
                        .header("Content-Disposition", "inline; filename=\"reporte_" + tipo + ".pdf\"")
                        .build();
            } else {
                String csv = construirCsv(cabeceras, filas);
                byte[] csvBytes = csv.getBytes(StandardCharsets.UTF_8);
                return Response.ok(csvBytes, "text/csv; charset=UTF-8")
                        .header("Content-Disposition", "attachment; filename=\"reporte_" + tipo + ".csv\"")
                        .build();
            }

        } catch (Exception e) {
            String msg = "{\"error\": \"Error al generar reporte: " + escaparJson(e.getMessage()) + "\"}";
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(msg)
                    .build();
        }
    }

    private void cargarBoletos(List<String[]> filas, String desde, String hasta) throws Exception {
        StringBuilder sql = new StringBuilder(
                "SELECT idboleto, COALESCE(codigoboleto, ''), COALESCE(TO_CHAR(fechacompra, 'YYYY-MM-DD HH24:MI'), ''), "
                + "COALESCE(precio::text, '0.00'), COALESCE(metodocompra, ''), COALESCE(estado, '') "
                + "FROM boleto WHERE 1=1");

        List<Object> params = new ArrayList<>();
        if (desde != null && !desde.isBlank()) {
            sql.append(" AND fechacompra >= ?");
            params.add(Timestamp.valueOf(LocalDate.parse(desde).atStartOfDay()));
        }
        if (hasta != null && !hasta.isBlank()) {
            sql.append(" AND fechacompra < (?::date + INTERVAL '1 day')");
            params.add(hasta);
        }
        sql.append(" ORDER BY idboleto DESC");

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            aplicarParametros(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new String[]{
                        String.valueOf(rs.getLong(1)),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getString(5),
                        rs.getString(6)
                    });
                }
            }
        }
    }

    private void cargarVentasPorRuta(List<String[]> filas, String desde, String hasta) throws Exception {
        StringBuilder sql = new StringBuilder(
                "SELECT r.idruta, "
                + "('Ruta #' || r.idruta) AS ruta, "
                + "COUNT(b.idboleto) AS total_boletos, "
                + "COUNT(b.idboleto) FILTER (WHERE LOWER(COALESCE(b.estado, '')) IN ('anulado', 'reembolsado')) AS anulados, "
                + "COALESCE(SUM(b.precio) FILTER (WHERE LOWER(COALESCE(b.estado, '')) NOT IN ('anulado', 'reembolsado')), 0)::text AS ingresos "
                + "FROM ruta r "
                + "LEFT JOIN horario h ON h.idruta = r.idruta "
                + "LEFT JOIN disponibilidad_asiento da ON da.idhorario = h.idhorario "
                + "LEFT JOIN boleto b ON b.iddisponibilidad = da.iddisponibilidad ");

        List<Object> params = new ArrayList<>();
        if ((desde != null && !desde.isBlank()) || (hasta != null && !hasta.isBlank())) {
            sql.append("AND (b.idboleto IS NULL ");
            if (desde != null && !desde.isBlank()) {
                sql.append("AND b.fechacompra >= ? ");
                params.add(Timestamp.valueOf(LocalDate.parse(desde).atStartOfDay()));
            }
            if (hasta != null && !hasta.isBlank()) {
                sql.append("AND b.fechacompra < (?::date + INTERVAL '1 day') ");
                params.add(hasta);
            }
            sql.append(") ");
        }
        sql.append("GROUP BY r.idruta ORDER BY r.idruta ASC");

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            aplicarParametros(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new String[]{
                        String.valueOf(rs.getLong(1)),
                        rs.getString(2),
                        String.valueOf(rs.getLong(3)),
                        String.valueOf(rs.getLong(4)),
                        rs.getString(5)
                    });
                }
            }
        }
    }

    private void cargarMantenimientoPorBus(List<String[]> filas) throws Exception {
        String sql = "SELECT bu.idbus, COALESCE(bu.placa, 'Bus #' || bu.idbus), "
                   + "COALESCE(bu.estado, 'Activo'), COUNT(m.idmantenimiento), "
                   + "COALESCE(SUM(m.costo), 0)::text "
                   + "FROM bus bu "
                   + "LEFT JOIN mantenimiento m ON m.idbus = bu.idbus "
                   + "GROUP BY bu.idbus, bu.placa, bu.estado "
                   + "ORDER BY bu.idbus ASC";

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new String[]{
                    String.valueOf(rs.getLong(1)),
                    rs.getString(2),
                    rs.getString(3),
                    String.valueOf(rs.getLong(4)),
                    rs.getString(5)
                });
            }
        }
    }

    private void aplicarParametros(PreparedStatement ps, List<Object> params) throws Exception {
        for (int i = 0; i < params.size(); i++) {
            Object p = params.get(i);
            if (p instanceof Timestamp) {
                ps.setTimestamp(i + 1, (Timestamp) p);
            } else {
                ps.setString(i + 1, p.toString());
            }
        }
    }

    private String construirCsv(String[] cabeceras, List<String[]> filas) {
        StringBuilder sb = new StringBuilder();
        sb.append(lineaCsv(cabeceras));
        for (String[] fila : filas) {
            sb.append(lineaCsv(fila));
        }
        return sb.toString();
    }

    private String lineaCsv(String[] cols) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) line.append(",");
            String val = cols[i] == null ? "" : cols[i].replace("\"", "\"\"");
            line.append("\"").append(val).append("\"");
        }
        line.append("\n");
        return line.toString();
    }

    private byte[] construirPdfDark(String titulo, String desde, String hasta,
                                    String[] cabeceras, List<String[]> filas) throws Exception {
        StringBuilder s = new StringBuilder();

        s.append("0.043 0.067 0.125 rg\n");
        s.append("0 0 612 792 re f\n");

        s.append("0.094 0.145 0.255 rg\n");
        s.append("32 715 548 52 re f\n");

        s.append("0.231 0.510 0.965 RG\n");
        s.append("2 w\n");
        s.append("32 715 m 580 715 l S\n");

        s.append("BT /F2 14 Tf 0.961 0.976 1.000 rg 44 745 Td (TRANSPORTE HN) Tj ET\n");
        s.append("BT /F1 10 Tf 0.580 0.773 0.992 rg 44 726 Td (")
         .append(escaparPdf(titulo.toUpperCase())).append(") Tj ET\n");

        String rangoTexto = ((desde != null && !desde.isBlank()) || (hasta != null && !hasta.isBlank()))
                ? "Rango: " + (desde != null && !desde.isBlank() ? desde : "Inicio")
                  + "  ->  " + (hasta != null && !hasta.isBlank() ? hasta : "Hoy")
                : "Registros: " + filas.size();
        s.append("BT /F1 9 Tf 0.612 0.639 0.686 rg 360 732 Td (")
         .append(escaparPdf(rangoTexto)).append(") Tj ET\n");

        int cols = cabeceras.length;
        float tablaX = 32f;
        float tablaAncho = 548f;
        float colAncho = tablaAncho / cols;
        float y = 695f;
        float altoFila = 19f;

        s.append("0.118 0.161 0.231 rg\n");
        s.append(tablaX).append(" ").append(y - 13f).append(" ").append(tablaAncho).append(" ").append(altoFila).append(" re f\n");

        s.append("0.231 0.510 0.965 RG 1 w\n");
        s.append(tablaX).append(" ").append(y - 13f).append(" m ").append(tablaX + tablaAncho).append(" ").append(y - 13f).append(" l S\n");

        for (int c = 0; c < cols; c++) {
            float cx = tablaX + (c * colAncho) + 6f;
            s.append("BT /F2 9 Tf 0.749 0.859 0.996 rg ")
             .append(cx).append(" ").append(y - 7f).append(" Td (")
             .append(escaparPdf(cabeceras[c])).append(") Tj ET\n");
        }

        y -= altoFila;
        int maxFilas = Math.min(filas.size(), 30);

        for (int i = 0; i < maxFilas; i++) {
            if (y < 55f) break;

            if (i % 2 == 0) {
                s.append("0.067 0.094 0.153 rg\n");
            } else {
                s.append("0.086 0.122 0.192 rg\n");
            }
            s.append(tablaX).append(" ").append(y - 13f).append(" ").append(tablaAncho).append(" ").append(altoFila).append(" re f\n");

            s.append("0.145 0.192 0.275 RG 0.5 w\n");
            s.append(tablaX).append(" ").append(y - 13f).append(" m ").append(tablaX + tablaAncho).append(" ").append(y - 13f).append(" l S\n");

            String[] fila = filas.get(i);
            for (int c = 0; c < cols; c++) {
                String val = (c < fila.length && fila[c] != null) ? fila[c] : "";
                float cx = tablaX + (c * colAncho) + 6f;

                if ("Mantenimiento".equalsIgnoreCase(val) || "Anulado".equalsIgnoreCase(val) || "Reembolsado".equalsIgnoreCase(val)) {
                    s.append("0.973 0.443 0.443 rg\n");
                } else if ("Disponible".equalsIgnoreCase(val) || "En ruta".equalsIgnoreCase(val) || "Pagado".equalsIgnoreCase(val)) {
                    s.append("0.290 0.871 0.502 rg\n");
                } else {
                    s.append("0.898 0.906 0.922 rg\n");
                }

                s.append("BT /F1 8.5 Tf ")
                 .append(cx).append(" ").append(y - 7f).append(" Td (")
                 .append(escaparPdf(recortarTexto(val, 22))).append(") Tj ET\n");
            }

            y -= altoFila;
        }

        if (filas.size() > maxFilas) {
            s.append("BT /F1 8.5 Tf 0.612 0.639 0.686 rg 36 ").append(y - 10f)
             .append(" Td (Mostrando ").append(maxFilas).append(" de ").append(filas.size())
             .append(" registros. Descarga el CSV para ver todos.) Tj ET\n");
        }

        byte[] streamBytes = s.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(out, "%PDF-1.4\n");

        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                + "/Resources << /Font << /F1 4 0 R /F2 6 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        out.write(streamBytes);
        writeAscii(out, "\nendstream\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        int xrefPos = out.size();
        writeAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n"
                + "startxref\n" + xrefPos + "\n%%EOF");

        return out.toByteArray();
    }

    private String recortarTexto(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        return s.substring(0, Math.max(0, maxLen - 3)) + "...";
    }

    private void writeAscii(ByteArrayOutputStream out, String s) throws Exception {
        out.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String escaparPdf(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == 'á') sb.append('a');
            else if (c == 'é') sb.append('e');
            else if (c == 'í') sb.append('i');
            else if (c == 'ó') sb.append('o');
            else if (c == 'ú') sb.append('u');
            else if (c == 'ñ') sb.append('n');
            else if (c == 'Á') sb.append('A');
            else if (c == 'É') sb.append('E');
            else if (c == 'Í') sb.append('I');
            else if (c == 'Ó') sb.append('O');
            else if (c == 'Ú') sb.append('U');
            else if (c == 'Ñ') sb.append('N');
            else sb.append(' ');
        }
        return sb.toString();
    }

    private String escaparJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}