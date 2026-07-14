package com.lightmall.user.service;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.PasswordUtils;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.dto.PasswordLoginDTO;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.model.vo.LoginVO;
import com.lightmall.user.service.impl.UserLoginServiceImpl;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UserLoginService 单元测试
 *
 * <p>测试场景(对齐计划"每完成一个模块都进行测试"):</p>
 * <ul>
 *   <li>密码登录: 正常 / 密码错误 / 账号不存在 / 账号禁用</li>
 *   <li>refreshToken: 正常刷新 / 无效 token / Redis 不一致</li>
 *   <li>logout: 加入黑名单 + 删除 refreshToken</li>
 * </ul>
 */
@DisplayName("用户登录服务单元测试")
@ExtendWith(MockitoExtension.class)
class UserLoginServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private SmsCodeService smsCodeService;
    @Mock
    private RedisService redisService;

    private JwtUtil jwtUtil;

    @InjectMocks
    private UserLoginServiceImpl loginService;

    /**
     * 初始化 MyBatis-Plus 的 lambda cache
     *
     * <p>LambdaQueryWrapper 在解析 User::getPhone 等方法引用时,需要 MyBatis-Plus 的
     * TableInfo 缓存。纯 Mockito 测试未加载 Spring 上下文,需手动初始化。</p>
     */
    @BeforeAll
    static void initMyBatisPlus() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
    }

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("test-secret-key-must-be-at-least-32-bytes-long");
        // 用反射注入 jwtUtil(因为 @RequiredArgsConstructor 注入)
        try {
            var field = UserLoginServiceImpl.class.getDeclaredField("jwtUtil");
            field.setAccessible(true);
            field.set(loginService, jwtUtil);
        } catch (Exception e) {
            fail("注入 jwtUtil 失败: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("密码登录 - 正常登录返回双 Token")
    void testLoginByPasswordSuccess() {
        User user = buildUser(10001L, "13800138000", "Abc@123456", 1);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.update(any(), any())).thenReturn(1);

        PasswordLoginDTO dto = new PasswordLoginDTO();
        dto.setPhone("13800138000");
        dto.setPassword("Abc@123456");

        LoginVO vo = loginService.loginByPassword(dto, "127.0.0.1");

        assertNotNull(vo.getAccessToken(), "accessToken 不应为空");
        assertNotNull(vo.getRefreshToken(), "refreshToken 不应为空");
        assertEquals(7200L, vo.getExpireIn(), "过期时间应为 7200 秒");
        assertEquals(10001L, vo.getUserInfo().getUserId(), "userId 应为 10001");
        assertEquals("138****8000", vo.getUserInfo().getPhone(), "手机号应脱敏");
        assertEquals("普通", vo.getUserInfo().getLevelName(), "level 0 应为 普通");

        // 验证 refreshToken 存入 Redis
        verify(redisService).set(eq(RedisConstants.USER_REFRESH_TOKEN + "10001"),
                anyString(), eq(RedisConstants.TTL_REFRESH_TOKEN), any());
    }

    @Test
    @DisplayName("密码登录 - 账号不存在抛 1004")
    void testLoginByPasswordUserNotFound() {
        when(userMapper.selectOne(any())).thenReturn(null);

        PasswordLoginDTO dto = new PasswordLoginDTO();
        dto.setPhone("13900000000");
        dto.setPassword("Abc@123456");

        BizException ex = assertThrows(BizException.class,
                () -> loginService.loginByPassword(dto, "127.0.0.1"));
        assertEquals(1004, ex.getCode(), "应抛 1004 账号不存在");
    }

    @Test
    @DisplayName("密码登录 - 密码错误抛 1005")
    void testLoginByPasswordWrongPassword() {
        User user = buildUser(10001L, "13800138000", "Abc@123456", 1);
        when(userMapper.selectOne(any())).thenReturn(user);

        PasswordLoginDTO dto = new PasswordLoginDTO();
        dto.setPhone("13800138000");
        dto.setPassword("WrongPassword1");

        BizException ex = assertThrows(BizException.class,
                () -> loginService.loginByPassword(dto, "127.0.0.1"));
        assertEquals(1005, ex.getCode(), "应抛 1005 密码错误");
    }

    @Test
    @DisplayName("密码登录 - 账号禁用抛 1006")
    void testLoginByPasswordDisabled() {
        User user = buildUser(10001L, "13800138000", "Abc@123456", 0);
        when(userMapper.selectOne(any())).thenReturn(user);

        PasswordLoginDTO dto = new PasswordLoginDTO();
        dto.setPhone("13800138000");
        dto.setPassword("Abc@123456");

        BizException ex = assertThrows(BizException.class,
                () -> loginService.loginByPassword(dto, "127.0.0.1"));
        assertEquals(1006, ex.getCode(), "应抛 1006 账号禁用");
    }

    @Test
    @DisplayName("refresh - 正常刷新返回新 Token 对")
    void testRefreshSuccess() {
        String refreshToken = jwtUtil.generateRefreshToken(10001L, "张三");
        when(redisService.get(RedisConstants.USER_REFRESH_TOKEN + "10001"))
                .thenReturn(refreshToken);
        when(userMapper.selectById(10001L)).thenReturn(buildUser(10001L, "13800138000", "x", 1));

        LoginVO vo = loginService.refresh(refreshToken);

        assertNotNull(vo.getAccessToken(), "新 accessToken 不应为空");
        assertNotNull(vo.getRefreshToken(), "新 refreshToken 不应为空");
        assertEquals("ACCESS", jwtUtil.getTokenType(vo.getAccessToken()),
                "新 accessToken 类型应为 ACCESS");
        assertEquals("REFRESH", jwtUtil.getTokenType(vo.getRefreshToken()),
                "新 refreshToken 类型应为 REFRESH");
        verify(redisService).set(eq(RedisConstants.USER_REFRESH_TOKEN + "10001"),
                anyString(), eq(RedisConstants.TTL_REFRESH_TOKEN), any());
    }

    @Test
    @DisplayName("refresh - 无效 token 抛 1007")
    void testRefreshInvalidToken() {
        BizException ex = assertThrows(BizException.class,
                () -> loginService.refresh("invalid.token.here"));
        assertEquals(1007, ex.getCode(), "应抛 1007 无效 refreshToken");
    }

    @Test
    @DisplayName("refresh - Redis 中 refreshToken 不一致抛 1007")
    void testRefreshRedisMismatch() {
        String refreshToken = jwtUtil.generateRefreshToken(10001L, "张三");
        when(redisService.get(RedisConstants.USER_REFRESH_TOKEN + "10001"))
                .thenReturn("different-token-in-redis");

        BizException ex = assertThrows(BizException.class,
                () -> loginService.refresh(refreshToken));
        assertEquals(1007, ex.getCode(), "应抛 1007 refreshToken 已失效");
    }

    @Test
    @DisplayName("logout - 加入黑名单并删除 refreshToken")
    void testLogout() {
        String accessToken = jwtUtil.generateAccessToken(10001L, "张三");
        Long remaining = jwtUtil.getRemainingExpiration(accessToken);

        loginService.logout(accessToken, 10001L);

        verify(redisService).set(eq(RedisConstants.TOKEN_BLACKLIST + accessToken),
                eq("1"), eq(remaining), any());
        verify(redisService).delete(RedisConstants.USER_REFRESH_TOKEN + "10001");
    }

    private User buildUser(Long id, String phone, String rawPassword, int status) {
        User user = new User();
        user.setId(id);
        user.setPhone(phone);
        user.setPhoneMasked(phone.substring(0, 3) + "****" + phone.substring(7));
        user.setPassword(PasswordUtils.encode(rawPassword));
        user.setNickname("测试用户");
        user.setAvatar("https://placeholder.co/200x200?text=test");
        user.setGender(1);
        user.setStatus(status);
        user.setLevel(0);
        user.setPoints(100);
        user.setGrowthValue(50);
        return user;
    }
}
