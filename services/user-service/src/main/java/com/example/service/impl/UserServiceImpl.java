package com.example.service.impl;

import com.example.exception.UserNotFoundException;
import com.example.model.User;
import com.example.payload.dto.KeycloakUserDto;
import com.example.repository.UserRepository;
import com.example.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final KeycloakService keycloakService;

    @Override
    public User createUser(User user) {
        return userRepository.save(user);
    }

    @Override
    public User getUserById(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(
                "Không tìm thấy user với id: " + id));
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public void deleteUser(Long id) {
        // Kiểm tra tồn tại trước khi xoá
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException("Không tìm thấy user với id: " + id);
        }
        userRepository.deleteById(id);
        log.info("Đã xoá user id={}", id);
    }

    @Override
    public User updateUser(Long id, User updatedData) {
        User existing = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(
                "Không tìm thấy user với id: " + id));

        existing.setFullName(updatedData.getFullName());
        existing.setEmail(updatedData.getEmail());
        existing.setRole(updatedData.getRole());
        existing.setPhone(updatedData.getPhone());

        return userRepository.save(existing);
    }

    @Override
    public User getUserByJwtToken(String jwtToken) {
        // fetchUserByJwtToken sẽ ném KeycloakException nếu token không hợp lệ
        KeycloakUserDto userDto = keycloakService.fetchUserByJwtToken(jwtToken);

        User user = userRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(userDto.getEmail()).orElse(null);
        if (user == null) {
            throw new UserNotFoundException(
                "Không tìm thấy user với email: " + userDto.getEmail());
        }
        return user;
    }
    @Override
    public User getUserByEmail(String email) {
        User user = userRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(email).orElse(null);
        if (user == null) {
            throw new UserNotFoundException("Không tìm thấy user với email: " + email);
        }
        return user;
    }
}
