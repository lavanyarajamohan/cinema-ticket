package uk.gov.dwp.uc.pairtest;

import java.util.Arrays;

import thirdparty.paymentgateway.TicketPaymentService;
import thirdparty.seatbooking.SeatReservationService;
import uk.gov.dwp.uc.pairtest.domain.TicketTypeRequest;
import uk.gov.dwp.uc.pairtest.exception.InvalidPurchaseException;

public class TicketServiceImpl implements TicketService {

	private static final int MAX_TICKETS = 25;
	private final TicketPaymentService paymentService;
	private final SeatReservationService reservationService;

	public TicketServiceImpl(TicketPaymentService paymentService, SeatReservationService reservationService) {
		this.paymentService = paymentService;
		this.reservationService = reservationService;
	}

	@Override
	public void purchaseTickets(Long accountId, TicketTypeRequest... ticketTypeRequest)
			throws InvalidPurchaseException {
		validateAccount(accountId);
		validateRequests(ticketTypeRequest);
		int totalAmount = calculateTotalAmount(ticketTypeRequest);
		int totalSeats = calculateSeats(ticketTypeRequest);
		paymentService.makePayment(accountId, totalAmount);
		reservationService.reserveSeat(accountId, totalSeats);
	}

	private void validateAccount(Long accountId) {
		if (accountId == null || accountId <= 0) {
			throw new IllegalArgumentException("Invalid AccountID");
		}
	}

	private void validateRequests(TicketTypeRequest[] requests) {
		if (requests == null || requests.length == 0) {
			throw new IllegalArgumentException("At least one request is required");
		}
		int totalTickets = Arrays.stream(requests).mapToInt(TicketTypeRequest::getNoOfTickets).sum();
		if (totalTickets == 0) {
			throw new IllegalArgumentException("The tickets must be greater than zero");
		}
		if (totalTickets > MAX_TICKETS) {
			throw new IllegalArgumentException("Cannot purchase more than " + MAX_TICKETS + " tickets");
		}
		int adults = Arrays.stream(requests).filter(r -> r.getTicketType() == TicketTypeRequest.Type.ADULT)
				.mapToInt(TicketTypeRequest::getNoOfTickets).sum();
		if (adults == 0) {
			throw new IllegalArgumentException("At least one adult ticket must be purchased for Infant");
		}
	}

	private int calculateTotalAmount(TicketTypeRequest[] requests) {
		return Arrays.stream(requests).mapToInt(r -> getPrice(r.getTicketType()) * r.getNoOfTickets()).sum();
	}

	private int calculateSeats(TicketTypeRequest[] requests) {
		return Arrays.stream(requests).filter(r -> r.getTicketType() != TicketTypeRequest.Type.INFANT)
				.mapToInt(TicketTypeRequest::getNoOfTickets).sum();
	}

	private int getPrice(TicketTypeRequest.Type type) {
		switch (type) {
		case INFANT:
			return 0;
		case CHILD:
			return 15;
		case ADULT:
			return 25;
		default:
			throw new IllegalArgumentException("Unknown ticket type: " + type);
		}
	}
}
