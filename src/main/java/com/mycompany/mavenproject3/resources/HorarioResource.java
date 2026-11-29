/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.mavenproject3.resources;

import com.mycompany.mavenproject3.dao.HorarioDAO;
import com.mycompany.mavenproject3.modelo.Horario;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("horarios")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class HorarioResource {

    private final HorarioDAO horarioDAO = new HorarioDAO();

    public static class HorarioDTO {
        public int idHorario;
        public int idRuta;
        public int idBus;
        public int idConductor;
        public String fechaSalida;
        public String horaSalida;
        public String fechaLlegada;
        public String horaLlegada;
        public String estado;
    }

    @GET
    public Response listarHorarios() {
        try {
            List<Horario> horarios = horarioDAO.listarTodos();
            List<HorarioDTO> salida = new ArrayList<>();

            for (Horario h : horarios) {
                HorarioDTO dto = new HorarioDTO();
                dto.idHorario = h.getIdHorario();
                dto.idRuta = h.getIdRuta();
                dto.idBus = h.getIdBus();
                dto.idConductor = h.getIdConductor();
                dto.fechaSalida = h.getFechaSalida() != null ? h.getFechaSalida().toString() : null;
                dto.horaSalida = h.getHoraSalida() != null ? h.getHoraSalida().toString() : null;
                dto.fechaLlegada = h.getFechaLlegada() != null ? h.getFechaLlegada().toString() : null;
                dto.horaLlegada = h.getHoraLlegada() != null ? h.getHoraLlegada().toString() : null;
                dto.estado = h.getEstado();
                salida.add(dto);
            }

            return Response.ok(salida).build();
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al listar horarios: " + e.getMessage());
        }
    }

    @POST
    public Response crearHorario(HorarioDTO dto) {
        if (dto == null || dto.idRuta <= 0 || dto.idBus <= 0 || dto.idConductor <= 0) {
            return errorJson(Response.Status.BAD_REQUEST,
                    "Debe seleccionar ruta, bus y conductor.");
        }
        if (dto.fechaSalida == null || dto.fechaSalida.isBlank()
                || dto.horaSalida == null || dto.horaSalida.isBlank()
                || dto.fechaLlegada == null || dto.fechaLlegada.isBlank()
                || dto.horaLlegada == null || dto.horaLlegada.isBlank()) {
            return errorJson(Response.Status.BAD_REQUEST,
                    "Las fechas y horas de salida y llegada son obligatorias.");
        }

        try {
            Horario h = new Horario();
            h.setIdRuta(dto.idRuta);
            h.setIdBus(dto.idBus);
            h.setIdConductor(dto.idConductor);
            h.setFechaSalida(LocalDate.parse(dto.fechaSalida.trim()));
            h.setHoraSalida(parseHora(dto.horaSalida));
            h.setFechaLlegada(LocalDate.parse(dto.fechaLlegada.trim()));
            h.setHoraLlegada(parseHora(dto.horaLlegada));

            String estado = dto.estado != null ? dto.estado.trim() : "";
            h.setEstado(!estado.isEmpty() ? estado : "Programado");

            int idGenerado = horarioDAO.insertarConDisponibilidad(h);

            Map<String, Object> resp = new HashMap<>();
            resp.put("mensaje", "Horario programado y disponibilidad de asientos generada.");
            resp.put("idHorario", idGenerado);
            return Response.status(Response.Status.CREATED).entity(resp).build();
        } catch (DateTimeParseException e) {
            return errorJson(Response.Status.BAD_REQUEST,
                    "Formato de fecha (YYYY-MM-DD) o hora (HH:mm) inválido.");
        } catch (SQLException e) {
            return errorJson(Response.Status.INTERNAL_SERVER_ERROR,
                    "Error de BD al guardar horario: " + e.getMessage());
        }
    }

    private LocalTime parseHora(String valor) {
        String t = valor.trim();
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
