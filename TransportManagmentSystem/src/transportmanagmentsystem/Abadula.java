 package transportmanagmentsystem;

public class Abadula extends Vehicle {
    public Abadula(String plateNumber, String route, double basePrice, int totalSeats) {
        super(plateNumber, route, basePrice, totalSeats);
    }

    @Override
    public double calculateFare() {
        return getBasePrice() + 20.0; // Includes 20 ETB service fee
    }

    @Override
    public String getVehicleType() {
        return "Abadula Minibus";
    }
}