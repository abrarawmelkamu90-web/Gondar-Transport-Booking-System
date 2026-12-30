 package transportmanagmentsystem;

public class Airplane extends Vehicle {
    private String seatClass;

    public Airplane(String plateNumber, String route, double basePrice, int totalSeats, String seatClass) {
        super(plateNumber, route, basePrice, totalSeats);
        this.seatClass = seatClass;
    }

    @Override
    public double calculateFare() {
        double airportTax = 450.0;
        if ("Business".equalsIgnoreCase(seatClass)) {
            return (getBasePrice() * 1.5) + airportTax;
        }
        return getBasePrice() + airportTax;
    }

    @Override
    public String getVehicleType() {
        return "Airplane (" + seatClass + ")";
    }
}