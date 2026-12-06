# Parqueadero del Cacique de Temu

Parcial final de Programación II, Universidad Popular del Cesar. Aplicación de escritorio en JavaFX (Java 21) para administrar un parqueadero. Los puestos se muestran como tarjetas de producto ("Disponible" y "Agotado") y la pantalla imita una tienda en línea en naranja y blanco. Es una parodia hecha para el curso, sin relación con ninguna marca.

## Cómo ejecutarlo

Requiere JDK 21.

```powershell
.\mvnw.cmd javafx:run
```

Para correr las pruebas:

```powershell
.\mvnw.cmd test
```

## Cómo se usa

- **Entrada:** toque una tarjeta "Disponible" o llene el formulario y pulse Enter.
- **Salida:** toque una tarjeta "Agotado" (ocupada), una fila de la tabla o use el buscador de placa del encabezado. La cuenta aparece sola; luego pulse "Cobrar y dar salida".
- **Hora:** por defecto usa la del computador; se puede quitar la marca para escribirla a mano.
- **Resumen de ganancias:** segunda pestaña con totales y cuatro gráficas.
- **Ejemplo de 10 meses:** el botón "Ver ejemplo de 10 meses" crea datos al azar en `datos-demo/` sin tocar los datos reales.

## Estructura

| Carpeta | Contenido |
|---|---|
| `src/entities` | Vehículos (`Vehicle`, `Car`, `Pickup`, `Motorcycle`), `Ticket`, `Bill`, `Summary` |
| `src/exceptions` | Excepciones propias del parqueadero |
| `src/utils` | Fechas, placas, dinero y frases |
| `src/repositories` | Lectura y escritura de `tickets.csv`, `errores.log` y cierres |
| `src/services` | Cálculo de tarifas, resumen, datos de ejemplo y lógica del parqueadero |
| `src/views` | Pantalla en JavaFX (solo código, sin FXML) |
| `test` | Pruebas JUnit 5 |

## Archivos que genera (carpeta `datos/`)

- `tickets.csv`: recibos, se actualiza en cada operación.
- `errores.log`: líneas dañadas del CSV.
- `cierre_AAAA-MM-DD.txt`: cierre de caja del día.

## Datos del ejemplo

El generador usa cifras públicas como referencia: el 63 % del parque automotor colombiano son motos (RUNT, 2025), la demanda de parqueo sube desde las 6 a. m. con pico entre 8 y 10 a. m., y martes y viernes son los días de más movimiento (Be Parking). Las placas, horas y tiempos son aleatorios.
