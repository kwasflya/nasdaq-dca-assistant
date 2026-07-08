package com.nasdaq.dca.service;

import com.nasdaq.dca.auth.CurrentUser;
import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.auth.JwtService;
import com.nasdaq.dca.dto.CreateUserRequest;
import com.nasdaq.dca.dto.LoginResponse;
import com.nasdaq.dca.dto.UpdateEmailRequest;
import com.nasdaq.dca.dto.UserAccountResponse;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.mapper.AppUserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserMapper appUserMapper;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(appUserMapper, jwtService);
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void shouldRejectCreateUserWhenCurrentUserIsNotAdmin() {
        CurrentUserContext.set(new CurrentUser(2L, "normal", false));

        assertThatThrownBy(() -> authService.createUser(request()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("只有管理员可以新增账户");
        verifyNoInteractions(appUserMapper);
    }

    @Test
    void shouldRejectDuplicateUsername() {
        CurrentUserContext.set(new CurrentUser(1L, "admin", true));
        when(appUserMapper.selectOne(any())).thenReturn(new AppUser());

        assertThatThrownBy(() -> authService.createUser(request()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("账号已存在");
    }

    @Test
    void shouldCreateEnabledNormalUserWithBcryptPassword() {
        CurrentUserContext.set(new CurrentUser(1L, "admin", true));
        when(appUserMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AppUser user = invocation.getArgument(0);
            user.setId(8L);
            return 1;
        }).when(appUserMapper).insert(any(AppUser.class));

        LoginResponse response = authService.createUser(request());

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserMapper).insert(captor.capture());
        AppUser saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("member01");
        assertThat(saved.getNickname()).isEqualTo("家庭成员");
        assertThat(saved.getEmail()).isEqualTo("member01@example.com");
        assertThat(saved.getEnabled()).isTrue();
        assertThat(saved.getAdminFlag()).isFalse();
        assertThat(saved.getPasswordHash()).isNotEqualTo("init123456");
        assertThat(saved.getPasswordHash()).startsWith("$2");
        assertThat(response.userId()).isEqualTo(8L);
        assertThat(response.username()).isEqualTo("member01");
        assertThat(response.adminFlag()).isFalse();
    }

    @Test
    void shouldRejectUserListWhenCurrentUserIsNotAdmin() {
        CurrentUserContext.set(new CurrentUser(2L, "normal", false));

        assertThatThrownBy(() -> authService.users())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("只有管理员可以查看账户列表");
        verifyNoInteractions(appUserMapper);
    }

    @Test
    void shouldListUsersWithoutPasswordHashForAdmin() {
        CurrentUserContext.set(new CurrentUser(1L, "admin", true));
        AppUser member = new AppUser();
        member.setId(8L);
        member.setUsername("member01");
        member.setNickname("家庭成员");
        member.setEmail("member01@example.com");
        member.setAdminFlag(false);
        member.setEnabled(true);
        member.setLastLoginAt(LocalDateTime.of(2026, 7, 8, 10, 0));
        member.setCreatedAt(LocalDateTime.of(2026, 7, 8, 9, 30));
        member.setPasswordHash("$2a$secret");
        when(appUserMapper.selectList(any())).thenReturn(List.of(member));

        List<UserAccountResponse> users = authService.users();

        assertThat(users).hasSize(1);
        UserAccountResponse response = users.get(0);
        assertThat(response.id()).isEqualTo(8L);
        assertThat(response.username()).isEqualTo("member01");
        assertThat(response.nickname()).isEqualTo("家庭成员");
        assertThat(response.email()).isEqualTo("member01@example.com");
        assertThat(response.adminFlag()).isFalse();
        assertThat(response.enabled()).isTrue();
        assertThat(response.lastLoginAt()).isEqualTo(LocalDateTime.of(2026, 7, 8, 10, 0));
        assertThat(response.createdAt()).isEqualTo(LocalDateTime.of(2026, 7, 8, 9, 30));
    }

    @Test
    void shouldUpdateCurrentUserEmail() {
        CurrentUserContext.set(new CurrentUser(8L, "member01", false));
        AppUser user = new AppUser();
        user.setId(8L);
        user.setUsername("member01");
        user.setNickname("家庭成员");
        user.setEmail("old@example.com");
        user.setAdminFlag(false);
        user.setEnabled(true);
        when(appUserMapper.selectById(8L)).thenReturn(user);
        UpdateEmailRequest request = new UpdateEmailRequest();
        request.setEmail("new@example.com");

        LoginResponse response = authService.updateEmail(request);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserMapper).updateById(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("new@example.com");
        assertThat(response.email()).isEqualTo("new@example.com");
    }

    private CreateUserRequest request() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("member01");
        request.setNickname("家庭成员");
        request.setEmail("member01@example.com");
        request.setPassword("init123456");
        return request;
    }
}
