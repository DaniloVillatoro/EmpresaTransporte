/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.RutaDAO;
import com.mycompany.mavenproject3.modelo.Ruta;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("rutas")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class RutaResource {

    private final RutaDAO rutaDAO = new RutaDAO();

    public static class RutaDTO {
        public int idRuta;
        public String nombreRuta;
        public int terminalOrigen;
        public int terminalDestino;
        public BigDecimal distanciaKm;
        public String duracionEstimada;
        public String estado;
    }

    @GET
    public Response listarRutas() {
        try {
            List<Ruta> rutas = rutaDAO.listarTodas();
            List<RutaDTO> salida = new ArrayList<>();

            for (Ruta r : rutas) {
                RutaDTO dto = new RutaDTO();
                dto.idRuta = r.getIdRuta();
                dto.nombreRuta = r.getNombreRuta();
                dto.terminalOrigen = r.getTerminalOrigen();
                dto.terminalDestino = r.getTerminalDestino();
                dto.distanciaKm = r.getDistanciaKm();
                dto.duracionEstimada = r.getDuracionEstimada() != null
                        ? r.getDuracionEstimada().toString() : null;
                dto.estado = r.getEstado();
                salida.add(dto);
            }

            return Response.ok(salida).build();
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al listar rutas: " + e.getMessage());
        }
    }

    @POST
    public Response crearRuta(RutaDTO dto) {
        if (dto == null || dto.nombreRuta == null || dto.nombreRuta.trim().isEmpty()) {
            return errorJson(Response.Status.BAD_REQUEST, "El nombre de la ruta es obligatorio.");
        }
        if (dto.terminalOrigen <= 0 || dto.terminalDestino <= 0) {
            return errorJson(Response.Status.BAD_REQUEST, "Debe seleccionar terminal de origen y destino.");
        }
        if (dto.terminalOrigen == dto.terminalDestino) {
            return errorJson(Response.Status.BAD_REQUEST, "El origen y el destino no pueden ser iguales.");
        }
        if (dto.distanciaKm == null || dto.distanciaKm.compareTo(BigDecimal.ZERO) <= 0) {
            return errorJson(Response.Status.BAD_REQUEST, "La distancia en km debe ser mayor que 0.");
        }

        try {
            Ruta ruta = new Ruta();
            ruta.setNombreRuta(dto.nombreRuta.trim());
            ruta.setTerminalOrigen(dto.terminalOrigen);
            ruta.setTerminalDestino(dto.terminalDestino);
            ruta.setDistanciaKm(dto.distanciaKm);
            ruta.setDuracionEstimada(parseHora(dto.duracionEstimada));

            String estado = dto.estado != null ? dto.estado.trim() : "";
            ruta.setEstado(!estado.isEmpty() ? estado : "Activa");

            boolean guardado = rutaDAO.insertar(ruta);
            if (guardado) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("mensaje", "Ruta registrada correctamente.");
                resp.put("idRuta", ruta.getIdRuta());
                return Response.status(Response.Status.CREATED).entity(resp).build();
            }

            return errorJson(Response.Status.INTERNAL_SERVER_ERROR, "No se pudo guardar la ruta.");
        } catch (DateTimeParseException e) {
            return errorJson(Response.Status.BAD_REQUEST,
                    "Formato de duración inválido (use HH:mm o HH:mm:ss).");
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al guardar ruta: " + e.getMessage());
        }
    }

    private LocalTime parseHora(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.trim();
        if (t.isEmpty()) {
            return null;
        }
        if (t.length() == 5) {
            t = t + ":00";
        }
        return LocalTime.parse(t);
    }

    private Response errorJson(Response.Status status, String mensaje) {
        Map<String, String> err = new HashMap<>();
        err.put("error", mensaje);
        return Response.status(status).entity(err).build();
    }
}
