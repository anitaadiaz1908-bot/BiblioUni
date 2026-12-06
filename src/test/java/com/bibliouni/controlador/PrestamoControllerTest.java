package com.bibliouni.controlador;

import com.bibliouni.modelo.EstadoMaterial;
import com.bibliouni.modelo.EstadoReserva;
import com.bibliouni.modelo.Material;
import com.bibliouni.modelo.Prestamo;
import com.bibliouni.modelo.Reserva;
import com.bibliouni.modelo.Usuario;
import com.bibliouni.repositorio.MaterialRepository;
import com.bibliouni.repositorio.PrestamoRepository;
import com.bibliouni.repositorio.ReservaRepository;
import com.bibliouni.repositorio.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de API del controlador de préstamos con MockMvc.
 * Los datos de partida se crean directo con los repositorios y luego se prueba el endpoint.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API /api/prestamos")
class PrestamoControllerTest {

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

    // ---------- Datos de apoyo ----------

    private Usuario crearUsuario(String nombre) {
        String correo = nombre.toLowerCase().replace(" ", ".") + "." + System.nanoTime() + "@uniempresarial.edu.co";
        return usuarioRepository.save(new Usuario(nombre, correo, "ESTUDIANTE"));
    }

    private Material crearMaterial(String titulo, EstadoMaterial estado) {
        Material material = new Material(titulo, "Autor de prueba", "LIBRO");
        material.setEstado(estado);
        return materialRepository.save(material);
    }

    /** Préstamo activo hecho hace 8 días menos los días de retraso que se indiquen. */
    private Prestamo crearPrestamoActivo(Usuario usuario, Material material, int diasDeRetraso) {
        LocalDate fechaLimite = LocalDate.now().minusDays(diasDeRetraso);
        return prestamoRepository.save(new Prestamo(usuario, material, fechaLimite.minusDays(8), fechaLimite));
    }

    @Nested
    @DisplayName("POST /api/prestamos")
    class Prestar {

        @Test
        void prestarDevuelve201ConElPrestamoActivoYElMaterialPrestado() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libro = crearMaterial("Cien anos de soledad", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", laura.getId().toString())
                            .param("materialId", libro.getId().toString()))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.activo").value(true))
                    .andExpect(jsonPath("$.multa").value(0))
                    .andExpect(jsonPath("$.fechaPrestamo").value(LocalDate.now().toString()))
                    .andExpect(jsonPath("$.fechaLimite").value(LocalDate.now().plusDays(8).toString()))
                    // JSON anidado: el préstamo trae el usuario y el material
                    .andExpect(jsonPath("$.usuario.id").value(laura.getId().intValue()))
                    .andExpect(jsonPath("$.usuario.correo").value(laura.getCorreo()))
                    .andExpect(jsonPath("$.material.id").value(libro.getId().intValue()))
                    .andExpect(jsonPath("$.material.estado").value("PRESTADO"));

            assertEquals(EstadoMaterial.PRESTADO, materialRepository.findById(libro.getId()).orElseThrow().getEstado());
        }

        // Valores límite de la regla de máximo 3 préstamos activos
        @ParameterizedTest(name = "con {0} préstamos activos -> HTTP {1}")
        @CsvSource({"0, 201", "2, 201", "3, 400"})
        void prestarRespetaElLimiteDeTresPrestamosActivos(int prestamosActivos, int statusEsperado) throws Exception {
            Usuario usuario = crearUsuario("Usuario Limite");
            for (int i = 0; i < prestamosActivos; i++) {
                crearPrestamoActivo(usuario, crearMaterial("Libro " + i, EstadoMaterial.PRESTADO), 0);
            }
            Material nuevo = crearMaterial("Libro que quiere llevar", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", usuario.getId().toString())
                            .param("materialId", nuevo.getId().toString()))
                    .andExpect(status().is(statusEsperado))
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON));
        }

        @Test
        void prestarMaterialQueYaEstaPrestadoDevuelve400() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libro = crearMaterial("Libro ocupado", EstadoMaterial.PRESTADO);

            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", laura.getId().toString())
                            .param("materialId", libro.getId().toString()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("El material no está disponible"));
        }

        @Test
        void prestarConUsuarioQueNoExisteDevuelve404() throws Exception {
            Material libro = crearMaterial("Libro libre", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", "999999")
                            .param("materialId", libro.getId().toString()))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("No existe el usuario con id 999999"));
        }

        // DEF-03: antes respondía 400 sin el campo "error"
        @Test
        void prestarSinMaterialIdDevuelve400ConMensaje() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");

            mockMvc.perform(post("/api/prestamos").param("usuarioId", laura.getId().toString()))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("Falta el parámetro materialId"));
        }

        @Test
        void prestarMaterialApartadoParaOtroUsuarioDevuelve400() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Usuario pedro = crearUsuario("Pedro Ruiz");
            Material libro = crearMaterial("Libro apartado", EstadoMaterial.APARTADO);
            Reserva turnoDeLaura = new Reserva(laura, libro, LocalDateTime.now().minusDays(2));
            turnoDeLaura.setEstado(EstadoReserva.NOTIFICADA);
            turnoDeLaura.setVenceApartado(LocalDateTime.now().plusHours(40));
            reservaRepository.save(turnoDeLaura);

            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", pedro.getId().toString())
                            .param("materialId", libro.getId().toString()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("El material está apartado para otro usuario de la lista de espera"));

            // a Laura, que es a quien le tocó el turno, sí se lo prestan
            mockMvc.perform(post("/api/prestamos")
                            .param("usuarioId", laura.getId().toString())
                            .param("materialId", libro.getId().toString()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.usuario.id").value(laura.getId().intValue()));
        }
    }

    @Nested
    @DisplayName("PUT /api/prestamos/{id}/devolucion")
    class Devolver {

        @Test
        void devolverATiempoDevuelve200SinMultaYElMaterialQuedaDisponible() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libro = crearMaterial("Libro a tiempo", EstadoMaterial.PRESTADO);
            Prestamo prestamo = crearPrestamoActivo(laura, libro, 0);

            mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.activo").value(false))
                    .andExpect(jsonPath("$.fechaDevolucion").value(LocalDate.now().toString()))
                    .andExpect(jsonPath("$.multa").value(0));

            assertEquals(EstadoMaterial.DISPONIBLE, materialRepository.findById(libro.getId()).orElseThrow().getEstado());
        }

        @Test
        void devolverConTresDiasDeRetrasoCobraMultaDe3000() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libro = crearMaterial("Libro atrasado", EstadoMaterial.PRESTADO);
            Prestamo prestamo = crearPrestamoActivo(laura, libro, 3);

            mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.multa").value(3000));
        }

        @Test
        void devolverDosVecesElMismoPrestamoDevuelve400() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libro = crearMaterial("Libro devuelto", EstadoMaterial.PRESTADO);
            Prestamo prestamo = crearPrestamoActivo(laura, libro, 0);

            mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                    .andExpect(status().isOk());
            mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Este préstamo ya fue devuelto"));
        }

        @Test
        void devolverPrestamoQueNoExisteDevuelve404() throws Exception {
            mockMvc.perform(put("/api/prestamos/{id}/devolucion", 999999))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("No existe el préstamo con id 999999"));
        }

        // Gancho innovador: al devolver, el material queda apartado para el primero de la fila
        @Test
        void devolverConListaDeEsperaApartaElMaterialParaElPrimero() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Usuario pedro = crearUsuario("Pedro Ruiz");
            Material libro = crearMaterial("Libro muy pedido", EstadoMaterial.PRESTADO);
            Prestamo prestamo = crearPrestamoActivo(laura, libro, 0);
            Reserva enEspera = reservaRepository.save(new Reserva(pedro, libro, LocalDateTime.now().minusHours(3)));

            mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                    .andExpect(status().isOk());

            assertEquals(EstadoMaterial.APARTADO, materialRepository.findById(libro.getId()).orElseThrow().getEstado());
            Reserva despues = reservaRepository.findById(enEspera.getId()).orElseThrow();
            assertEquals(EstadoReserva.NOTIFICADA, despues.getEstado());
            assertNotNull(despues.getVenceApartado());
        }
    }

    @Nested
    @DisplayName("GET /api/prestamos/usuario/{usuarioId}")
    class ActivosDeUsuario {

        @Test
        void activosDeUsuarioDevuelveSoloLosPrestamosActivos() throws Exception {
            Usuario laura = crearUsuario("Laura Gomez");
            Material libroActivo = crearMaterial("Libro activo", EstadoMaterial.PRESTADO);
            crearPrestamoActivo(laura, libroActivo, 0);
            Prestamo devuelto = crearPrestamoActivo(laura, crearMaterial("Libro ya devuelto", EstadoMaterial.DISPONIBLE), 0);
            devuelto.setActivo(false);
            prestamoRepository.save(devuelto);

            mockMvc.perform(get("/api/prestamos/usuario/{usuarioId}", laura.getId()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].activo").value(true))
                    .andExpect(jsonPath("$[0].material.titulo").value("Libro activo"))
                    .andExpect(jsonPath("$[0].usuario.nombre").value("Laura Gomez"));
        }

        @Test
        void activosDeUsuarioQueNoExisteDevuelve404() throws Exception {
            mockMvc.perform(get("/api/prestamos/usuario/{usuarioId}", 999999))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("No existe el usuario con id 999999"));
        }
    }
}
