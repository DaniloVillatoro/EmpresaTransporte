/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.MantenimientoDAO;
import com.mycompany.mavenproject3.modelo.Mantenimiento;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("mantenimiento")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MantenimientoResource {

    private final MantenimientoDAO mantenimientoDAO = new MantenimientoDAO();

    public static class MantenimientoDTO {
        public int idMantenimiento;
        public int idBus;
        public Integer idEmpleado;
        public String fecha;
        public String tipo;
        public String descripcion;
        public Integer kilometraje;
        public BigDecimal costo;
        public String estado;
    }

    @GET
    public Response listarMantenimientos() {
        try {
            List<Mantenimiento> lista = mantenimientoDAO.listarTodos();
            List<MantenimientoDTO> salida = new ArrayList<>();

            for (Mantenimiento m : lista) {
                MantenimientoDTO dto = new MantenimientoDTO();
                dto.idMantenimiento = m.getIdMantenimiento();
                dto.idBus = m.getIdBus();
                dto.idEmpleado = m.getIdEmpleado();
                dto.fecha = m.getFecha() != null ? m.getFecha().toString() : null;
                dto.tipo = m.getTipo();
                dto.descripcion = m.getDescripcion();
                dto.kilometraje = m.getKilometraje();
                dto.costo = m.getCosto();
                dto.estado = m.getEstado();
                salida.add(dto);
            }

            return Response.ok(salida).build();
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al listar mantenimientos: " + e.getMessage());
        }
    }

    @POST
    public Response crearMantenimiento(MantenimientoDTO dto) {
        if (dto == null || dto.idBus <= 0) {
            return errorJson(Response.Status.BAD_REQUEST, "Debe seleccionar un bus.");
        }
        if (dto.fecha == null || dto.fecha.isBlank()) {
            return errorJson(Response.Status.BAD_REQUEST, "La fecha es obligatoria.");
        }
        if (dto.tipo == null || dto.tipo.trim().isEmpty()) {
            return errorJson(Response.Status.BAD_REQUEST, "El tipo de mantenimiento es obligatorio.");
        }

        try {
            Mantenimiento m = new Mantenimiento();
            m.setIdBus(dto.idBus);
            m.setIdEmpleado(dto.idEmpleado != null && dto.idEmpleado > 0 ? dto.idEmpleado : null);
            m.setFecha(LocalDate.parse(dto.fecha.trim()));
            m.setTipo(dto.tipo.trim());
            m.setDescripcion(dto.descripcion != null ? dto.descripcion.trim() : "");
            m.setKilometraje(dto.kilometraje);
            m.setCosto(dto.costo != null ? dto.costo : BigDecimal.ZERO);

            String estado = dto.estado != null ? dto.estado.trim() : "";
            m.setEstado(!estado.isEmpty() ? estado : "Pendiente");

            boolean guardado = mantenimientoDAO.insertar(m);
            if (guardado) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("mensaje", "Mantenimiento registrado correctamente.");
                resp.put("idMantenimiento", m.getIdMantenimiento());
                return Response.status(Response.Status.CREATED).entity(resp).build();
            }

            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar el mantenimiento.");
        } catch (DateTimeParseException e) {
            return errorJson(Response.Status.BAD_REQUEST,
                    "Formato de fecha inválido (use YYYY-MM-DD).");
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al guardar mantenimiento: " + e.getMessage());
        }
    }

    @PUT
    @Path("{id}/estado")
    public Response cambiarEstado(@PathParam("id") int id, MantenimientoDTO dto) {
        if (dto == null || dto.estado == null || dto.estado.trim().isEmpty()) {
            return errorJson(Response.Status.BAD_REQUEST, "El nuevo estado es obligatorio.");
        }
        try {
            boolean ok = mantenimientoDAO.cambiarEstado(id, dto.estado.trim());
            if (ok) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("mensaje", "Estado actualizado correctamente.");
                return Response.ok(resp).build();
            }
            return errorJson(Response.Status.NOT_FOUND, "Mantenimiento no encontrado.");
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al cambiar estado: " + e.getMessage());
        }
    }

    private Response errorJson(Response.Status status, String mensaje) {
        Map<String, String> err = new HashMap<>();
        err.put("error", mensaje);
        return Response.status(status).entity(err).build();
    }
}
