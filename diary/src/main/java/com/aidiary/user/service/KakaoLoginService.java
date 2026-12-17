package com.aidiary.user.service;

import java.lang.StackWalker.Option;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.aidiary.user.dto.KakaoTokenDTO;
import com.aidiary.user.dto.KakaoUserDTO;
import com.aidiary.user.dto.MemberShipDTO;
import com.aidiary.user.enumeration.LoginProvider;
import com.aidiary.user.enumeration.Role;
import com.aidiary.user.enumeration.Status;
import com.aidiary.user.jpa.SocialAccount;
import com.aidiary.user.jpa.User;
import com.aidiary.user.mapper.UserMapper;
import com.aidiary.user.repository.SocialAccountRepository;
import com.aidiary.user.repository.UserRepository;
import com.aidiary.user.util.Util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class KakaoLoginService {

    private final RestClient restClient = RestClient.create();

    private final UserMapper userMapper;

    private final UserRepository userRepository;

    private final SocialAccountRepository socialAccountRepository;

    private final Util util;

    @Value("${kakao.client-id}")
    private String clientId;

    @Value("${kakao.client-secret}")
    private String clientSecret;

    @Value("${kakao.redirect-uri}")
    private String redirectUri;

    @Value("${kakao.token-url}")
    private String tokenUrl;

    @Value("${kakao.user-info-url}")
    private String userInfoUrl;

    // 1. Access Token 발급
    public KakaoTokenDTO getAccessToken(String code) {

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();

        params.add("grant_type", "authorization_code");
        params.add("client_id", clientId);
        params.add("client_secret", clientSecret);
        params.add("redirect_uri", redirectUri);
        params.add("code", code);

        KakaoTokenDTO response = restClient
                .post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(params)
                .retrieve()
                .body(KakaoTokenDTO.class);

        if (response == null
                || response.getAccessToken() == null
                || response.getAccessToken().isBlank()) {
            throw new IllegalStateException("카카오 토큰 발급 실패");
        }

        return response;
    }

    // 2. 카카오 사용자 정보 조회
    public KakaoUserDTO getUserInfo(String accessToken) {

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("AccessToken이 존재하지 않습니다.");
        }

        KakaoUserDTO response = restClient.get()
                .uri(userInfoUrl)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(KakaoUserDTO.class);

        if (response == null || response.getId() == null) {
            throw new IllegalStateException("카카오 사용자 정보 조회 실패");
        }

        return response;
    }

    // 카카오 사용자 insert 여부 확인 + 로그인 / 회원가입 여부 정하기
    @Transactional(rollbackOn = Exception.class)
    public void insertOrLogin(KakaoUserDTO kakaoUserDTO, HttpServletRequest request) {
        String provider = LoginProvider.KAKAO.toString();
        String providerId = kakaoUserDTO.getId().toString();
        SocialAccount remainSocialAccount = userMapper.selectSocialAccountByProviderId(provider, providerId);

        // 로그인 유저 여부 확인 (이메일 중복 여부로) or 기존 소셜계정 여부로
        MemberShipDTO memberShipDTO = userMapper.selectUserByEmail(kakaoUserDTO.getKakaoAccount().getEmail());
        if (memberShipDTO == null) {
            User remainUser = remainSocialAccount != null ? remainSocialAccount.getUser() : null;
            memberShipDTO = remainUser == null || remainUser.getState() != Status.ACTIVE ? null
                    : MemberShipDTO.builder()
                            .id((int) remainUser.getId())
                            .loginId(remainUser.getLoginId())
                            .role(remainUser.getRole().toString())
                            .email(remainUser.getEmail())
                            .state(remainUser.getState().toString())
                            .birthday(remainUser.getBirthday())
                            .fullName(remainUser.getFullName())
                            .phone(remainUser.getPhone())
                            .build();
        }

        User user = null;

        if (memberShipDTO != null) {

            // 해당 멤버에 맞는 유저 반환
            user = userRepository.getUserByLoginId(memberShipDTO.getLoginId());

            // 기본 url 설정
            memberShipDTO.setDefaultUrl("/diary/goHome");

            if (remainSocialAccount != null) {
                // 로그인만 완료
                loginSession(request, memberShipDTO);
            } else {
                insertSocialAccount(kakaoUserDTO, user);

                // 로그인 완료
                loginSession(request, memberShipDTO);
            }
        } else {
            // 1. 유저 insert
            // 2. 소셜 계정 insert
            // 3. 로그인
            String email = kakaoUserDTO.getKakaoAccount().getEmail();

            String loginId = email.substring(0, email.indexOf("@"));
            // 로그인 유저 아이디 중복 확인
            MemberShipDTO remainMember = userMapper.selectUserByLoginId(loginId);
            if (remainMember != null) {
                loginId = "kakao" + "_" + UUID.randomUUID().toString().substring(0, 8);
            }

            memberShipDTO = MemberShipDTO.builder()
                    .loginId(loginId)
                    .email(email)
                    .role(Role.USER.toString())
                    .defaultUrl("/diary/goHome")
                    .build();

            // 저장할 유저
            User saveUser = new User();

            // 유저 저장
            boolean insertUser = insertUser(memberShipDTO, saveUser);
            if (!insertUser)
                throw new RuntimeException("유저 등록 실패했습니다.");

            // 소셜 계정 저장
            boolean insertSocial = insertSocialAccount(kakaoUserDTO, saveUser);
            if (!insertSocial)
                throw new RuntimeException("소셜 계정 등록 실패했습니다.");

            // 로그인 완료
            loginSession(request, memberShipDTO);

        }

    }

    private boolean insertSocialAccount(KakaoUserDTO kakaoUserDTO, User user) {
        SocialAccount socialAccount;
        socialAccount = new SocialAccount();
        socialAccount.setProvider(LoginProvider.KAKAO);
        socialAccount.setProviderId(kakaoUserDTO.getId().toString());
        socialAccount.setUser(user); // 연관관계 맺기
        socialAccountRepository.save(socialAccount); // 소셜 계정

        Optional<SocialAccount> sOptional = socialAccountRepository.findByProviderAndProviderId(LoginProvider.KAKAO,
                socialAccount.getId().toString());

        if (sOptional == null)
            return false;

        return true;

    }

    // 로그인
    private void loginSession(HttpServletRequest request, MemberShipDTO memberShipDTO) {
        HttpSession session = request.getSession(true);
        String loginId = memberShipDTO.getLoginId();
        String defaultUrl = memberShipDTO.getDefaultUrl();
        String role = memberShipDTO.getRole();

        if (loginId != null) {
            // 로그인 유저에 맞는 세션 만들기
            session.setAttribute("loginId", loginId);
            session.setAttribute("defaultUrl", defaultUrl);
            session.setAttribute("role", role);
        }
    }

    private boolean insertUser(MemberShipDTO member, User user) {

        user.setLoginId(member.getLoginId());
        // 암호화
        String hashedPassword = null;
        user.setPassword(hashedPassword);
        user.setEmail(member.getEmail());
        user.setBirthday(member.getBirthday());
        user.setFullName(member.getFullName());
        user.setPhone(member.getPhone());
        user.setRole(Role.USER);
        user.setState(Status.ACTIVE);
        userRepository.save(user);

        Optional<User> isLoginUser = userRepository.findByLoginId(user.getLoginId());

        if (isLoginUser.isPresent())
            return true;

        return false;
    }
}
