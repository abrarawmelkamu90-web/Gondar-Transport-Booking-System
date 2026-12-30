 package transportmanagmentsystem;

import java.util.List;

public interface Bookable {
    // 1. Existing: Single seat, regular price
    String bookSeat(int seatNumber, String passengerName) throws SeatBookingException;
    
    // 2. Existing: Single seat with discount category (UNCHANGED)
    String bookSeat(int seatNumber, String passengerName, String passengerType) throws SeatBookingException;
    
    // 3. Existing: Family / Group booking without account
    String bookSeat(List<Integer> seatNumbers, String familyHeadName, int adultCount, int childCount) throws SeatBookingException;

    // 4. NEW: Family / Group booking with Parent's Account Payment
    String bookSeat(List<Integer> seatNumbers, String familyHeadName, int adultCount, int childCount, String paymentMethod, String accountNumber) throws SeatBookingException;
    
    boolean isSeatBooked(int seatNumber);
}