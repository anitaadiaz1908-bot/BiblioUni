package com.bibliouni.controlador;

import com.bibliouni.modelo.Prestamo;
import com.bibliouni.servicio.PrestamoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/prestamos")
@Tag(name = "Préstamos", description = "Prestar y devolver materiales")
public class PrestamoController {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    // Ejemplo: POST /api/prestamos?usuarioId=1&materialId=2
    @Operation(summary = "Presta un material a un usuario")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Prestamo prestar(@RequestParam Long usuarioId, @RequestParam Long materialId) {
        return prestamoService.prestar(usuarioId, materialId);
    }

    @Operation(summary = "Registra la devolución y calcula la multa")
    @PutMapping("/{id}/devolucion")
    public Prestamo devolver(@PathVariable Long id) {
        return prestamoService.devolver(id);
    }

    @Operation(summary = "Lista los préstamos activos de un usuario")
    @GetMapping("/usuario/{usuarioId}")
    public List<Prestamo> activosDeUsuario(@PathVariable Long usuarioId) {
        return prestamoService.prestamosActivosDe(usuarioId);
    }
}
