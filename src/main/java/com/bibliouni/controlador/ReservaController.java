package com.bibliouni.controlador;

import com.bibliouni.modelo.Reserva;
import com.bibliouni.servicio.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Endpoints del gancho innovador: lista de espera inteligente. */
@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "Lista de espera inteligente")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    // Ejemplo: POST /api/reservas?usuarioId=1&materialId=2
    @Operation(summary = "Anota al usuario en la lista de espera")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reserva anotarse(@RequestParam Long usuarioId, @RequestParam Long materialId) {
        return reservaService.anotarseEnLista(usuarioId, materialId);
    }

    @Operation(summary = "Consulta la posición del usuario en la fila")
    @GetMapping("/posicion")
    public Map<String, Integer> posicion(@RequestParam Long usuarioId, @RequestParam Long materialId) {
        return Map.of("posicion", reservaService.consultarPosicion(usuarioId, materialId));
    }
}
