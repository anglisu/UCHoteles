package es.unican.ps.uchoteles.businessLayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import es.unican.ps.uchoteles.common.domain.Categoria;
import es.unican.ps.uchoteles.common.domain.DisponibilidadHabitacion;
import es.unican.ps.uchoteles.common.domain.EstadoReserva;
import es.unican.ps.uchoteles.common.domain.Habitacion;
import es.unican.ps.uchoteles.common.domain.Hotel;
import es.unican.ps.uchoteles.common.domain.Reserva;
import es.unican.ps.uchoteles.common.domain.ReservaTipoHabitacion;
import es.unican.ps.uchoteles.common.domain.TipoHabitacion;
import es.unican.ps.uchoteles.daoLayer.HotelesDAO;
import es.unican.ps.uchoteles.daoLayer.ReservasDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Prueba de integración de GestionReservas.consultarDisponibilidad con los DAO
 * reales (HotelesDAO y ReservasDAO) sobre una base de datos H2 en memoria.
 */
class GestionReservasIntegracionTest {

    private static final LocalDate DIA_10 = LocalDate.of(2027, 3, 10);
    private static final LocalDate DIA_12 = LocalDate.of(2027, 3, 12);
    private static final LocalDate DIA_14 = LocalDate.of(2027, 3, 14);
    private static final LocalDate DIA_15 = LocalDate.of(2027, 3, 15);
    private static final LocalDate DIA_17 = LocalDate.of(2027, 3, 17);

    private EntityManagerFactory emf;
    private EntityManager em;
    private GestionReservas sut;
    private Hotel hotel;

    @BeforeEach
    void setUp() throws Exception {
        emf = Persistence.createEntityManagerFactory("UCHotelesTestPU");
        em = emf.createEntityManager();

        HotelesDAO hotelesDAO = new HotelesDAO();
        ReservasDAO reservasDAO = new ReservasDAO();
        inyectar(hotelesDAO, "em", em);
        inyectar(reservasDAO, "em", em);
        sut = new GestionReservas();
        inyectar(sut, "hotelesDAO", hotelesDAO);
        inyectar(sut, "reservasDAO", reservasDAO);

        // Hotel con 5 dobles y 2 suites, y una reserva confirmada de 2 dobles del 10 al 15
        em.getTransaction().begin();
        hotel = new Hotel("Hotel Sardinero", "Plaza Italia 1", "Santander", Categoria.FOUR_STARS);
        hotel.addHabitacion(new Habitacion(TipoHabitacion.DOBLE, 80.0, 5));
        hotel.addHabitacion(new Habitacion(TipoHabitacion.SUITE, 200.0, 2));
        hotel = hotelesDAO.crearHotel(hotel);

        Reserva reserva = new Reserva(hotel, DIA_10, DIA_15, EstadoReserva.CONFIRMADA);
        reserva.addReservaTipoHabitacion(new ReservaTipoHabitacion(2, hotel.getHabitacion(TipoHabitacion.DOBLE)));
        reservasDAO.crearReserva(reserva);
        em.getTransaction().commit();
        em.clear();
    }

    @AfterEach
    void tearDown() {
        em.close();
        emf.close();
    }

    @Test
    void fechasQueSeSolapanDescuentanLasReservadas() {
        List<DisponibilidadHabitacion> res = sut.consultarDisponibilidad(hotel.getId(), DIA_12, DIA_14);

        assertEquals(2, res.size());
        assertEquals(3, libres(res, TipoHabitacion.DOBLE));
        assertEquals(2, libres(res, TipoHabitacion.SUITE));
    }

    @Test
    void fechasQueNoSeSolapanTienenTodoLibre() {
        List<DisponibilidadHabitacion> res = sut.consultarDisponibilidad(hotel.getId(), DIA_15, DIA_17);

        assertEquals(5, libres(res, TipoHabitacion.DOBLE));
        assertEquals(2, libres(res, TipoHabitacion.SUITE));
    }

    @Test
    void hotelInexistenteDevuelveListaVacia() {
        assertTrue(sut.consultarDisponibilidad(hotel.getId() + 1000, DIA_12, DIA_14).isEmpty());
    }

    private static int libres(List<DisponibilidadHabitacion> res, TipoHabitacion tipo) {
        return res.stream().filter(d -> d.getTipo() == tipo).findFirst().orElseThrow().getLibres();
    }

    private static void inyectar(Object destino, String campo, Object valor) throws Exception {
        Field f = destino.getClass().getDeclaredField(campo);
        f.setAccessible(true);
        f.set(destino, valor);
    }
}
