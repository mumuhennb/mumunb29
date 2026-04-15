package com.qingka.minimal.service;

import com.qingka.minimal.common.ApiHttpException;
import com.qingka.minimal.dao.UserDao;
import com.qingka.minimal.dto.ForgetPasswordResetReq;
import com.qingka.minimal.dto.LoginReq;
import com.qingka.minimal.dto.RegisterReq;
import com.qingka.minimal.dto.RegisterSendCodeReq;
import com.qingka.minimal.security.AuthRateLimitSvc;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.security.PasswordCodec;
import com.qingka.minimal.security.TokenBox;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AuthSvc {
    private static final String LOGIN_CODE_TYPE = "login_verify";
    private static final String REGISTER_CODE_TYPE = "register_verify";
    private static final String FORGET_CODE_TYPE = "reset_pass";
    private static final String LOG_TYPE_LOGIN = "\u767b\u5f55";
    private static final String LOG_TYPE_REGISTER = "\u6ce8\u518c";
    private static final String LOG_TYPE_FORGET_PASSWORD = "\u5fd8\u8bb0\u5bc6\u7801";
    private static final String LOG_TYPE_LOGIN_CODE = "\u767b\u5f55\u9a8c\u8bc1\u7801";
    private static final String LOG_TYPE_REGISTER_CODE = "\u6ce8\u518c\u9a8c\u8bc1\u7801";
    private static final String LOG_TYPE_FORGET_CODE = "\u91cd\u7f6e\u5bc6\u7801\u9a8c\u8bc1\u7801";
    private static final String LOG_TYPE_INVITE_REGISTER = "\u9080\u8bf7\u6ce8\u518c";
    private static final String INVITE_REGISTER_LOG_TYPE = "\u9080\u8bf7\u7801\u6ce8\u518c\u5546\u6237";
    private static final String LOGIN_CODE_SUBJECT = "\u767b\u5f55\u9a8c\u8bc1\u7801";
    private static final String REGISTER_CODE_SUBJECT = "\u6ce8\u518c\u9a8c\u8bc1\u7801";
    private static final String FORGET_CODE_SUBJECT = "\u91cd\u7f6e\u5bc6\u7801\u9a8c\u8bc1\u7801";

    private static final int CODE_EXPIRE_SECONDS = 300;
    private static final int CODE_SEND_COOLDOWN_SECONDS = 60;
    private static final int LOGIN_CAPTCHA_EXPIRE_SECONDS = 300;
    private static final int LOGIN_CAPTCHA_LENGTH = 4;
    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern QQ_DIGITS = Pattern.compile("^[1-9]\\d{4,10}$");
    private static final Pattern QQ_MAIL = Pattern.compile("^([1-9]\\d{4,10})@qq(?:\\.com)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern QQ_FUZZY = Pattern.compile("([1-9]\\d{4,10})");

    private final UserDao userDao;
    private final TokenBox tokenStore;
    private final PasswordCodec passwordCodec;
    private final AuthRateLimitSvc authRateLimitSvc;
    private final WangkeLogSvc wangkeLogSvc;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, LoginCaptchaTicket> loginCaptchaStore = new ConcurrentHashMap<>();

    public AuthSvc(
            UserDao userDao,
            TokenBox tokenStore,
            PasswordCodec passwordCodec,
            AuthRateLimitSvc authRateLimitSvc,
            WangkeLogSvc wangkeLogSvc
    ) {
        this.userDao = userDao;
        this.tokenStore = tokenStore;
        this.passwordCodec = passwordCodec;
        this.authRateLimitSvc = authRateLimitSvc;
        this.wangkeLogSvc = wangkeLogSvc;
    }

    public Map<String, String> login(LoginReq request) {
        String userName = request == null ? null : trim(request.getUserName());
        String password = request == null ? null : trim(request.getPassword());
        String vercode = request == null ? null : trim(request.getVercode());
        String captchaId = request == null ? null : trim(request.getCaptchaId());
        if (!StringUtils.hasText(userName) || !StringUtils.hasText(password)) {
            throw new RuntimeException("\u8d26\u53f7\u6216\u5bc6\u7801\u4e0d\u80fd\u4e3a\u7a7a");
        }
        authRateLimitSvc.checkLogin(currentClientIp(), userName);

        Map<String, Object> userRow = userDao.findByUserName(userName);
        if (userRow == null) {
            wangkeLogSvc.recordAction(0, LOG_TYPE_LOGIN, "\u767b\u5f55\u5931\u8d25\uff1a\u8d26\u53f7\u4e0d\u5b58\u5728 [" + userName + "]", "0");
            throw new RuntimeException("\u8d26\u53f7\u6216\u5bc6\u7801\u9519\u8bef");
        }

        Integer uid = toInt(userRow.get("uid"), 0);
        String dbPass = trim(text(userRow.get("pass")));
        if (!passwordCodec.matches(password, dbPass)) {
            wangkeLogSvc.recordAction(uid, LOG_TYPE_LOGIN, "\u767b\u5f55\u5931\u8d25\uff1a\u5bc6\u7801\u9519\u8bef", "0");
            throw new RuntimeException("\u8d26\u53f7\u6216\u5bc6\u7801\u9519\u8bef");
        }

        if (passwordCodec.needsUpgrade(dbPass)) {
            try {
                userDao.updatePasswordByUid(uid, passwordCodec.hash(password));
            } catch (Exception ignore) {
                // Keep login success path available even if hash upgrade fails this round.
            }
        }

        if (isLoginDigitVerifyEnabled()) {
            if (!StringUtils.hasText(vercode)) {
                throw new RuntimeException("\u8bf7\u8f93\u5165\u9a8c\u8bc1\u7801");
            }
            verifyLoginCaptcha(captchaId, vercode);
        }

        String account = text(userRow.get("user"));
        String email = text(userRow.get("email"));
        List<String> roles = userDao.findRoleKeysByUid(uid);
        if (roles == null || roles.isEmpty()) {
            roles = List.of("R_USER");
        }

        LoginSes session = new LoginSes(uid, account, email, roles);
        TokenBox.TokenPair tokenPair = tokenStore.issueTokens(session);
        if (tokenPair == null || !StringUtils.hasText(tokenPair.getToken()) || !StringUtils.hasText(tokenPair.getRefreshToken())) {
            throw new RuntimeException("登录失败，请稍后重试");
        }
        wangkeLogSvc.recordAction(uid, LOG_TYPE_LOGIN, "\u767b\u5f55\u6210\u529f", "0");

        return Map.of("token", tokenPair.getToken(), "refreshToken", tokenPair.getRefreshToken());
    }

    public Map<String, String> refresh(String refreshToken) {
        String normalizedToken = trim(refreshToken);
        if (!StringUtils.hasText(normalizedToken)) {
            throw new ApiHttpException(401, "刷新令牌不能为空");
        }

        TokenBox.TokenPair tokenPair = tokenStore.refreshTokens(normalizedToken);
        if (tokenPair == null || !StringUtils.hasText(tokenPair.getToken()) || !StringUtils.hasText(tokenPair.getRefreshToken())) {
            throw new ApiHttpException(401, "登录状态已过期，请重新登录");
        }

        return Map.of("token", tokenPair.getToken(), "refreshToken", tokenPair.getRefreshToken());
    }

    public void logout(HttpServletRequest request) {
        String token = extractBearerToken(request == null ? null : request.getHeader("Authorization"));
        if (!StringUtils.hasText(token)) {
            return;
        }

        LoginSes session = tokenStore.invalidateByAccessToken(token);
        if (session == null) {
            return;
        }

        Integer uid = session.getUserId();
        if (uid == null || uid <= 0) {
            return;
        }
        wangkeLogSvc.recordAction(uid, "\u9000\u51fa\u767b\u5f55", "\u9000\u51fa\u767b\u5f55\u6210\u529f", "0");
    }

    public Map<String, Object> sendLoginCode(RegisterSendCodeReq request) {
        authRateLimitSvc.checkLoginCaptcha(currentClientIp(), request == null ? null : request.getUser());
        return getLoginCaptcha();
    }

    public Map<String, Object> getLoginCaptcha() {
        if (!isLoginDigitVerifyEnabled()) {
            throw new RuntimeException("Login captcha is disabled");
        }
        authRateLimitSvc.checkLoginCaptcha(currentClientIp(), null);

        cleanupExpiredLoginCaptcha();

        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String captchaCode = randomCode(LOGIN_CAPTCHA_LENGTH);
        loginCaptchaStore.put(
                captchaId,
                new LoginCaptchaTicket(captchaCode, LocalDateTime.now().plusSeconds(LOGIN_CAPTCHA_EXPIRE_SECONDS))
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("captchaId", captchaId);
        response.put("captchaImage", buildCaptchaImageDataUri(captchaCode));
        response.put("expireSec", LOGIN_CAPTCHA_EXPIRE_SECONDS);
        return response;
    }

    public Map<String, Object> sendRegisterCode(RegisterSendCodeReq request) {
        ensureRegisterEnabled();
        if (!isRegisterVercodeEnabled()) {
            throw new RuntimeException("当前注册无需验证码");
        }

        String qq = normalizeQqUser(request == null ? null : request.getUser());
        authRateLimitSvc.checkRegisterSendCode(currentClientIp(), qq);
        if (qq == null) {
            throw new RuntimeException("\u8bf7\u8f93\u5165\u6b63\u786e\u7684QQ\u53f7");
        }
        if (userDao.countByUser(qq) > 0) {
            throw new RuntimeException("\u8be5\u8d26\u53f7\u5df2\u5b58\u5728");
        }
        return sendCodeInternal(qq, REGISTER_CODE_TYPE, REGISTER_CODE_SUBJECT, LOG_TYPE_REGISTER_CODE);
    }

    public Map<String, Object> sendForgetPasswordCode(RegisterSendCodeReq request) {
        String qq = normalizeQqUser(request == null ? null : request.getUser());
        authRateLimitSvc.checkForgetSendCode(currentClientIp(), qq);
        if (qq == null) {
            throw new RuntimeException("\u8bf7\u8f93\u5165\u6b63\u786e\u7684QQ\u53f7");
        }
        if (userDao.findByUserName(qq) == null) {
            throw new RuntimeException("\u8be5\u8d26\u53f7\u4e0d\u5b58\u5728");
        }
        return sendCodeInternal(qq, FORGET_CODE_TYPE, FORGET_CODE_SUBJECT, LOG_TYPE_FORGET_CODE);
    }

    public Map<String, Object> resetForgetPassword(ForgetPasswordResetReq request) {
        try {
            String qq = normalizeQqUser(request == null ? null : request.getUser());
            String pass = trim(request == null ? null : request.getPass());
            String vercode = trim(request == null ? null : request.getVercode());
            authRateLimitSvc.checkForgetReset(currentClientIp(), qq);
            if (qq == null || !StringUtils.hasText(pass) || !StringUtils.hasText(vercode)) {
                throw new RuntimeException("\u6240\u6709\u9879\u76ee\u4e0d\u80fd\u4e3a\u7a7a\uff0c\u8d26\u53f7\u5fc5\u987b\u4e3aQQ\u53f7");
            }
            if (pass.length() < PASSWORD_MIN_LENGTH) {
                throw new RuntimeException("\u5bc6\u7801\u6700\u5c11\u4e3a6\u4f4d\u6570");
            }

            Map<String, Object> userRow = userDao.findByUserName(qq);
            if (userRow == null) {
                throw new RuntimeException("\u8be5\u8d26\u53f7\u4e0d\u5b58\u5728");
            }

            String email = qq + "@qq.com";
            Map<String, Object> codeRow = userDao.findLatestEmailCode(email, FORGET_CODE_TYPE);
            if (codeRow == null) {
                throw new RuntimeException("\u8bf7\u5148\u83b7\u53d6\u9a8c\u8bc1\u7801");
            }

            String savedCode = trim(text(codeRow.get("f_c")));
            if (!StringUtils.hasText(savedCode) || !savedCode.equalsIgnoreCase(vercode)) {
                throw new RuntimeException("\u9a8c\u8bc1\u7801\u9519\u8bef");
            }
            if (!isWithinSeconds(codeRow.get("addtime"), CODE_EXPIRE_SECONDS)) {
                throw new RuntimeException("\u9a8c\u8bc1\u7801\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u53d1\u9001");
            }

            String hashedPass = passwordCodec.hash(pass);
            if (userDao.updatePasswordByUser(qq, hashedPass) <= 0) {
                throw new RuntimeException("\u5bc6\u7801\u91cd\u7f6e\u5931\u8d25");
            }

            Long eid = toLong(codeRow.get("eid"), null);
            if (eid != null && eid > 0) {
                userDao.markEmailCodeUsed(eid);
            }

            Integer uid = toInt(userRow.get("uid"), 0);
            wangkeLogSvc.recordAction(uid, LOG_TYPE_FORGET_PASSWORD, "\u91cd\u7f6e\u5bc6\u7801\u6210\u529f", "0");

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("user", qq);
            return response;
        } catch (RuntimeException ex) {
            wangkeLogSvc.recordAction(0, LOG_TYPE_FORGET_PASSWORD, "\u91cd\u7f6e\u5bc6\u7801\u5931\u8d25\uff1a" + safeMsg(ex.getMessage()), "0");
            throw ex;
        }
    }

    public Map<String, Object> register(RegisterReq request) {
        ensureRegisterEnabled();
        try {
            String name = trim(request == null ? null : request.getName());
            String pass = trim(request == null ? null : request.getPass());
            String yqm = trim(request == null ? null : request.getYqm());
            String vercode = trim(request == null ? null : request.getVercode());
            String qq = normalizeQqUser(request == null ? null : request.getUser());
            boolean needRegisterVercode = isRegisterVercodeEnabled();

            if (!StringUtils.hasText(name) || !StringUtils.hasText(pass) || !StringUtils.hasText(yqm) || qq == null) {
                throw new RuntimeException("\u6240\u6709\u9879\u76ee\u4e0d\u80fd\u4e3a\u7a7a\uff0c\u8d26\u53f7\u5fc5\u987b\u4e3aQQ\u53f7");
            }
            if (needRegisterVercode && !StringUtils.hasText(vercode)) {
                throw new RuntimeException("\u6240\u6709\u9879\u76ee\u4e0d\u80fd\u4e3a\u7a7a\uff0c\u8d26\u53f7\u5fc5\u987b\u4e3aQQ\u53f7");
            }
            if (pass.length() < PASSWORD_MIN_LENGTH) {
                throw new RuntimeException("\u5bc6\u7801\u6700\u5c11\u4e3a6\u4f4d\u6570");
            }
            if (userDao.countByUser(qq) > 0) {
                throw new RuntimeException("\u8be5\u8d26\u53f7\u5df2\u5b58\u5728");
            }
            if (userDao.countByName(name) > 0) {
                throw new RuntimeException("\u8be5\u6635\u79f0\u5df2\u5b58\u5728");
            }

            String email = qq + "@qq.com";
            if (needRegisterVercode) {
                Map<String, Object> codeRow = userDao.findLatestEmailCode(email, REGISTER_CODE_TYPE);
                if (codeRow == null) {
                    throw new RuntimeException("\u8bf7\u5148\u83b7\u53d6\u9a8c\u8bc1\u7801");
                }

                String savedCode = trim(text(codeRow.get("f_c")));
                if (!StringUtils.hasText(savedCode) || !savedCode.equalsIgnoreCase(vercode)) {
                    throw new RuntimeException("\u9a8c\u8bc1\u7801\u9519\u8bef");
                }
                if (!isWithinSeconds(codeRow.get("addtime"), CODE_EXPIRE_SECONDS)) {
                    throw new RuntimeException("\u9a8c\u8bc1\u7801\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u53d1\u9001");
                }

                Long eid = toLong(codeRow.get("eid"), null);
                if (eid != null && eid > 0) {
                    userDao.markEmailCodeUsed(eid);
                }
            }

            Map<String, Object> inviter = userDao.findByInviteCode(yqm);
            if (inviter == null) {
                throw new RuntimeException("\u9080\u8bf7\u7801\u4e0d\u5b58\u5728");
            }
            Integer inviterUid = toInt(inviter.get("uid"), null);
            BigDecimal inviterRate = parseDecimal(inviter.get("yqprice"));
            if (inviterUid == null || inviterRate == null) {
                throw new RuntimeException("\u5f53\u524d\u9080\u8bf7\u7801\u672a\u8bbe\u7f6e\u9080\u8bf7\u8d39\u7387");
            }

            String clientIp = wangkeLogSvc.resolveClientIp(currentRequest());
            String dayStart = LocalDate.now().atStartOfDay().format(DATE_TIME_FMT);
            int registerIpDayLimit = getRegisterIpDayLimit();
            if (registerIpDayLimit > 0) {
                long ipCount = userDao.countLogByTypeAndIpSince(INVITE_REGISTER_LOG_TYPE, clientIp, dayStart);
                if (ipCount >= registerIpDayLimit) {
                    throw new RuntimeException("\u540c\u4e00\u4e2aIP\u540c\u4e00\u5929\u6700\u591a\u53ea\u80fd\u6ce8\u518c" + registerIpDayLimit + "\u6b21");
                }
            }

            String newInviteCode = generateUniqueInviteCode(5);
            String hashedPass = passwordCodec.hash(pass);
            Integer newUid = userDao.insertRegisterUser(inviterUid, qq, hashedPass, name, inviterRate, newInviteCode, email, nowText());
            if (newUid == null || newUid <= 0) {
                throw new RuntimeException("\u6ce8\u518c\u5931\u8d25\uff08\u6570\u636e\u5e93\u5199\u5165\u5931\u8d25\uff09");
            }

            wangkeLogSvc.recordAction(inviterUid, LOG_TYPE_INVITE_REGISTER, "\u6210\u529f\u9080\u8bf7\u7528\u6237\u6ce8\u518c\uff1a[" + name + "](" + qq + ")", "0");
            wangkeLogSvc.recordAction(inviterUid, INVITE_REGISTER_LOG_TYPE, "\u9080\u8bf7\u7528\u6237[" + name + "](" + qq + ")\u5b8c\u6210\u6ce8\u518c", "0");
            wangkeLogSvc.recordAction(newUid, LOG_TYPE_REGISTER, "\u6ce8\u518c\u6210\u529f", "0");

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("uid", newUid);
            response.put("user", qq);
            response.put("name", name);
            return response;
        } catch (RuntimeException ex) {
            wangkeLogSvc.recordAction(0, LOG_TYPE_REGISTER, "\u6ce8\u518c\u5931\u8d25\uff1a" + safeMsg(ex.getMessage()), "0");
            throw ex;
        }
    }

    private MailSendResult sendEmailByPool(String to, String subject, String html) {
        List<Map<String, Object>> accounts = userDao.listEmailAccounts();
        if (accounts == null || accounts.isEmpty()) {
            return MailSendResult.fail("\u672a\u914d\u7f6e\u53ef\u7528\u90ae\u7bb1\u8d26\u53f7");
        }

        String lastError = "\u65e0\u53ef\u7528\u90ae\u7bb1\u8d26\u53f7";
        for (Map<String, Object> account : accounts) {
            Long accountId = toLong(account.get("id"), null);
            if (accountId == null || accountId <= 0) {
                continue;
            }
            if (!cooldownOk(account.get("cooldown_until"))) {
                lastError = "\u90ae\u7bb1\u8d26\u53f7\u51b7\u5374\u4e2d";
                continue;
            }

            int dailyLimit = toInt(account.get("daily_limit"), 0);
            int dailySent = toInt(account.get("daily_sent"), 0);
            if (dailyLimit > 0 && dailySent >= dailyLimit) {
                lastError = "\u90ae\u7bb1\u8d26\u53f7\u5df2\u8fbe\u5f53\u65e5\u53d1\u9001\u4e0a\u9650";
                continue;
            }

            String host = trim(text(account.get("smtp_host")));
            String user = trim(text(account.get("smtp_user")));
            String pass = trim(text(account.get("smtp_pass")));
            String fromEmail = trim(text(account.get("from_email")));
            String fromName = trim(text(account.get("from_name")));
            String secure = trim(text(account.get("smtp_secure")));
            if (!StringUtils.hasText(fromEmail)) {
                fromEmail = user;
            }
            if (!StringUtils.hasText(fromName)) {
                fromName = "\u901a\u77e5\u4e2d\u5fc3";
            }
            if (!StringUtils.hasText(secure)) {
                secure = "ssl";
            }

            if (!StringUtils.hasText(host) || !StringUtils.hasText(user) || !StringUtils.hasText(pass) || !StringUtils.hasText(fromEmail)) {
                lastError = "\u90ae\u7bb1\u8d26\u53f7\u914d\u7f6e\u4e0d\u5b8c\u6574";
                continue;
            }

            try {
                JavaMailSenderImpl sender = new JavaMailSenderImpl();
                sender.setHost(host);
                sender.setPort(toInt(account.get("smtp_port"), 465));
                sender.setUsername(user);
                sender.setPassword(pass);
                var props = sender.getJavaMailProperties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.ssl.enable", "ssl".equalsIgnoreCase(secure) ? "true" : "false");
                props.put("mail.smtp.starttls.enable", "tls".equalsIgnoreCase(secure) ? "true" : "false");

                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(new InternetAddress(fromEmail, fromName, StandardCharsets.UTF_8.name()));
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(html, true);
                sender.send(message);

                userDao.markEmailAccountSuccess(accountId, LocalDate.now().toString());
                return MailSendResult.ok(fromEmail);
            } catch (Exception ex) {
                lastError = safeMsg(ex.getMessage());
                int failStreak = toInt(account.get("fail_streak"), 0) + 1;
                String cooldownUntil = failStreak >= 3 ? LocalDateTime.now().plusMinutes(5).format(DATE_TIME_FMT) : null;
                userDao.markEmailAccountFail(accountId, failStreak, cooldownUntil, lastError);
            }
        }

        return MailSendResult.fail("\u9a8c\u8bc1\u7801\u53d1\u9001\u5931\u8d25\uff1a" + lastError);
    }

    private Map<String, Object> sendCodeInternal(String qq, String codeType, String subject, String logType) {
        String email = qq + "@qq.com";
        Map<String, Object> latestCode = userDao.findLatestEmailCode(email, codeType);
        if (latestCode != null && isWithinSeconds(latestCode.get("addtime"), CODE_SEND_COOLDOWN_SECONDS)) {
            throw new RuntimeException("\u53d1\u9001\u8fc7\u4e8e\u9891\u7e41\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }

        String code = randomCode(6);
        MailSendResult sendRet = sendEmailByPool(email, subject, buildCodeHtml(subject, code));
        if (!sendRet.ok) {
            throw new RuntimeException(sendRet.message);
        }

        Long eid = userDao.insertEmailCode(email, code, codeType, sendRet.fromEmail, subject, nowText());
        if (eid == null) {
            throw new RuntimeException("\u9a8c\u8bc1\u7801\u4fdd\u5b58\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }

        wangkeLogSvc.recordAction(0, logType, "\u53d1\u9001" + subject + "\u5230 " + email, "0");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("email", email);
        response.put("expireSec", CODE_EXPIRE_SECONDS);
        response.put("cooldownSec", CODE_SEND_COOLDOWN_SECONDS);
        return response;
    }

    private void ensureRegisterEnabled() {
        String registerEnabled = trim(userDao.findConfigValue("user_yqzc"));
        if (!StringUtils.hasText(registerEnabled)) {
            return;
        }
        String normalized = registerEnabled.trim().toLowerCase(Locale.ROOT);
        if ("0".equals(normalized) || "false".equals(normalized) || "off".equals(normalized) || "no".equals(normalized)) {
            throw new RuntimeException("\u9080\u8bf7\u7801\u6ce8\u518c\u5df2\u5173\u95ed\uff0c\u5177\u4f53\u5f00\u653e\u65f6\u95f4\u7b49\u901a\u77e5");
        }
    }

    private boolean isRegisterVercodeEnabled() {
        return configEnabled("register_need_vercode", true);
    }

    private boolean isLoginDigitVerifyEnabled() {
        return configEnabled("login_digit_verify_enabled", false);
    }

    private void verifyLoginCaptcha(String captchaId, String inputCode) {
        if (!StringUtils.hasText(captchaId)) {
            throw new RuntimeException("\u9a8c\u8bc1\u7801\u5df2\u5931\u6548\uff0c\u8bf7\u5237\u65b0\u540e\u91cd\u8bd5");
        }
        LoginCaptchaTicket ticket = loginCaptchaStore.remove(captchaId);
        if (ticket == null || ticket.expireAt == null || LocalDateTime.now().isAfter(ticket.expireAt)) {
            throw new RuntimeException("\u9a8c\u8bc1\u7801\u5df2\u8fc7\u671f\uff0c\u8bf7\u5237\u65b0\u540e\u91cd\u8bd5");
        }

        String expected = trim(ticket.code);
        String actual = trim(inputCode);
        if (!StringUtils.hasText(expected) || !StringUtils.hasText(actual) || !expected.equalsIgnoreCase(actual)) {
            throw new RuntimeException("\u9a8c\u8bc1\u7801\u9519\u8bef");
        }
    }

    private void cleanupExpiredLoginCaptcha() {
        LocalDateTime now = LocalDateTime.now();
        loginCaptchaStore.entrySet().removeIf(entry -> {
            LoginCaptchaTicket ticket = entry.getValue();
            return ticket == null || ticket.expireAt == null || now.isAfter(ticket.expireAt);
        });
    }

    private int getRegisterIpDayLimit() {
        int value = configInt("register_ip_day_limit", 1);
        return Math.max(value, 0);
    }

    private boolean configEnabled(String key, boolean defaultValue) {
        String value = trim(userDao.findConfigValue(key));
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "on".equals(normalized) || "yes".equals(normalized);
    }

    private int configInt(String key, int defaultValue) {
        String value = trim(userDao.findConfigValue(key));
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private String buildCodeHtml(String title, String code) {
        return """
                <div style="font-family: Arial, sans-serif;line-height:1.8;color:#333;">
                  <h3 style="margin:0 0 12px;">%s</h3>
                  <p>\u60a8\u7684\u9a8c\u8bc1\u7801\u4e3a\uff1a</p>
                  <p style="font-size:28px;font-weight:700;letter-spacing:4px;color:#1677ff;">%s</p>
                  <p>\u9a8c\u8bc1\u78015\u5206\u949f\u5185\u6709\u6548\uff0c\u8bf7\u52ff\u6cc4\u9732\u7ed9\u4ed6\u4eba\u3002</p>
                </div>
                """.formatted(title, code);
    }

    private String buildCaptchaImageDataUri(String code) {
        String text = StringUtils.hasText(code) ? code.toUpperCase(Locale.ROOT) : "----";
        int width = 120;
        int height = 40;
        String lineColor = "hsl(%d 45%% 45%%)".formatted(randomInt(0, 359));

        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < 18; i++) {
            int x = randomInt(4, width - 4);
            int y = randomInt(4, height - 4);
            int r = randomInt(1, 2);
            String opacity = String.format(Locale.ROOT, "%.2f", secureRandom.nextDouble() * 0.35 + 0.2);
            dots.append("<circle cx=\"")
                    .append(x)
                    .append("\" cy=\"")
                    .append(y)
                    .append("\" r=\"")
                    .append(r)
                    .append("\" fill=\"")
                    .append(lineColor)
                    .append("\" fill-opacity=\"")
                    .append(opacity)
                    .append("\" />");
        }

        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            int y1 = randomInt(8, height - 8);
            int y2 = randomInt(8, height - 8);
            lines.append("<line x1=\"6\" y1=\"")
                    .append(y1)
                    .append("\" x2=\"")
                    .append(width - 6)
                    .append("\" y2=\"")
                    .append(y2)
                    .append("\" stroke=\"")
                    .append(lineColor)
                    .append("\" stroke-width=\"1.2\" stroke-opacity=\"0.55\" />");
        }

        StringBuilder chars = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String ch = svgEscape(String.valueOf(text.charAt(i)));
            int x = 18 + i * 24 + randomInt(-2, 2);
            int y = 28 + randomInt(-2, 3);
            int rotate = randomInt(-16, 16);
            String color = "hsl(%d 55%% 28%%)".formatted(randomInt(0, 359));
            chars.append("<text x=\"")
                    .append(x)
                    .append("\" y=\"")
                    .append(y)
                    .append("\" fill=\"")
                    .append(color)
                    .append("\" font-size=\"22\" font-family=\"Consolas, Monaco, monospace\" font-weight=\"700\" transform=\"rotate(")
                    .append(rotate)
                    .append(",")
                    .append(x)
                    .append(",")
                    .append(y)
                    .append(")\">")
                    .append(ch)
                    .append("</text>");
        }

        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\">"
                .formatted(width, height, width, height)
                + "<rect x=\"0\" y=\"0\" width=\"%d\" height=\"%d\" rx=\"6\" ry=\"6\" fill=\"#f7f8fa\" />".formatted(width, height)
                + dots
                + lines
                + chars
                + "</svg>";
        String base64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return "data:image/svg+xml;base64," + base64;
    }

    private int randomInt(int min, int max) {
        if (max <= min) {
            return min;
        }
        return secureRandom.nextInt(max - min + 1) + min;
    }

    private String svgEscape(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private boolean cooldownOk(Object raw) {
        LocalDateTime until = toDateTime(raw);
        return until == null || !LocalDateTime.now().isBefore(until);
    }

    private boolean isWithinSeconds(Object raw, int seconds) {
        LocalDateTime dt = toDateTime(raw);
        if (dt == null) {
            return false;
        }
        return !dt.isBefore(LocalDateTime.now().minusSeconds(seconds));
    }

    private LocalDateTime toDateTime(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof LocalDateTime dt) {
            return dt;
        }
        if (raw instanceof java.sql.Timestamp ts) {
            return ts.toLocalDateTime();
        }
        if (raw instanceof java.util.Date d) {
            return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault());
        }
        String text = trim(String.valueOf(raw));
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String normalized = text.replace('T', ' ');
        if (normalized.length() >= 19) {
            normalized = normalized.substring(0, 19);
        }
        try {
            return LocalDateTime.parse(normalized, DATE_TIME_FMT);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String generateUniqueInviteCode(int len) {
        for (int i = 0; i < 8; i++) {
            String code = randomDigits(len);
            if (userDao.countInviteCode(code) == 0) {
                return code;
            }
        }
        return randomDigits(Math.max(len, 5) + 1);
    }

    private String randomDigits(int len) {
        int safeLen = Math.max(len, 4);
        StringBuilder builder = new StringBuilder(safeLen);
        for (int i = 0; i < safeLen; i++) {
            int min = i == 0 ? 1 : 0;
            builder.append(secureRandom.nextInt(10 - min) + min);
        }
        return builder.toString();
    }

    private String randomCode(int len) {
        int safeLen = Math.max(len, 4);
        StringBuilder builder = new StringBuilder(safeLen);
        for (int i = 0; i < safeLen; i++) {
            int idx = secureRandom.nextInt(CODE_CHARS.length());
            builder.append(CODE_CHARS.charAt(idx));
        }
        return builder.toString();
    }

    private String normalizeQqUser(String raw) {
        String val = trim(raw);
        if (!StringUtils.hasText(val)) {
            return null;
        }
        if (QQ_DIGITS.matcher(val).matches()) {
            return val;
        }
        Matcher mailMatcher = QQ_MAIL.matcher(val);
        if (mailMatcher.matches()) {
            return mailMatcher.group(1);
        }
        Matcher fuzzyMatcher = QQ_FUZZY.matcher(val);
        if (fuzzyMatcher.find()) {
            return fuzzyMatcher.group(1);
        }
        return null;
    }

    private String nowText() {
        return LocalDateTime.now().format(DATE_TIME_FMT);
    }

    private HttpServletRequest currentRequest() {
        try {
            RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
            if (attrs instanceof ServletRequestAttributes sra) {
                return sra.getRequest();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String currentClientIp() {
        return wangkeLogSvc.resolveClientIp(currentRequest());
    }

    private Integer toInt(Object value, Integer defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private Long toLong(Object value, Long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private BigDecimal parseDecimal(Object value) {
        String text = trim(value == null ? null : String.valueOf(value));
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim();
        return out.isEmpty() ? null : out;
    }

    private String safeMsg(String message) {
        if (!StringUtils.hasText(message)) {
            return "\u672a\u77e5\u9519\u8bef";
        }
        String clean = message.replace("\r", " ").replace("\n", " ").trim();
        return clean.length() > 260 ? clean.substring(0, 260) : clean;
    }

    private String extractBearerToken(String authorization) {
        String raw = trim(authorization);
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        if (raw.toLowerCase(Locale.ROOT).startsWith("bearer ")) {
            return trim(raw.substring(7));
        }
        return raw;
    }

    private static final class MailSendResult {
        private final boolean ok;
        private final String fromEmail;
        private final String message;

        private MailSendResult(boolean ok, String fromEmail, String message) {
            this.ok = ok;
            this.fromEmail = fromEmail;
            this.message = message;
        }

        private static MailSendResult ok(String fromEmail) {
            return new MailSendResult(true, fromEmail, "ok");
        }

        private static MailSendResult fail(String message) {
            return new MailSendResult(false, "", message);
        }
    }

    private static final class LoginCaptchaTicket {
        private final String code;
        private final LocalDateTime expireAt;

        private LoginCaptchaTicket(String code, LocalDateTime expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
