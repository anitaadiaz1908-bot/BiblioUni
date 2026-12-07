package com.bibliouni.servicio;

import com.bibliouni.modelo.EstadoMaterial;
import com.bibliouni.modelo.Material;
import com.bibliouni.repositorio.MaterialRepository;
import com.bibliouni.repositorio.PrestamoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MaterialService {

    private final MaterialRepository materialRepository;
    private final PrestamoRepository prestamoRepository;

    public MaterialService(MaterialRepository materialRepository, PrestamoRepository prestamoRepository) {
        this.materialRepository = materialRepository;
        this.prestamoRepository = prestamoRepository;
    }

    public List<Material> listarTodos() {
        return materialRepository.findAll();
    }

    public List<Material> listarDisponibles() {
        return materialRepository.findByEstado(EstadoMaterial.DISPONIBLE);
    }

    public List<Material> buscarPorTitulo(String titulo) {
        return materialRepository.findByTituloContainingIgnoreCase(titulo);
    }

    public Material buscarPorId(Long id) {
        return materialRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el material con id " + id));
    }

    public Material registrar(Material material) {
        material.setId(null); // DEF-02: si llega un id en el JSON se ignora, siempre se crea uno nuevo
        material.setEstado(EstadoMaterial.DISPONIBLE);
        return materialRepository.save(material);
    }

    /** Cambia título, autor y tipo. El estado no se toca, ese lo manejan los préstamos. */
    public Material actualizar(Long id, Material datos) {
        Material material = buscarPorId(id);
        material.setTitulo(datos.getTitulo());
        material.setAutor(datos.getAutor());
        material.setTipo(datos.getTipo());
        return materialRepository.save(material);
    }

    public void eliminar(Long id) {
        Material material = buscarPorId(id);
        if (material.getEstado() != EstadoMaterial.DISPONIBLE) {
            throw new ReglaNegocioException("No se puede eliminar un material prestado o apartado");
        }
        // DEF-01: si ya tuvo préstamos, la base de datos no deja borrarlo (antes salía error 500)
        if (prestamoRepository.existsByMaterialId(id)) {
            throw new ReglaNegocioException("No se puede eliminar un material que tiene préstamos registrados");
        }
        materialRepository.delete(material);
    }
}
