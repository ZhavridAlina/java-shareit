package ru.practicum.shareit.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.model.User;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserStorage userStorage;

    @Override
    public UserDto create(UserDto userDto) {
        if (userStorage.existsByEmail(userDto.getEmail())) {
            throw new ConflictException("Email already in use: " + userDto.getEmail());
        }
        User user = UserMapper.toUser(userDto);
        return UserMapper.toUserDto(userStorage.save(user));
    }

    @Override
    public UserDto update(Long id, UserDto userDto) {
        User existing = userStorage.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found: " + id));
        if (userDto.getName() != null) {
            existing.setName(userDto.getName());
        }
        if (userDto.getEmail() != null) {
            if (userStorage.existsByEmailAndIdNot(userDto.getEmail(), id)) {
                throw new ConflictException("Email already in use: " + userDto.getEmail());
            }
            existing.setEmail(userDto.getEmail());
        }
        return UserMapper.toUserDto(userStorage.update(existing));
    }

    @Override
    public UserDto getById(Long id) {
        return userStorage.findById(id)
            .map(UserMapper::toUserDto)
            .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    @Override
    public List<UserDto> getAll() {
        return userStorage.findAll().stream()
            .map(UserMapper::toUserDto)
            .collect(Collectors.toList());
    }

    @Override
    public void delete(Long id) {
        userStorage.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found: " + id));
        userStorage.delete(id);
    }
}
