-- Datos de prueba para las pruebas de aceptación del caso de uso Reservar.
-- Ejecutar en la BD de UCHoteles después de desplegar la aplicación
-- (las tablas las crea EclipseLink al desplegar).
INSERT INTO Hoteles (nombre, direc, localid, categ)
VALUES ('Hotel Sardinero', 'Plaza de Italia 1', 'Santander', 'FOUR_STARS');

INSERT INTO Habitaciones (tipo, precio, totalHab, Hotel_FK)
SELECT 'INDIVIDUAL', 50, 5, id FROM Hoteles WHERE nombre = 'Hotel Sardinero';

INSERT INTO Habitaciones (tipo, precio, totalHab, Hotel_FK)
SELECT 'DOBLE', 80, 10, id FROM Hoteles WHERE nombre = 'Hotel Sardinero';
