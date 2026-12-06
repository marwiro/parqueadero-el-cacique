package utils;

import entities.VehicleType;
import exceptions.InvalidPlateException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class PlateValidator {

    // FORMATOS DE PLACA
    private static final Pattern CAR_PLATE = Pattern.compile("[A-Z]{3}[0-9]{3}");
    private static final Pattern MOTORCYCLE_PLATE = Pattern.compile("[A-Z]{3}[0-9]{2}[A-Z]");

    // CONSTRUCTOR PRIVADO
    private PlateValidator() {
    }

    // QUITAR GUIONES Y ESPACIOS, EN MAYUSCULA
    public static String normalize(String rawPlate) {
        if (rawPlate == null) {
            return "";
        }
        return rawPlate.replaceAll("[\\s\\u00A0-]", "").toUpperCase(Locale.ROOT);
    }

    // VALIDAR PLACA SEGUN EL TIPO
    public static String validate(String rawPlate, VehicleType type) throws InvalidPlateException {
        String plate = normalize(rawPlate);
        if (plate.isEmpty()) {
            throw new InvalidPlateException("Escriba la placa del vehículo.");
        }
        Pattern pattern = type.usesMotorcycleSpot() ? MOTORCYCLE_PLATE : CAR_PLATE;
        if (!pattern.matcher(plate).matches()) {
            String example = type.usesMotorcycleSpot() ? "tres letras, dos números y una letra (ABC12D)"
                    : "tres letras y tres números (ABC123)";
            throw new InvalidPlateException("La placa " + plate + " no es válida para " + type.getLabel().toLowerCase()
                    + ". Debe tener " + example + ".");
        }
        return plate;
    }
}
