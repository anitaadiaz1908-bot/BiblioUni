package com.bibliouni.controlador;

import com.bibliouni.modelo.EstadoMaterial;
import com.bibliouni.modelo.Material;
import com.bibliouni.modelo.Prestamo;
import com.bibliouni.modelo.Usuario;
import com.bibliouni.repositorio.MaterialRepository;
import com.bibliouni.repositorio.PrestamoRepository;
import com.bibliouni.repositorio.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de API del controlador de materiales con MockMvc.
 * Se levanta la aplicación completa (con H2) y se hacen peticiones HTTP simuladas.
 * Cada prueba crea sus propios datos para no depender del orden en que se ejecutan.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API /api/materiales")
class MaterialControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MaterialRepository materialRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private PrestamoRepository prestamoRepository;

    private Material guardarMaterial(String titulo, EstadoMaterial estado) {
        Material material = new Material(titulo, "Autor de prueba", "LIBRO");
        material.setEstado(estado);
        return materialRepository.save(material);
    }

    private String json(Object objeto) throws Exception {
        return objectMapper.writeValueAsString(objeto);
    }

    @Nested
    @DisplayName("GET /api/materiales")
    class Listar {

        @Test
        void listarDevuelve200YUnaListaJson() throws Exception {
            Material libro = guardarMaterial("Clean Code", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(get("/api/materiales"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[*].id", hasItem(libro.getId().intValue())))
                    .andExpect(jsonPath("$[0].titulo").exists())
                    .andExpect(jsonPath("$[0].autor").exists())
                    .andExpect(jsonPath("$[0].estado").exists());
        }

        @Test
        void listarConFiltroDeTituloDevuelveSoloLosQueCoinciden() throws Exception {
            guardarMaterial("Introduccion a las Pruebas de Software", EstadoMaterial.DISPONIBLE);
            guardarMaterial("Bases de Datos", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(get("/api/materiales").param("titulo", "pruebas de software"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                    .andExpect(jsonPath("$[*].titulo", everyItem(containsStringIgnoringCase("pruebas de software"))));
        }

        @Test
        void disponiblesNoMuestraLosMaterialesPrestados() throws Exception {
            Material prestado = guardarMaterial("Libro que ya esta prestado", EstadoMaterial.PRESTADO);

            mockMvc.perform(get("/api/materiales/disponibles"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$[*].id", not(hasItem(prestado.getId().intValue()))))
                    .andExpect(jsonPath("$[*].estado", everyItem(is("DISPONIBLE"))));
        }
    }

    @Nested
    @DisplayName("GET /api/materiales/{id}")
    class BuscarPorId {

        @ParameterizedTest(name = "se encuentra el material de tipo {2}")
        @CsvSource({
                "Cien anos de soledad, Gabriel Garcia Marquez, LIBRO",
                "Revista Semana, Varios autores, REVISTA",
                "Pruebas automatizadas en Spring Boot, Ana Maria Diaz, TESIS"
        })
        void buscarPorIdDevuelveElMaterialCorrecto(String titulo, String autor, String tipo) throws Exception {
            Material material = materialRepository.save(new Material(titulo, autor, tipo));

            mockMvc.perform(get("/api/materiales/{id}", material.getId()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(material.getId().intValue()))
                    .andExpect(jsonPath("$.titulo").value(titulo))
                    .andExpect(jsonPath("$.autor").value(autor))
                    .andExpect(jsonPath("$.tipo").value(tipo))
                    .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
        }

        @ParameterizedTest(name = "id {0} -> 404")
        @ValueSource(longs = {-1, 0, 999999})
        void buscarPorIdQueNoExisteDevuelve404(long id) throws Exception {
            mockMvc.perform(get("/api/materiales/{id}", id))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("No existe el material con id " + id));
        }

        // DEF-03
        @Test
        void buscarConIdQueNoEsNumeroDevuelve400ConMensaje() throws Exception {
            mockMvc.perform(get("/api/materiales/abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error", containsString("abc")));
        }
    }

    @Nested
    @DisplayName("POST /api/materiales")
    class Crear {

        @Test
        void crearDevuelve201YElMaterialQuedaDisponible() throws Exception {
            Map<String, Object> cuerpo = Map.of("titulo", "Refactoring", "autor", "Martin Fowler", "tipo", "LIBRO");

            mockMvc.perform(post("/api/materiales")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.titulo").value("Refactoring"))
                    .andExpect(jsonPath("$.autor").value("Martin Fowler"))
                    .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
        }

        // Validación de entrada con @Valid
        @ParameterizedTest(name = "titulo=\"{0}\", autor=\"{1}\" -> 400")
        @CsvSource({
                "'', Martin Fowler, El título es obligatorio",
                "'   ', Martin Fowler, El título es obligatorio",
                "Refactoring, '', El autor es obligatorio"
        })
        void crearConDatosObligatoriosVaciosDevuelve400(String titulo, String autor, String mensaje) throws Exception {
            Map<String, Object> cuerpo = Map.of("titulo", titulo, "autor", autor, "tipo", "LIBRO");

            mockMvc.perform(post("/api/materiales")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value(mensaje));
        }

        // DEF-02: antes este POST sobrescribía el material que ya existía con ese id
        @Test
        void crearConIdDeOtroMaterialNoLoSobrescribe() throws Exception {
            Material existente = guardarMaterial("Libro original", EstadoMaterial.PRESTADO);
            Map<String, Object> cuerpo = Map.of("id", existente.getId(), "titulo", "Libro nuevo",
                    "autor", "Otro autor", "tipo", "LIBRO");

            mockMvc.perform(post("/api/materiales")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id", not(existente.getId().intValue())));

            Material despues = materialRepository.findById(existente.getId()).orElseThrow();
            assertEquals("Libro original", despues.getTitulo());
            assertEquals(EstadoMaterial.PRESTADO, despues.getEstado());
        }

        // DEF-03
        @Test
        void crearConJsonMalFormadoDevuelve400() throws Exception {
            mockMvc.perform(post("/api/materiales")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"titulo\": \"Refactoring\", "))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("El cuerpo de la petición no es un JSON válido"));
        }
    }

    @Nested
    @DisplayName("PUT /api/materiales/{id}")
    class Actualizar {

        @Test
        void actualizarDevuelve200ConLosDatosNuevosYMismoEstado() throws Exception {
            Material material = guardarMaterial("Calculo", EstadoMaterial.PRESTADO);
            Map<String, Object> cuerpo = Map.of("titulo", "Calculo de varias variables",
                    "autor", "James Stewart", "tipo", "LIBRO");

            mockMvc.perform(put("/api/materiales/{id}", material.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(material.getId().intValue()))
                    .andExpect(jsonPath("$.titulo").value("Calculo de varias variables"))
                    .andExpect(jsonPath("$.autor").value("James Stewart"))
                    .andExpect(jsonPath("$.estado").value("PRESTADO"));

            assertEquals("Calculo de varias variables",
                    materialRepository.findById(material.getId()).orElseThrow().getTitulo());
        }

        @Test
        void actualizarMaterialQueNoExisteDevuelve404() throws Exception {
            Map<String, Object> cuerpo = Map.of("titulo", "No importa", "autor", "Nadie", "tipo", "LIBRO");

            mockMvc.perform(put("/api/materiales/{id}", 999999)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("No existe el material con id 999999"));
        }

        @Test
        void actualizarConAutorVacioDevuelve400() throws Exception {
            Material material = guardarMaterial("Algebra lineal", EstadoMaterial.DISPONIBLE);
            Map<String, Object> cuerpo = Map.of("titulo", "Algebra lineal", "autor", "", "tipo", "LIBRO");

            mockMvc.perform(put("/api/materiales/{id}", material.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(cuerpo)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("El autor es obligatorio"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/materiales/{id}")
    class Eliminar {

        @Test
        void eliminarMaterialDisponibleDevuelve204YYaNoExiste() throws Exception {
            Material material = guardarMaterial("Libro para borrar", EstadoMaterial.DISPONIBLE);

            mockMvc.perform(delete("/api/materiales/{id}", material.getId()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/materiales/{id}", material.getId()))
                    .andExpect(status().isNotFound());
            assertFalse(materialRepository.existsById(material.getId()));
        }

        @Test
        void eliminarMaterialPrestadoDevuelve400() throws Exception {
            Material material = guardarMaterial("Libro prestado", EstadoMaterial.PRESTADO);

            mockMvc.perform(delete("/api/materiales/{id}", material.getId()))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("No se puede eliminar un material prestado o apartado"));
        }

        // DEF-01: antes respondía 500 porque la base de datos no deja borrar un material con préstamos
        @Test
        void eliminarMaterialConHistorialDePrestamosDevuelve400() throws Exception {
            Usuario laura = usuarioRepository.save(new Usuario("Laura Gomez",
                    "laura." + System.nanoTime() + "@uniempresarial.edu.co", "ESTUDIANTE"));
            Material material = guardarMaterial("Libro con historial", EstadoMaterial.DISPONIBLE);
            Prestamo yaDevuelto = new Prestamo(laura, material, LocalDate.now().minusDays(10), LocalDate.now().minusDays(2));
            yaDevuelto.setActivo(false);
            yaDevuelto.setFechaDevolucion(LocalDate.now().minusDays(3));
            prestamoRepository.save(yaDevuelto);

            mockMvc.perform(delete("/api/materiales/{id}", material.getId()))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.error").value("No se puede eliminar un material que tiene préstamos registrados"));

            assertTrue(materialRepository.existsById(material.getId()));
        }
    }
}
