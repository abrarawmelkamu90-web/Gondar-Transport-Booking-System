package transportmanagmentsystem;

import java.util.List;

public abstract class Vehicle implements Bookable {
    private String plateNumber;
    private String route;
    private double basePrice;
    private int totalSeats;
    private boolean[] seats;

    public Vehicle(String plateNumber, String route, double basePrice, int totalSeats) {
        this.plateNumber = plateNumber;
        this.route = route;
        this.basePrice = basePrice;
        this.totalSeats = totalSeats;
        this.seats = new boolean[totalSeats];
    }

    public abstract double calculateFare();
    public abstract String getVehicleType();

    public String getPlateNumber() { return plateNumber; }
    public String getRoute() { return route; }
    public double getBasePrice() { return basePrice; }
    public int getTotalSeats() { return totalSeats; }

    public int getAvailableSeatsCount() {
        int count = 0;
        for (boolean booked : seats) {
            if (!booked) count++;
        }
        return count;
    }

    @Override
    public boolean isSeatBooked(int seatNumber) {
        if (seatNumber < 1 || seatNumber > totalSeats) return true;
        return seats[seatNumber - 1];
    }

    public void setSeatBookedFromDB(int seatNumber, boolean status) {
        if (seatNumber >= 1 && seatNumber <= totalSeats) {
            seats[seatNumber - 1] = status;
        }
    }

    @Override
    public String bookSeat(int seatNumber, String passengerName) throws SeatBookingException {
        return bookSeat(seatNumber, passengerName, "Regular");
    }

    @Override
    public String bookSeat(int seatNumber, String passengerName, String passengerType) throws SeatBookingException {
        if (passengerName == null || passengerName.trim().isEmpty()) {
            throw new SeatBookingException("Please enter the passenger's full name!");
        }
        if (seatNumber < 1 || seatNumber > totalSeats) {
            throw new SeatBookingException("Invalid seat number selected!");
        }
        if (seats[seatNumber - 1]) {
            throw new SeatBookingException("Seat #" + seatNumber + " is already booked!");
        }

        seats[seatNumber - 1] = true;

        double finalFare = calculateFare();
        double discount = 0.0;

        if ("Student (20% Off)".equals(passengerType)) {
            discount = finalFare * 0.20;
        } else if ("Child (50% Off)".equals(passengerType)) {
            discount = finalFare * 0.50;
        }
        finalFare -= discount;

        return "======================================\n" +
               "   GONDAR TRANSPORT TICKET RECEIPT\n" +
               "======================================\n" +
               "Passenger : " + passengerName.toUpperCase() + "\n" +
               "Category  : " + passengerType + "\n" +
               "Vehicle   : " + getVehicleType() + " [" + plateNumber + "]\n" +
               "Route     : " + route + "\n" +
               "Seat No.  : #" + seatNumber + "\n" +
               "--------------------------------------\n" +
               "Base Fare : " + String.format("%.2f", calculateFare()) + " ETB\n" +
               "Discount  : -" + String.format("%.2f", discount) + " ETB\n" +
               "TOTAL PAID: " + String.format("%.2f", finalFare) + " ETB\n" +
               "======================================\n";
    }

    @Override
    public String bookSeat(List<Integer> seatNumbers, String familyHeadName, int adultCount, int childCount) throws SeatBookingException {
        return bookSeat(seatNumbers, familyHeadName, adultCount, childCount, "Cash", "N/A");
    }

    @Override
    public String bookSeat(List<Integer> seatNumbers, String familyHeadName, int adultCount, int childCount, String paymentMethod, String accountNumber) throws SeatBookingException {
        if (familyHeadName == null || familyHeadName.trim().isEmpty()) {
            throw new SeatBookingException("Please enter the parent/group leader's full name!");
        }
        if (seatNumbers == null || seatNumbers.isEmpty()) {
            throw new SeatBookingException("Please select at least one seat on the map!");
        }
        if (adultCount + childCount != seatNumbers.size()) {
            throw new SeatBookingException("Total adults + children must equal selected seats (" + seatNumbers.size() + ")!");
        }

        for (int seatNum : seatNumbers) {
            if (seatNum < 1 || seatNum > totalSeats || seats[seatNum - 1]) {
                throw new SeatBookingException("Seat #" + seatNum + " is no longer available!");
            }
        }

        StringBuilder seatListStr = new StringBuilder();
        for (int seatNum : seatNumbers) {
            seats[seatNum - 1] = true;
            seatListStr.append("#").append(seatNum).append(" ");
        }

        double singleFare = calculateFare();
        double adultTotal = adultCount * singleFare;
        double childTotal = childCount * (singleFare * 0.50);
        double grandTotal = adultTotal + childTotal;

        String paymentLine = "Cash".equals(paymentMethod)
                ? "Paid Via   : Cash\n"
                : "Paid Via   : " + paymentMethod + " (" + accountNumber + ")\n";

        return "======================================\n" +
               "  GONDAR TRANSPORT FAMILY/GROUP TICKET\n" +
               "======================================\n" +
               "Booked By  : " + familyHeadName.toUpperCase() + " (Father/Head)\n" +
               "Vehicle    : " + getVehicleType() + " [" + plateNumber + "]\n" +
               "Route      : " + route + "\n" +
               "Seats (" + seatNumbers.size() + ")  : " + seatListStr.toString().trim() + "\n" +
               "--------------------------------------\n" +
               "Adults (" + adultCount + ")  : " + String.format("%.2f", adultTotal) + " ETB\n" +
               "Children(" + childCount + ") : " + String.format("%.2f", childTotal) + " ETB (50% Off)\n" +
               paymentLine +
               "TOTAL PAID : " + String.format("%.2f", grandTotal) + " ETB\n" +
               "======================================\n";
    }
}