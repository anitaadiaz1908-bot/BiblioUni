package com.bibliouni.controlador;

import com.bibliouni.modelo.Material;
import com.bibliouni.servicio.MaterialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/materiales")
@Tag(name = "Materiales", description = "Libros, revistas y tesis de la biblioteca")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @Operation(summary = "Lista los materiales (se puede filtrar por título)")
    @GetMapping
    public List<Material> listar(@RequestParam(required = false) String titulo) {
        if (titulo != null) {
            return materialService.buscarPorTitulo(titulo);
        }
        return materialService.listarTodos();
    }

    @Operation(summary = "Lista solo los materiales disponibles")
    @GetMapping("/disponibles")
    public List<Material> disponibles() {
        return materialService.listarDisponibles();
    }

    @Operation(summary = "Busca un material por id")
    @GetMapping("/{id}")
    public Material buscar(@PathVariable Long id) {
        return materialService.buscarPorId(id);
    }

    @Operation(summary = "Registra un material nuevo")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Material crear(@Valid @RequestBody Material material) {
        return materialService.registrar(material);
    }

    @Operation(summary = "Actualiza título, autor y tipo de un material")
    @PutMapping("/{id}")
    public Material actualizar(@PathVariable Long id, @Valid @RequestBody Material material) {
        return materialService.actualizar(id, material);
    }

    @Operation(summary = "Elimina un material que esté disponible y sin préstamos")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        materialService.eliminar(id);
    }
}
