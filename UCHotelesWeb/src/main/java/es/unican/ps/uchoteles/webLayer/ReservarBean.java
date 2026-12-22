package es.unican.ps.uchoteles.webLayer;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import es.unican.ps.uchoteles.common.businessLayer.IConsultaHoteles;
import es.unican.ps.uchoteles.common.businessLayer.IGestionReservas;
import es.unican.ps.uchoteles.common.domain.DatosCliente;
import es.unican.ps.uchoteles.common.domain.DatosPago;
import es.unican.ps.uchoteles.common.domain.DisponibilidadHabitacion;
import es.unican.ps.uchoteles.common.domain.Hotel;
import es.unican.ps.uchoteles.common.domain.Reserva;
import es.unican.ps.uchoteles.common.domain.TipoHabitacion;
import es.unican.ps.uchoteles.common.domain.TipoTarjeta;
import es.unican.ps.uchoteles.common.exceptions.DataAccessException;
import es.unican.ps.uchoteles.common.exceptions.HabitacionNoDisponibleException;
import es.unican.ps.uchoteles.common.exceptions.ReservaCaducadaException;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

/**
 * Bean del caso de uso Reservar. Es de sesión porque guarda el estado de la
 * reserva en curso (hotel, fechas, selección) entre las páginas:
 * index → listaHoteles → disponibilidad → datosReserva → confirmacion.
 *
 * <p>Cada método de acción devuelve la página siguiente, o null para quedarse
 * en la misma mostrando el mensaje de error.</p>
 */
@Named
@SessionScoped
public class ReservarBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final String ERROR_BD = "Error en acceso a datos";

    @EJB
    private IConsultaHoteles consultaHoteles;

    @EJB
    private IGestionReservas gestionReservas;

    private String nombre;
    private String localidad;
    private LocalDate fechaEntrada;
    private LocalDate fechaSalida;
    private List<Hotel> hoteles = new ArrayList<>();
    private Hotel hotel;
    private List<DisponibilidadHabitacion> disponibilidad = new ArrayList<>();
    private Map<TipoHabitacion, Integer> seleccion = new EnumMap<>(TipoHabitacion.class);
    private Reserva reserva;
    private DatosCliente cliente = new DatosCliente();
    private DatosPago pago = new DatosPago();

    /** Busca por nombre si se ha escrito; si no, por localidad. */
    public String buscar() {
        hoteles = new ArrayList<>();
        try {
            if (!vacio(nombre)) {
                Hotel h = consultaHoteles.buscarHotelPorNombre(nombre.trim());
                if (h == null) {
                    return error("Hotel no encontrado");
                }
                hoteles.add(h);
            } else if (!vacio(localidad)) {
                hoteles = consultaHoteles.buscarHotelesPorLocalidad(localidad.trim());
                if (hoteles.isEmpty()) {
                    return error("No existen hoteles para esa localidad");
                }
            } else {
                return error("Introduzca el nombre o la localidad del hotel");
            }
        } catch (DataAccessException e) {
            return error(ERROR_BD);
        }
        return "listaHoteles";
    }

    /** Consulta las habitaciones libres del hotel elegido entre las fechas introducidas. */
    public String verDisponibilidad(Hotel hotel) {
        if (!fechaEntrada.isBefore(fechaSalida)) {
            return error("La fecha de salida debe ser posterior a la de entrada");
        }
        this.hotel = hotel;
        try {
            disponibilidad = gestionReservas.consultarDisponibilidad(hotel.getId(), fechaEntrada,
                    fechaSalida);
        } catch (DataAccessException e) {
            return error(ERROR_BD);
        }
        boolean hayLibres = false;
        seleccion = new EnumMap<>(TipoHabitacion.class);
        for (DisponibilidadHabitacion d : disponibilidad) {
            seleccion.put(d.getTipo(), 0);
            hayLibres = hayLibres || d.getLibres() > 0;
        }
        if (!hayLibres) {
            return error("No hay disponibilidad, pruebe otras fechas");
        }
        return "disponibilidad";
    }

    /** Bloquea las habitaciones seleccionadas durante 10 minutos. */
    public String reservar() {
        boolean algunaSeleccionada = false;
        for (Integer n : seleccion.values()) {
            algunaSeleccionada = algunaSeleccionada || (n != null && n > 0);
        }
        if (!algunaSeleccionada) {
            return error("Seleccione al menos una habitación");
        }
        try {
            reserva = gestionReservas.bloquearHabitaciones(hotel.getId(), fechaEntrada, fechaSalida,
                    seleccion);
        } catch (HabitacionNoDisponibleException e) {
            return error(e.getMessage());
        } catch (DataAccessException e) {
            return error(ERROR_BD);
        }
        cliente = new DatosCliente();
        pago = new DatosPago();
        return "datosReserva";
    }

    /** Añade los datos del cliente y del pago y confirma la reserva bloqueada. */
    public String confirmar() {
        try {
            reserva = gestionReservas.confirmarReserva(reserva.getId(), cliente, pago);
        } catch (ReservaCaducadaException e) {
            return error(e.getMessage());
        } catch (DataAccessException e) {
            return error(ERROR_BD);
        }
        return "confirmacion";
    }

    /** Vuelve a la página principal empezando una búsqueda nueva. */
    public String volver() {
        nombre = null;
        localidad = null;
        fechaEntrada = null;
        fechaSalida = null;
        hoteles = new ArrayList<>();
        hotel = null;
        disponibilidad = new ArrayList<>();
        seleccion = new EnumMap<>(TipoHabitacion.class);
        reserva = null;
        return "index";
    }

    /** Valores del desplegable de tipo de tarjeta. */
    public TipoTarjeta[] getTiposTarjeta() {
        return TipoTarjeta.values();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String error(String mensaje) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, mensaje, null));
        return null;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getLocalidad() {
        return localidad;
    }

    public void setLocalidad(String localidad) {
        this.localidad = localidad;
    }

    public LocalDate getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(LocalDate fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public List<Hotel> getHoteles() {
        return hoteles;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public List<DisponibilidadHabitacion> getDisponibilidad() {
        return disponibilidad;
    }

    public Map<TipoHabitacion, Integer> getSeleccion() {
        return seleccion;
    }

    public Reserva getReserva() {
        return reserva;
    }

    public DatosCliente getCliente() {
        return cliente;
    }

    public DatosPago getPago() {
        return pago;
    }
}
