package ru.practicum.shareit.item;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingShortDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;
    private final ItemRequestRepository itemRequestRepository;

    @Override
    @Transactional
    public ItemDto add(Long userId, ItemDto itemDto) {
        User owner = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        if (itemDto.getRequestId() != null && !itemRequestRepository.existsById(itemDto.getRequestId())) {
            throw new NotFoundException("Request not found: " + itemDto.getRequestId());
        }
        Item item = ItemMapper.toItem(itemDto);
        item.setOwner(owner);
        return ItemMapper.toItemDto(itemRepository.save(item));
    }

    @Override
    @Transactional
    public ItemDto update(Long userId, Long itemId, ItemDto itemDto) {
        Item existing = itemRepository.findById(itemId)
            .orElseThrow(() -> new NotFoundException("Item not found: " + itemId));
        if (!existing.getOwner().getId().equals(userId)) {
            throw new NotFoundException("Item not found for user: " + itemId);
        }
        if (itemDto.getName() != null) {
            existing.setName(itemDto.getName());
        }
        if (itemDto.getDescription() != null) {
            existing.setDescription(itemDto.getDescription());
        }
        if (itemDto.getAvailable() != null) {
            existing.setAvailable(itemDto.getAvailable());
        }
        return ItemMapper.toItemDto(itemRepository.save(existing));
    }

    @Override
    public ItemWithBookingsDto getById(Long userId, Long itemId) {
        Item item = itemRepository.findById(itemId)
            .orElseThrow(() -> new NotFoundException("Item not found: " + itemId));
        ItemWithBookingsDto dto = ItemMapper.toItemWithBookingsDto(item);

        if (item.getOwner().getId().equals(userId)) {
            fillBookingDates(dto, itemId);
        }

        List<CommentDto> comments = commentRepository.findByItemId(itemId).stream()
            .map(ItemMapper::toCommentDto)
            .collect(Collectors.toList());
        dto.setComments(comments);
        return dto;
    }

    @Override
    public List<ItemWithBookingsDto> getAllByOwner(Long ownerId) {
        List<Item> items = itemRepository.findByOwnerId(ownerId);
        List<Long> itemIds = items.stream().map(Item::getId).collect(Collectors.toList());

        Sort sort = Sort.by(Sort.Direction.DESC, "start");
        List<Booking> bookings = bookingRepository.findByItemIdIn(itemIds, sort);
        Map<Long, List<Booking>> bookingsByItem = bookings.stream()
            .collect(Collectors.groupingBy(b -> b.getItem().getId()));

        List<Comment> comments = commentRepository.findByItemIdIn(itemIds);
        Map<Long, List<Comment>> commentsByItem = comments.stream()
            .collect(Collectors.groupingBy(c -> c.getItem().getId()));

        LocalDateTime now = LocalDateTime.now();
        return items.stream().map(item -> {
            ItemWithBookingsDto dto = ItemMapper.toItemWithBookingsDto(item);
            List<Booking> itemBookings = bookingsByItem.getOrDefault(item.getId(), Collections.emptyList());
            setBookingShortDtos(dto, itemBookings, now);

            List<CommentDto> commentDtos = commentsByItem.getOrDefault(item.getId(), Collections.emptyList())
                .stream().map(ItemMapper::toCommentDto).collect(Collectors.toList());
            dto.setComments(commentDtos);
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ItemDto> search(String text) {
        if (text.isBlank()) {
            return Collections.emptyList();
        }
        return itemRepository.search(text).stream()
            .map(ItemMapper::toItemDto)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CommentDto addComment(Long userId, Long itemId, CommentDto commentDto) {
        User author = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        Item item = itemRepository.findById(itemId)
            .orElseThrow(() -> new NotFoundException("Item not found: " + itemId));

        boolean hasCompletedBooking = bookingRepository.existsByBookerIdAndItemIdAndEndBeforeAndStatus(
            userId, itemId, LocalDateTime.now(), BookingStatus.APPROVED);
        if (!hasCompletedBooking) {
            throw new ValidationException("User has no completed booking for this item");
        }

        Comment comment = new Comment();
        comment.setText(commentDto.getText());
        comment.setItem(item);
        comment.setAuthor(author);
        comment.setCreated(LocalDateTime.now());
        return ItemMapper.toCommentDto(commentRepository.save(comment));
    }

    private void fillBookingDates(ItemWithBookingsDto dto, Long itemId) {
        Sort sort = Sort.by(Sort.Direction.DESC, "start");
        List<Booking> bookings = bookingRepository.findByItemId(itemId, sort);
        setBookingShortDtos(dto, bookings, LocalDateTime.now());
    }

    private void setBookingShortDtos(ItemWithBookingsDto dto, List<Booking> bookings, LocalDateTime now) {
        BookingShortDto last = bookings.stream()
            .filter(b -> b.getStatus() == BookingStatus.APPROVED && b.getStart().isBefore(now))
            .findFirst()
            .map(BookingMapper::toBookingShortDto)
            .orElse(null);

        BookingShortDto next = bookings.stream()
            .filter(b -> b.getStatus() == BookingStatus.APPROVED && b.getStart().isAfter(now))
            .reduce((a, b) -> a.getStart().isBefore(b.getStart()) ? a : b)
            .map(BookingMapper::toBookingShortDto)
            .orElse(null);

        dto.setLastBooking(last);
        dto.setNextBooking(next);
    }
}
