package es.unican.ps.uchoteles.daoLayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.unican.ps.uchoteles.common.exceptions.DataAccessException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;

/**
 * Prueba unitaria de ReservasDAO.habitacionesReservadas aislando el EntityManager con Mockito.
 */
@ExtendWith(MockitoExtension.class)
class ReservasDAOTest {

    private static final Long ID_HABITACION = 10L;
    private static final LocalDate ENTRADA = LocalDate.of(2027, 3, 10);
    private static final LocalDate SALIDA = LocalDate.of(2027, 3, 15);

    @Mock
    private EntityManager em;

    @Mock
    private TypedQuery<Number> query;

    @InjectMocks
    private ReservasDAO sut;

    @BeforeEach
    void setUp() {
        when(em.createNamedQuery("Reserva.habitacionesReservadas", Number.class)).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
    }

    @Test
    void devuelveLasHabitacionesReservadas() {
        when(query.getSingleResult()).thenReturn(3L);

        assertEquals(3, sut.habitacionesReservadas(ID_HABITACION, ENTRADA, SALIDA));
        verify(query).setParameter("idHabitacion", ID_HABITACION);
        verify(query).setParameter("fechaEntrada", ENTRADA);
        verify(query).setParameter("fechaSalida", SALIDA);
    }

    @Test
    void sinReservasDevuelveCero() {
        when(query.getSingleResult()).thenReturn(null);

        assertEquals(0, sut.habitacionesReservadas(ID_HABITACION, ENTRADA, SALIDA));
    }

    @Test
    void errorDeBaseDeDatosLanzaDataAccessException() {
        when(query.getSingleResult()).thenThrow(new PersistenceException("BD caída"));

        assertThrows(DataAccessException.class,
                () -> sut.habitacionesReservadas(ID_HABITACION, ENTRADA, SALIDA));
    }
}
