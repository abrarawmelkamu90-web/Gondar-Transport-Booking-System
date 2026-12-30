 package transportmanagmentsystem;

public class Bus extends Vehicle {
    public Bus(String plateNumber, String route, double basePrice, int totalSeats) {
        super(plateNumber, route, basePrice, totalSeats);
    }

    @Override
    public double calculateFare() {
        return getBasePrice() + 50.0; // Includes 50 ETB long-distance insurance fee
    }

    @Override
    public String getVehicleType() {
        return "Cross-Country Bus";
    }
}