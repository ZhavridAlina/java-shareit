package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingResponseDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    private static final Sort SORT_BY_START_DESC = Sort.by(Sort.Direction.DESC, "start");

    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public BookingResponseDto create(Long userId, BookingDto bookingDto) {
        LocalDateTime now = LocalDateTime.now();
        if (!bookingDto.getEnd().isAfter(bookingDto.getStart())) {
            throw new ValidationException("End date must be after start date");
        }
        if (!bookingDto.getEnd().isAfter(now)) {
            throw new ValidationException("End date must be in the future");
        }
        User booker = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        Item item = itemRepository.findById(bookingDto.getItemId())
            .orElseThrow(() -> new NotFoundException("Item not found: " + bookingDto.getItemId()));

        if (!item.getAvailable()) {
            throw new ValidationException("Item is not available for booking");
        }
        if (item.getOwner().getId().equals(userId)) {
            throw new NotFoundException("Owner cannot book their own item");
        }

        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(bookingDto.getStart());
        booking.setEnd(bookingDto.getEnd());
        booking.setStatus(BookingStatus.WAITING);

        return BookingMapper.toBookingResponseDto(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingResponseDto approve(Long userId, Long bookingId, boolean approved) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found: " + bookingId));
        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ValidationException("Only the item owner can approve the booking");
        }
        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new ValidationException("Booking is already processed");
        }
        booking.setStatus(approved ? BookingStatus.APPROVED : BookingStatus.REJECTED);
        return BookingMapper.toBookingResponseDto(bookingRepository.save(booking));
    }

    @Override
    public BookingResponseDto getById(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new NotFoundException("Booking not found: " + bookingId));
        boolean isBooker = booking.getBooker().getId().equals(userId);
        boolean isOwner = booking.getItem().getOwner().getId().equals(userId);
        if (!isBooker && !isOwner) {
            throw new NotFoundException("Access denied to booking: " + bookingId);
        }
        return BookingMapper.toBookingResponseDto(booking);
    }

    @Override
    public List<BookingResponseDto> getAllByBooker(Long bookerId, BookingState state) {
        if (!userRepository.existsById(bookerId)) {
            throw new NotFoundException("User not found: " + bookerId);
        }
        LocalDateTime now = LocalDateTime.now();
        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository.findByBookerId(bookerId, SORT_BY_START_DESC);
            case CURRENT -> bookingRepository.findByBookerIdAndStartBeforeAndEndAfter(bookerId, now, now, SORT_BY_START_DESC);
            case PAST -> bookingRepository.findByBookerIdAndEndBefore(bookerId, now, SORT_BY_START_DESC);
            case FUTURE -> bookingRepository.findByBookerIdAndStartAfter(bookerId, now, SORT_BY_START_DESC);
            case WAITING -> bookingRepository.findByBookerIdAndStatus(bookerId, BookingStatus.WAITING, SORT_BY_START_DESC);
            case REJECTED -> bookingRepository.findByBookerIdAndStatus(bookerId, BookingStatus.REJECTED, SORT_BY_START_DESC);
        };
        return bookings.stream()
                        .map(BookingMapper::toBookingResponseDto)
                        .collect(Collectors.toList());
    }

    @Override
    public List<BookingResponseDto> getAllByOwner(Long ownerId, BookingState state) {
        if (!userRepository.existsById(ownerId)) {
            throw new NotFoundException("User not found: " + ownerId);
        }
        LocalDateTime now = LocalDateTime.now();
        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository.findByItemOwnerId(ownerId, SORT_BY_START_DESC);
            case CURRENT -> bookingRepository.findByItemOwnerIdAndStartBeforeAndEndAfter(ownerId, now, now, SORT_BY_START_DESC);
            case PAST -> bookingRepository.findByItemOwnerIdAndEndBefore(ownerId, now, SORT_BY_START_DESC);
            case FUTURE -> bookingRepository.findByItemOwnerIdAndStartAfter(ownerId, now, SORT_BY_START_DESC);
            case WAITING -> bookingRepository.findByItemOwnerIdAndStatus(ownerId, BookingStatus.WAITING, SORT_BY_START_DESC);
            case REJECTED -> bookingRepository.findByItemOwnerIdAndStatus(ownerId, BookingStatus.REJECTED, SORT_BY_START_DESC);
        };
        return bookings.stream()
                        .map(BookingMapper::toBookingResponseDto)
                        .collect(Collectors.toList());
    }
}
