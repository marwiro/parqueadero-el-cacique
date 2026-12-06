# Parqueadero El Cacique

Parcial final de Programación II, Universidad Popular del Cesar. Aplicación de escritorio en JavaFX (Java 21) para administrar un parqueadero con temática de Diomedes Díaz, "El Cacique de La Junta". Los puestos se dibujan como discos de vinilo.

## Cómo ejecutarlo

Requiere JDK 21.

```powershell
.\mvnw.cmd javafx:run
```

Para correr las pruebas:

```powershell
.\mvnw.cmd test
```

## Estructura

| Carpeta | Contenido |
|---|---|
| `src/entities` | Vehículos (`Vehicle`, `Car`, `Pickup`, `Motorcycle`), `Ticket`, `Bill` |
| `src/exceptions` | Excepciones propias del parqueadero |
| `src/utils` | Fechas, placas y formato de dinero |
| `src/repositories` | Lectura y escritura de `tickets.csv`, `errores.log` y cierres |
| `src/services` | Cálculo de tarifas y lógica del parqueadero |
| `src/views` | Pantalla en JavaFX (solo código, sin FXML) |
| `test` | Pruebas JUnit 5 |

## Archivos que genera (carpeta `datos/`)

- `tickets.csv`: recibos, se actualiza en cada operación.
- `errores.log`: líneas dañadas del CSV.
- `cierre_AAAA-MM-DD.txt`: cierre de caja del día.
