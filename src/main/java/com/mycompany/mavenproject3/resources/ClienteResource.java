/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.ClienteDAO;
import com.mycompany.mavenproject3.modelo.Cliente;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("clientes")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ClienteResource {

    private final ClienteDAO clienteDAO = new ClienteDAO();

    public static class ClienteDTO {
        public int idCliente;
        public String nombre;
        public String apellido;
        public String identidad;
        public String telefono;
        public String correo;
        public String direccion;
        public String fechaRegistro;
        public String estado;
    }

    @GET
    public Response listarClientes() {
        try {
            List<Cliente> clientes = clienteDAO.listarTodos();
            List<ClienteDTO> salida = new ArrayList<>();

            for (Cliente c : clientes) {
                ClienteDTO dto = new ClienteDTO();
                dto.idCliente = c.getIdCliente();
                dto.nombre = c.getNombre();
                dto.apellido = c.getApellido();
                dto.identidad = c.getIdentidad();
                dto.telefono = c.getTelefono();
                dto.correo = c.getCorreo();
                dto.direccion = c.getDireccion();
                dto.fechaRegistro = c.getFechaRegistro() != null ? c.getFechaRegistro().toString() : null;
                dto.estado = c.getEstado();
                salida.add(dto);
            }

            return Response.ok(salida).build();
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR, "Error de BD al listar clientes: " + e.getMessage());
        }
    }

    @POST
    public Response crearCliente(ClienteDTO dto) {
        if (dto == null || dto.nombre == null || dto.nombre.trim().isEmpty()
                || dto.apellido == null || dto.apellido.trim().isEmpty()) {
            return errorJson(Response.Status.BAD_REQUEST, "Nombre y apellido son obligatorios.");
        }

        Cliente cliente = new Cliente();
        cliente.setNombre(dto.nombre.trim());
        cliente.setApellido(dto.apellido.trim());
        cliente.setIdentidad(limpiar(dto.identidad));
        cliente.setTelefono(limpiar(dto.telefono));
        cliente.setCorreo(limpiar(dto.correo));
        cliente.setDireccion(limpiar(dto.direccion));
        cliente.setFechaRegistro(LocalDateTime.now());

        String estado = limpiar(dto.estado);
        cliente.setEstado(estado != null ? estado : "Activo");

        try {
            boolean guardado = clienteDAO.insertar(cliente);
            if (guardado) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("mensaje", "Cliente registrado correctamente.");
                resp.put("idCliente", cliente.getIdCliente());
                return Response.status(Response.Status.CREATED).entity(resp).build();
            }
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR, "No se pudo guardar el cliente.");
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR, "Error de BD al guardar cliente: " + e.getMessage());
        }
    }

    private String limpiar(String valor) {
        if (valor == null) return null;
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    private Response errorJson(Response.Status status, String mensaje) {
        Map<String, String> err = new HashMap<>();
        err.put("error", mensaje);
        return Response.status(status).entity(err).build();
    }
}