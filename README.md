# UCHoteles

Aplicación Jakarta EE para gestionar la reserva de habitaciones en una cadena hotelera.
Práctica 3 de Procesos de Ingeniería de Software (4º Grado en Ingeniería Informática, Universidad de Cantabria, curso 2026/27).

## Módulos Maven

| Módulo | Empaquetado | Contenido |
|---|---|---|
| `UCHotelesCommon` | `UCHotelesCommon.jar` (en `lib/` del EAR) | Entidades del dominio, DTO, interfaces de negocio y DAO, excepciones |
| `UCHotelesDAO` | `UCHotelesDAO.jar` (EJB) | `HotelesDAO`, `ReservasDAO` (JPA) |
| `UCHotelesBusiness` | `UCHotelesBusiness.jar` (EJB) | `GestionReservas`, `GestionHoteles` |
| `UCHotelesEAR` | `UCHoteles.ear` | Empaquetado de todo lo anterior (Figura 5 de la especificación) |
| `UCHotelesWeb` | `UCHotelesWeb.war` | Capa web (Jakarta Faces): caso de uso Reservar |

Paquetes según el diseño de la práctica 3.1:

- `es.unican.ps.uchoteles.common.domain`, `.common.businessLayer`, `.common.daoLayer`, `.common.exceptions`
- `es.unican.ps.uchoteles.businessLayer`
- `es.unican.ps.uchoteles.daoLayer`
- `es.unican.ps.uchoteles.webLayer`

## Estado

- **3.2 Capa de negocio**: implementada, con pruebas unitarias (JUnit 5 + Mockito) que aíslan la capa DAO y el `TimerService`.
- **3.3 Capa DAO**: entidades anotadas según el diseño de la BD, DAO con JPA sobre MySQL (recurso JDBC `jdbc/UCHoteles`), prueba unitaria de `ReservasDAO.habitacionesReservadas` y prueba de integración de `GestionReservas.consultarDisponibilidad`.
- **3.4 Capa web**: caso de uso Reservar con Jakarta Faces (`ReservarBean` y 5 Facelets) y una prueba de aceptación automatizada con Selenium (`ReservarIT`).
- 3.5 Seguridad: pendiente.

## Capa web (3.4)

Solo se implementa la funcionalidad de realizar una reserva, siguiendo el diseño del apartado 3.7.

| Vista | Contenido | Acción → siguiente vista |
|---|---|---|
| `index.xhtml` | Nombre o localidad del hotel | `buscar()` → `listaHoteles` |
| `listaHoteles.xhtml` | Fechas de entrada/salida y hoteles encontrados | `verDisponibilidad(hotel)` → `disponibilidad`; `volver()` → `index` |
| `disponibilidad.xhtml` | Tipos de habitación libres, precio y nº a reservar | `reservar()` → `datosReserva`; Volver → `listaHoteles` |
| `datosReserva.xhtml` | Importe total, datos del cliente y de la tarjeta | `confirmar()` → `confirmacion` |
| `confirmacion.xhtml` | Nº de reserva asignado | `volver()` → `index` |

- `ReservarBean` (`@Named`, `@SessionScoped`): guarda la reserva en curso entre las páginas e inyecta con `@EJB` `IConsultaHoteles` e `IGestionReservas`. Cada acción devuelve la vista siguiente, o `null` para quedarse en la misma mostrando el error en `h:messages` (hotel no encontrado, sin disponibilidad, habitación no disponible, bloqueo expirado, "Error en acceso a datos").
- Conversión y validación: fechas con `f:convertDateTime type="localDate"` (dd/mm/aaaa), nº de habitaciones con el conversor `jakarta.faces.Integer` y `f:validateLongRange`, y campos obligatorios con `required`.
- La aplicación queda en http://localhost:8080/UCHoteles/

### Prueba de aceptación con Selenium

`UCHotelesWeb/src/test/java/.../webLayer/ReservarIT.java` automatiza el flujo principal de Reservar:
busca "Hotel Sardinero", pide 1 habitación doble para 2 noches, comprueba el importe (160 €), rellena
los datos del cliente y del pago y comprueba que se muestra el nº de reserva.

1. Desplegar el EAR y cargar los datos de prueba: `UCHotelesWeb/src/test/resources/datos-prueba.sql`
   (en MySQL Workbench o `mysql -u <usuario> -p <bd> < datos-prueba.sql`).
2. En Eclipse, botón derecho sobre `ReservarIT` › Run As › JUnit Test (hace falta Chrome).

Termina en `IT` para que `mvn verify` no la ejecute, porque necesita el servidor arrancado.

## Compilar y probar

Requisitos: JDK 17 o superior y Maven 3.9.

```bash
mvn clean verify
```

Ejecuta las pruebas unitarias y genera `UCHotelesEAR/target/UCHoteles.ear`.

## Desplegar en GlassFish 7

Antes hay que crear en GlassFish el pool de conexiones a MySQL y el recurso JDBC `jdbc/UCHoteles`
(ver la "Guía de instalación de software para prácticas"). Las tablas se generan al desplegar.

```bash
asadmin start-domain
asadmin deploy UCHotelesEAR/target/UCHoteles.ear
```

O desde la consola de administración (http://localhost:4848) › Applications › Deploy.

## Integración continua

`.github/workflows/maven.yml` ejecuta `mvn -B verify` en cada push y pull request a `main` y guarda el `UCHoteles.ear` como artefacto de la ejecución.
