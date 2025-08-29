package com.devteria.identity.service;

import java.security.NoSuchAlgorithmException;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.UUID;

import com.devteria.identity.entity.ActiveToken;
import com.devteria.identity.repository.ActiveTokenRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.devteria.identity.dto.request.AuthenticationRequest;
import com.devteria.identity.dto.request.IntrospectRequest;
import com.devteria.identity.dto.request.LogoutRequest;
import com.devteria.identity.dto.request.RefreshRequest;
import com.devteria.identity.dto.response.AuthenticationResponse;
import com.devteria.identity.dto.response.IntrospectResponse;
import com.devteria.identity.entity.InvalidatedToken;
import com.devteria.identity.entity.User;
import com.devteria.identity.exception.AppException;
import com.devteria.identity.exception.ErrorCode;
import com.devteria.identity.repository.InvalidatedTokenRepository;
import com.devteria.identity.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    UserRepository userRepository;
    InvalidatedTokenRepository invalidatedTokenRepository;
    ActiveTokenRepository activeTokenRepository;
    TokenBlacklistService tokenBlacklistService;

    @NonFinal
    @Value("${jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${jwt.valid-duration}")
    protected long VALID_DURATION;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    protected long REFRESHABLE_DURATION;

    public IntrospectResponse introspect(IntrospectRequest request) throws ParseException {
        var token = request.getToken();
        boolean valid ;
        SignedJWT jwt = null;

        try {
            jwt = verifyToken(token, false);
            String jti = jwt.getJWTClaimsSet().getJWTID();

            log.info("Introspecting JTI={}", jti);

            // Chỉ valid nếu JTI còn active và chưa blacklist
            valid = tokenBlacklistService.isActive(jti) && !tokenBlacklistService.isBlacklisted(jti);
        } catch (Exception e) {
            valid = false;
        }
        return IntrospectResponse.builder()
                .valid(valid)
                .userId(Objects.nonNull(jwt)?jwt.getJWTClaimsSet().getSubject() : null)
                .build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) throws ParseException {
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
        var user = userRepository
                .findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        boolean authenticated = passwordEncoder.matches(request.getPassword(), user.getPassword());

        if (!authenticated) throw new AppException(ErrorCode.UNAUTHENTICATED);

        var token = generateToken(user);
        long ttl = tokenBlacklistService.getRemainingTTL(token);
        tokenBlacklistService.storeActiveToken(token,user.getUsername(),ttl);

        return AuthenticationResponse.builder().token(token).build();
    }
    //logout old

//    public void logout(LogoutRequest request) throws ParseException, JOSEException {
//        try {
//            var signToken = verifyToken(request.getToken(), true);
//
//            String jit = signToken.getJWTClaimsSet().getJWTID();
//            Date expiryTime = signToken.getJWTClaimsSet().getExpirationTime();
//
//            InvalidatedToken invalidatedToken =
//                    InvalidatedToken.builder().id(jit).expiryTime(expiryTime).build();
//
//            invalidatedTokenRepository.save(invalidatedToken);
//        } catch (AppException exception){
//            log.info("Token already expired");
//        }
//    }

    public void logout(LogoutRequest request,HttpServletRequest httpRequest) throws ParseException, JOSEException {
        try {
            SignedJWT jwt = verifyToken(request.getToken(), true);
            String jti = jwt.getJWTClaimsSet().getJWTID();
            Instant expiryInstant = jwt.getJWTClaimsSet().getExpirationTime().toInstant();
            long ttl = Duration.between(Instant.now(), expiryInstant).getSeconds();
            if (ttl <= 0) {

                log.info("Token already expired: jti={}", jti);
                return;
            }
            tokenBlacklistService.blackListToken(jti,ttl);
            tokenBlacklistService.removeActiveToken(jti);
            String username = jwt.getJWTClaimsSet().getSubject();
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
            String deviceInfo = httpRequest.getHeader("User-Agent");
            String deviceHash = TokenUtils.hashDeviceInfo(deviceInfo);
            activeTokenRepository.findByIdAndUser(jti, user)
                    .ifPresent(activeToken -> {
                        if(deviceHash.equals(activeToken.getDeviceInfo())){
                            activeTokenRepository.delete(activeToken);
                        }
                    });

            log.info("User {} logged out (jti={}, device={})", username, jti, deviceInfo);

        }catch (Exception e){
            log.error("Error during logout", e);

        }

    }

//    public AuthenticationResponse refreshToken(RefreshRequest request) throws ParseException, JOSEException {
//        // Xác thực token cũ và lấy thông tin
//        var signedJWT = verifyToken(request.getToken(), true);
//
//        var jit = signedJWT.getJWTClaimsSet().getJWTID();
//        var expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
//        // Lưu token cũ vào danh sách vô hiệu hóa
//        InvalidatedToken invalidatedToken =
//                InvalidatedToken.builder().id(jit).expiryTime(expiryTime).build();
//
//        invalidatedTokenRepository.save(invalidatedToken);
//
//        var username = signedJWT.getJWTClaimsSet().getSubject();
//
//        var user = userRepository.findByUsername(username).orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
//
//        var token = generateToken(user);
//
//        return AuthenticationResponse.builder().token(token).build();
//    }



    public AuthenticationResponse refreshToken(RefreshRequest request, HttpServletRequest httpRequest) throws ParseException, JOSEException, NoSuchAlgorithmException {
        var signedJWT = verifyToken(request.getToken(), true);
        var jti = signedJWT.getJWTClaimsSet().getJWTID();
        var username = signedJWT.getJWTClaimsSet().getSubject();
        Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
        long ttl = expiryTime.toInstant().getEpochSecond() - Instant.now().getEpochSecond();
        tokenBlacklistService.blackListToken(request.getToken(),ttl);
        activeTokenRepository.deleteById(jti);
        var user = userRepository.findById(username)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
        String newToken = generateToken(user);
        String userAgent  = httpRequest.getHeader("User-Agent");
        String clientIP = httpRequest.getHeader("X-Forwarded-For");
        if (clientIP == null) {
            clientIP = httpRequest.getRemoteAddr();
        }
        String deviceInfo = userAgent + " | IP: " + clientIP;
        storeActiveToken(newToken, user, deviceInfo);

        return AuthenticationResponse.builder().token(newToken).build();
    }
    private void storeActiveToken(String token, User user, String deviceInfo){
        try{
            SignedJWT signedJWT = SignedJWT.parse(token);
            ActiveToken activeToken = ActiveToken.builder()
                    .id(signedJWT.getJWTClaimsSet().getJWTID())
                    .user(user)
                    .expiryTime(signedJWT.getJWTClaimsSet().getExpirationTime())
                    .deviceInfo(TokenUtils.hashDeviceInfo(deviceInfo))
                    .build();
            activeTokenRepository.save(activeToken);
        }catch (Exception e){
            log.warn("Failed storing active token: {}", e.getMessage());
        }

    }

    private String generateToken(User user) {
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getId())
                .issuer("maingoctujp.com")
                .issueTime(new Date())
                .expirationTime(new Date(
                        Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli()
                ))
                .jwtID(UUID.randomUUID().toString())
                .claim("scope", buildScope(user))
                .build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(header, payload);

        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            log.error("Cannot create token", e);
            throw new RuntimeException(e);
        }
    }

    private SignedJWT verifyToken(String token, boolean isRefresh) throws JOSEException, ParseException {
        JWSVerifier verifier = new MACVerifier(SIGNER_KEY.getBytes());

        SignedJWT signedJWT = SignedJWT.parse(token);
        String jti = signedJWT.getJWTClaimsSet().getJWTID();

        Date expiryTime = (isRefresh)
                ? new Date(signedJWT.getJWTClaimsSet().getIssueTime()
                .toInstant().plus(REFRESHABLE_DURATION, ChronoUnit.SECONDS).toEpochMilli())
                : signedJWT.getJWTClaimsSet().getExpirationTime();

        var verified = signedJWT.verify(verifier);

        if (!(verified && expiryTime.after(new Date()))) throw new AppException(ErrorCode.UNAUTHENTICATED);
        if(tokenBlacklistService.isBlacklisted(jti)){
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        return signedJWT;
    }


    private String buildScope(User user) {
        StringJoiner stringJoiner = new StringJoiner(" ");

        if (!CollectionUtils.isEmpty(user.getRoles()))
            user.getRoles().forEach(role -> {
                stringJoiner.add("ROLE_" + role.getName());
                if (!CollectionUtils.isEmpty(role.getPermissions()))
                    role.getPermissions().forEach(permission -> stringJoiner.add(permission.getName()));
            });

        return stringJoiner.toString();
    }

    private record TokenInfo(String token, Date expiryDate) {}
}
