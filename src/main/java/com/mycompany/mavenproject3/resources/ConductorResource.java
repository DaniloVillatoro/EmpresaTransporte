/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.ConductorDAO;
import com.mycompany.mavenproject3.modelo.Conductor;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Path("conductores")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ConductorResource {

    private final ConductorDAO conductorDAO = new ConductorDAO();

    public static class ConductorRequest {
        public String nombre;
        public String apellido;
        public String identidad;
        public String telefono;
        public String direccion;
        public String licencia;
        public String fechaVencimientoLicencia;
        public String fechaContratacion;
        public String estado;
    }

    @POST
    public Response crearConductor(ConductorRequest req) {
        if (req == null || req.nombre == null || req.nombre.trim().isEmpty()
                || req.apellido == null || req.apellido.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(errorMap("Nombre y apellido son obligatorios."))
                    .build();
        }

        try {
            Conductor c = new Conductor();
            c.setNombre(req.nombre.trim());
            c.setApellido(req.apellido.trim());
            c.setIdentidad(limpiar(req.identidad));
            c.setTelefono(limpiar(req.telefono));
            c.setDireccion(limpiar(req.direccion));
            c.setLicencia(limpiar(req.licencia));
            c.setFechaVencimientoLicencia(parseFecha(req.fechaVencimientoLicencia));
            c.setFechaContratacion(parseFecha(req.fechaContratacion));

            String estado = limpiar(req.estado);
            c.setEstado(estado != null ? estado : "Activo");

            boolean guardado = conductorDAO.insertar(c);
            if (guardado) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("mensaje", "Conductor guardado correctamente.");
                resp.put("idConductor", c.getIdConductor());
                return Response.status(Response.Status.CREATED).entity(resp).build();
            }

            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(errorMap("No se pudo guardar el conductor."))
                    .build();

        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(errorMap("Formato de fecha inválido: " + e.getMessage()))
                    .build();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return Response.status(Response.Status.CONFLICT)
                        .entity(errorMap("Ya existe un registro duplicado (identidad o licencia)."))
                        .build();
            }
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(errorMap("Error en BD: " + e.getMessage()))
                    .build();
        }
    }

    private String limpiar(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    private LocalDate parseFecha(String valor) {
        String limpio = limpiar(valor);
        if (limpio == null) return null;
        return LocalDate.parse(limpio);
    }

    private Map<String, String> errorMap(String msg) {
        Map<String, String> err = new HashMap<>();
        err.put("error", msg);
        return err;
    }
}