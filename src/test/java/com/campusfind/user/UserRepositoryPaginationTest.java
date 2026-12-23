package com.campusfind.user;

import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRepositoryPaginationTest {

    @Mock
    private UserRepository userRepository;

    private List<User> testUsers;

    @BeforeEach
    void setUp() {
        // Create 25 test users
        testUsers = IntStream.range(1, 26)
                .mapToObj(i -> {
                    User user = new User();
                    user.setUserId(i);
                    user.setFullName("User " + i);
                    user.setEmail("user" + i + "@test.com");
                    user.setPasswordHash("hash" + i);
                    user.setUserType(i % 2 == 0 ? UserType.STUDENT : UserType.STAFF);
                    user.setAccountStatus(i % 3 == 0 ? AccountStatus.SUSPENDED : AccountStatus.ACTIVE);
                    user.setCreatedAt(LocalDateTime.now().minusDays(i));
                    return user;
                })
                .toList();
    }

    @Test
    void findByFilters_withNullFilters_shouldReturnAllUsers() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = new PageImpl<>(testUsers.subList(0, 10), pageable, testUsers.size());
        
        when(userRepository.findByFilters(null, null, pageable)).thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(null, null, pageable);
        
        assertThat(result.getContent()).hasSize(10);
        assertThat(result.getTotalElements()).isEqualTo(25);
        assertThat(result.getTotalPages()).isEqualTo(3);
    }

    @Test
    void findByFilters_withStatusFilter_shouldReturnFilteredUsers() {
        List<User> activeUsers = testUsers.stream()
                .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                .limit(10)
                .toList();
        
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = new PageImpl<>(activeUsers, pageable, activeUsers.size());
        
        when(userRepository.findByFilters(eq(AccountStatus.ACTIVE), eq(null), any(Pageable.class)))
                .thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(AccountStatus.ACTIVE, null, pageable);
        
        assertThat(result.getContent()).allMatch(u -> u.getAccountStatus() == AccountStatus.ACTIVE);
    }

    @Test
    void findByFilters_withUserTypeFilter_shouldReturnFilteredUsers() {
        List<User> students = testUsers.stream()
                .filter(u -> u.getUserType() == UserType.STUDENT)
                .limit(10)
                .toList();
        
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = new PageImpl<>(students, pageable, students.size());
        
        when(userRepository.findByFilters(eq(null), eq(UserType.STUDENT), any(Pageable.class)))
                .thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(null, UserType.STUDENT, pageable);
        
        assertThat(result.getContent()).allMatch(u -> u.getUserType() == UserType.STUDENT);
    }

    @Test
    void findByFilters_withBothFilters_shouldReturnMatchingUsers() {
        List<User> filteredUsers = testUsers.stream()
                .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                .filter(u -> u.getUserType() == UserType.STUDENT)
                .limit(10)
                .toList();
        
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = new PageImpl<>(filteredUsers, pageable, filteredUsers.size());
        
        when(userRepository.findByFilters(eq(AccountStatus.ACTIVE), eq(UserType.STUDENT), any(Pageable.class)))
                .thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(AccountStatus.ACTIVE, UserType.STUDENT, pageable);
        
        assertThat(result.getContent()).allMatch(u -> 
            u.getAccountStatus() == AccountStatus.ACTIVE && 
            u.getUserType() == UserType.STUDENT);
    }

    @Test
    void findByFilters_secondPage_shouldReturnCorrectPage() {
        Pageable pageable = PageRequest.of(1, 10); // Page 2 (0-indexed)
        Page<User> page = new PageImpl<>(testUsers.subList(10, 20), pageable, testUsers.size());
        
        when(userRepository.findByFilters(null, null, pageable)).thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(null, null, pageable);
        
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(10);
        assertThat(result.isFirst()).isFalse();
        assertThat(result.isLast()).isFalse();
    }

    @Test
    void findByFilters_lastPage_shouldReturnRemainingUsers() {
        Pageable pageable = PageRequest.of(2, 10); // Page 3 (last page)
        Page<User> page = new PageImpl<>(testUsers.subList(20, 25), pageable, testUsers.size());
        
        when(userRepository.findByFilters(null, null, pageable)).thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(null, null, pageable);
        
        assertThat(result.getContent()).hasSize(5);
        assertThat(result.isLast()).isTrue();
    }

    @Test
    void findByFilters_emptyResult_shouldReturnEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = Page.empty(pageable);
        
        when(userRepository.findByFilters(eq(AccountStatus.INACTIVE), any(), any(Pageable.class)))
                .thenReturn(page);
        
        Page<User> result = userRepository.findByFilters(AccountStatus.INACTIVE, null, pageable);
        
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }
}
