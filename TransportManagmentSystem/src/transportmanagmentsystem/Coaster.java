 package transportmanagmentsystem;

public class Coaster extends Vehicle {
    public Coaster(String plateNumber, String route, double basePrice, int totalSeats) {
        super(plateNumber, route, basePrice, totalSeats);
    }

    @Override
    public double calculateFare() {
        return getBasePrice() + 15.0; // Includes 15 ETB terminal fee
    }

    @Override
    public String getVehicleType() {
        return "Coaster Bus";
    }
}