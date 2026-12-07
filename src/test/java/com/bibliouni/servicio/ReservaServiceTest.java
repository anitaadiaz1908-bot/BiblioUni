package com.bibliouni.servicio;

import com.bibliouni.modelo.EstadoMaterial;
import com.bibliouni.modelo.EstadoReserva;
import com.bibliouni.modelo.Material;
import com.bibliouni.modelo.Reserva;
import com.bibliouni.modelo.Usuario;
import com.bibliouni.repositorio.MaterialRepository;
import com.bibliouni.repositorio.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de ReservaService (gancho innovador: lista de espera inteligente).
 * En la Unidad 2 este servicio quedó sin pruebas y JaCoCo lo mostraba casi en 0 %.
 */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private MaterialService materialService;
    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private ReservaService reservaService;

    private Usuario laura;
    private Usuario pedro;
    private Material libro;
    private Reserva reservaLaura;
    private Reserva reservaPedro;

    @BeforeEach
    void setUp() {
        laura = new Usuario("Laura Gómez", "laura@uniempresarial.edu.co", "ESTUDIANTE");
        laura.setId(1L);
        pedro = new Usuario("Pedro Ruiz", "pedro@uniempresarial.edu.co", "ESTUDIANTE");
        pedro.setId(2L);
        libro = new Material("Cien años de soledad", "Gabriel García Márquez", "LIBRO");
        libro.setId(5L);
        libro.setEstado(EstadoMaterial.PRESTADO);
        // Laura llegó primero a la fila y Pedro después
        reservaLaura = new Reserva(laura, libro, LocalDateTime.now().minusHours(5));
        reservaPedro = new Reserva(pedro, libro, LocalDateTime.now().minusHours(2));
    }

    // ---------- Anotarse en la lista ----------

    @Test
    void anotarseCuandoMaterialEstaPrestadoEntoncesQuedaEnEspera() {
        // Arrange
        when(usuarioService.buscarPorId(2L)).thenReturn(pedro);
        when(materialService.buscarPorId(5L)).thenReturn(libro);
        when(reservaRepository.existsByMaterialIdAndUsuarioIdAndEstado(5L, 2L, EstadoReserva.EN_ESPERA)).thenReturn(false);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Reserva reserva = reservaService.anotarseEnLista(2L, 5L);

        // Assert
        assertEquals(EstadoReserva.EN_ESPERA, reserva.getEstado());
        assertEquals(pedro, reserva.getUsuario());
        assertNotNull(reserva.getFechaReserva());
    }

    @Test
    void anotarseCuandoMaterialEstaDisponibleEntoncesLanzaReglaNegocio() {
        // Arrange
        libro.setEstado(EstadoMaterial.DISPONIBLE);
        when(usuarioService.buscarPorId(2L)).thenReturn(pedro);
        when(materialService.buscarPorId(5L)).thenReturn(libro);

        // Act
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> reservaService.anotarseEnLista(2L, 5L));

        // Assert
        assertEquals("El material está disponible, puede pedirlo prestado directamente", error.getMessage());
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void anotarseCuandoYaEstaEnLaFilaEntoncesLanzaReglaNegocio() {
        // Arrange
        when(usuarioService.buscarPorId(2L)).thenReturn(pedro);
        when(materialService.buscarPorId(5L)).thenReturn(libro);
        when(reservaRepository.existsByMaterialIdAndUsuarioIdAndEstado(5L, 2L, EstadoReserva.EN_ESPERA)).thenReturn(true);

        // Act + Assert
        assertThrows(ReglaNegocioException.class, () -> reservaService.anotarseEnLista(2L, 5L));
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    // ---------- Posición en la fila ----------

    @ParameterizedTest(name = "usuario {0} -> posición {1}")
    @CsvSource({
            "1, 1",   // Laura es la primera
            "2, 2",   // Pedro es el segundo
            "9, 0"    // alguien que no está en la fila
    })
    void consultarPosicionSegunElOrdenDeLlegada(long usuarioId, int posicionEsperada) {
        // Arrange
        when(reservaRepository.findByMaterialIdAndEstadoOrderByFechaReservaAsc(5L, EstadoReserva.EN_ESPERA))
                .thenReturn(List.of(reservaLaura, reservaPedro));

        // Act
        int posicion = reservaService.consultarPosicion(usuarioId, 5L);

        // Assert
        assertEquals(posicionEsperada, posicion);
    }

    // ---------- Cuando devuelven el material ----------

    @Test
    void asignarAlSiguienteCuandoNoHayNadieEnLaFilaEntoncesQuedaDisponible() {
        // Arrange
        when(reservaRepository.findByMaterialIdAndEstadoOrderByFechaReservaAsc(5L, EstadoReserva.EN_ESPERA))
                .thenReturn(List.of());

        // Act
        Optional<Reserva> resultado = reservaService.asignarAlSiguiente(libro);

        // Assert
        assertTrue(resultado.isEmpty());
        assertEquals(EstadoMaterial.DISPONIBLE, libro.getEstado());
        verify(materialRepository).save(libro);
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void asignarAlSiguienteCuandoHayFilaEntoncesApartaParaElPrimero() {
        // Arrange
        when(reservaRepository.findByMaterialIdAndEstadoOrderByFechaReservaAsc(5L, EstadoReserva.EN_ESPERA))
                .thenReturn(List.of(reservaLaura, reservaPedro));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Optional<Reserva> resultado = reservaService.asignarAlSiguiente(libro);

        // Assert
        assertTrue(resultado.isPresent());
        assertEquals(laura, resultado.get().getUsuario());
        assertEquals(EstadoReserva.NOTIFICADA, reservaLaura.getEstado());
        assertEquals(EstadoReserva.EN_ESPERA, reservaPedro.getEstado());
        assertEquals(EstadoMaterial.APARTADO, libro.getEstado());
        assertTrue(reservaLaura.getVenceApartado().isAfter(LocalDateTime.now().plusHours(47)));
    }

    // ---------- Vencimiento de las 48 horas ----------

    @Test
    void vencerApartadoCuandoPasaron48HorasEntoncesPasaAlSiguiente() {
        // Arrange
        LocalDateTime ahora = LocalDateTime.now();
        reservaLaura.setEstado(EstadoReserva.NOTIFICADA);
        reservaLaura.setVenceApartado(ahora.minusHours(1));
        when(reservaRepository.findFirstByMaterialIdAndEstado(5L, EstadoReserva.NOTIFICADA))
                .thenReturn(Optional.of(reservaLaura));
        when(reservaRepository.findByMaterialIdAndEstadoOrderByFechaReservaAsc(5L, EstadoReserva.EN_ESPERA))
                .thenReturn(List.of(reservaPedro));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        reservaService.vencerApartado(5L, ahora);

        // Assert
        assertEquals(EstadoReserva.VENCIDA, reservaLaura.getEstado());
        assertEquals(EstadoReserva.NOTIFICADA, reservaPedro.getEstado());
        assertEquals(EstadoMaterial.APARTADO, libro.getEstado());
    }

    @Test
    void vencerApartadoCuandoTodaviaEstaEnElPlazoEntoncesNoCambiaNada() {
        // Arrange
        LocalDateTime ahora = LocalDateTime.now();
        reservaLaura.setEstado(EstadoReserva.NOTIFICADA);
        reservaLaura.setVenceApartado(ahora.plusHours(10));
        when(reservaRepository.findFirstByMaterialIdAndEstado(5L, EstadoReserva.NOTIFICADA))
                .thenReturn(Optional.of(reservaLaura));

        // Act
        reservaService.vencerApartado(5L, ahora);

        // Assert
        assertEquals(EstadoReserva.NOTIFICADA, reservaLaura.getEstado());
        verify(reservaRepository, never()).save(any(Reserva.class));
    }
}
