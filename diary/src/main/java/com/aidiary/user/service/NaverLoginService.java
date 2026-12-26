package com.aidiary.user.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.aidiary.user.dto.MemberShipDTO;
import com.aidiary.user.dto.NaverTokenDTO;
import com.aidiary.user.dto.NaverUserDTO;
import com.aidiary.user.enumeration.LoginProvider;
import com.aidiary.user.enumeration.Role;
import com.aidiary.user.enumeration.Status;
import com.aidiary.user.jpa.SocialAccount;
import com.aidiary.user.jpa.User;
import com.aidiary.user.mapper.UserMapper;
import com.aidiary.user.repository.SocialAccountRepository;
import com.aidiary.user.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NaverLoginService {

    private final RestClient restClient = RestClient.create();

    private final UserMapper userMapper;

    private final UserRepository userRepository;

    private final SocialAccountRepository socialAccountRepository;

    @Value("${naver.client-id}")
    private String naverClientId;

    @Value("${naver.redirect-uri}")
    private String naverRedirectUrl;

    @Value("${naver.authorize-url}")
    private String naverAuthorizeUrl;

    @Value("${naver.client-secret}")
    private String naverClientSecret;

    @Value("${naver.token-url}")
    private String naverTokenUrl;

    @Value("${naver.user-info-url}")
    private String naverInfoUrl;

    public String getAccessToken(String code, String state) {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();

        params.add("grant_type", "authorization_code");
        params.add("client_id", naverClientId);
        params.add("client_secret", naverClientSecret);
        params.add("code", code);
        params.add("state", state);

        NaverTokenDTO response = restClient.post()
                .uri(naverTokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(params)
                .retrieve()
                .body(NaverTokenDTO.class);

        if (response == null
                || response.getAccessToken() == null
                || response.getAccessToken().isBlank()) {
            throw new IllegalStateException("네이버 토큰 발급 실패");
        }

        return response.getAccessToken();
    }

    public NaverUserDTO.Profile getUserInfo(String accessToken) {

        NaverUserDTO result = restClient.get()
                .uri(naverInfoUrl)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(NaverUserDTO.class);

        if (result == null || !"00".equals(result.getResultcode())
                || result.getResponse() == null
                || result.getResponse().getId() == null) {
            throw new IllegalStateException("네이버 사용자 조회 실패");
        }

        return result.getResponse();
    }

    @Transactional(rollbackOn = Exception.class)
    public void insertOrLogin(NaverUserDTO.Profile naverUserDTOProfile, HttpSession session) {
        String provider = LoginProvider.NAVER.toString();
        String providerId = naverUserDTOProfile.getId();
        SocialAccount remainSocialAccount = userMapper.selectSocialAccountByProviderId(provider, providerId);

        // 로그인 유저 여부 확인 (이메일 중복 여부로) or 기존 소셜계정 여부로
        MemberShipDTO memberShipDTO = userMapper.selectUserByEmail(naverUserDTOProfile.getEmail());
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
                loginSession(session, memberShipDTO);
            } else {
                insertSocialAccount(naverUserDTOProfile, user);

                // 로그인 완료
                loginSession(session, memberShipDTO);
            }
        } else {
            // 1. 유저 insert
            // 2. 소셜 계정 insert
            // 3. 로그인
            String email = naverUserDTOProfile.getEmail();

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
            boolean insertSocial = insertSocialAccount(naverUserDTOProfile, saveUser);
            if (!insertSocial)
                throw new RuntimeException("소셜 계정 등록 실패했습니다.");

            // 로그인 완료
            loginSession(session, memberShipDTO);

        }

    }

    private boolean insertSocialAccount(NaverUserDTO.Profile naverUserDTOProfile, User user) {
        SocialAccount socialAccount;
        socialAccount = new SocialAccount();
        socialAccount.setProvider(LoginProvider.KAKAO);
        socialAccount.setProviderId(naverUserDTOProfile.getId().toString());
        socialAccount.setUser(user); // 연관관계 맺기
        socialAccountRepository.save(socialAccount); // 소셜 계정

        Optional<SocialAccount> sOptional = socialAccountRepository.findByProviderAndProviderId(LoginProvider.NAVER,
                socialAccount.getId().toString());

        if (sOptional == null)
            return false;

        return true;

    }

    // 로그인
    private void loginSession(HttpSession session, MemberShipDTO memberShipDTO) {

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
