package com.bibliouni.controlador;

import com.bibliouni.modelo.EstadoMaterial;
import com.bibliouni.modelo.Material;
import com.bibliouni.modelo.Prestamo;
import com.bibliouni.modelo.Reserva;
import com.bibliouni.modelo.Usuario;
import com.bibliouni.repositorio.MaterialRepository;
import com.bibliouni.repositorio.PrestamoRepository;
import com.bibliouni.repositorio.ReservaRepository;
import com.bibliouni.repositorio.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de API de la lista de espera (gancho innovador).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API /api/reservas")
class ReservaControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private MaterialRepository materialRepository;
    @Autowired
    private PrestamoRepository prestamoRepository;
    @Autowired
    private ReservaRepository reservaRepository;

    private Usuario crearUsuario(String nombre) {
        String correo = nombre.toLowerCase().replace(" ", ".") + "." + System.nanoTime() + "@uniempresarial.edu.co";
        return usuarioRepository.save(new Usuario(nombre, correo, "ESTUDIANTE"));
    }

    private Material crearMaterial(String titulo, EstadoMaterial estado) {
        Material material = new Material(titulo, "Autor de prueba", "LIBRO");
        material.setEstado(estado);
        return materialRepository.save(material);
    }

    @Test
    void anotarseEnMaterialPrestadoDevuelve201EnEspera() throws Exception {
        Usuario pedro = crearUsuario("Pedro Ruiz");
        Material libro = crearMaterial("Libro con fila", EstadoMaterial.PRESTADO);

        mockMvc.perform(post("/api/reservas")
                        .param("usuarioId", pedro.getId().toString())
                        .param("materialId", libro.getId().toString()))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.estado").value("EN_ESPERA"))
                .andExpect(jsonPath("$.usuario.id").value(pedro.getId().intValue()))
                .andExpect(jsonPath("$.material.id").value(libro.getId().intValue()));
    }

    @Test
    void anotarseEnMaterialDisponibleDevuelve400() throws Exception {
        Usuario pedro = crearUsuario("Pedro Ruiz");
        Material libro = crearMaterial("Libro libre", EstadoMaterial.DISPONIBLE);

        mockMvc.perform(post("/api/reservas")
                        .param("usuarioId", pedro.getId().toString())
                        .param("materialId", libro.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El material está disponible, puede pedirlo prestado directamente"));
    }

    @Test
    void posicionDevuelveElLugarSegunElOrdenDeLlegada() throws Exception {
        Usuario laura = crearUsuario("Laura Gomez");
        Usuario pedro = crearUsuario("Pedro Ruiz");
        Material libro = crearMaterial("Libro con dos en fila", EstadoMaterial.PRESTADO);
        reservaRepository.save(new Reserva(laura, libro, LocalDateTime.now().minusHours(2)));
        reservaRepository.save(new Reserva(pedro, libro, LocalDateTime.now().minusHours(1)));

        mockMvc.perform(get("/api/reservas/posicion")
                        .param("usuarioId", pedro.getId().toString())
                        .param("materialId", libro.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.posicion").value(2));
    }

    // DEF-03
    @Test
    void posicionSinUsuarioIdDevuelve400ConMensaje() throws Exception {
        mockMvc.perform(get("/api/reservas/posicion").param("materialId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("Falta el parámetro usuarioId"));
    }

    // DEF-04 (pendiente): hoy la API deja que el mismo usuario que tiene el libro se anote en su fila.
    // La prueba describe lo que debería pasar; se activa cuando se corrija el defecto.
    @Disabled("DEF-04 pendiente: el usuario que tiene el material prestado no debería poder anotarse en su fila")
    @Test
    void anotarseEnLaFilaDeUnMaterialQueElMismoTienePrestadoDevuelve400() throws Exception {
        Usuario laura = crearUsuario("Laura Gomez");
        Material libro = crearMaterial("Libro de Laura", EstadoMaterial.PRESTADO);
        prestamoRepository.save(new Prestamo(laura, libro, LocalDate.now(), LocalDate.now().plusDays(8)));

        mockMvc.perform(post("/api/reservas")
                        .param("usuarioId", laura.getId().toString())
                        .param("materialId", libro.getId().toString()))
                .andExpect(status().isBadRequest());
    }
}
