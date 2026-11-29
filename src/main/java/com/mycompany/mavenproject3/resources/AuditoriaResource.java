/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.AuditoriaDAO;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("auditoria")
@Produces(MediaType.APPLICATION_JSON)
public class AuditoriaResource {

    private final AuditoriaDAO auditoriaDAO = new AuditoriaDAO();

    @GET
    public Response listar(@QueryParam("limite") @DefaultValue("100") int limite) {
        try {
            List registros = auditoriaDAO.listarRecientes(limite);
            return Response.ok(registros).build();
        } catch (SQLException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Error de BD al consultar auditoría: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(err).build();
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Error al procesar auditoría: " + e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR).entity(err).build();
        }
    }
}