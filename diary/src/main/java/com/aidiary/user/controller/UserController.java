package com.aidiary.user.controller;

import com.aidiary.user.dto.CustomException;
import com.aidiary.user.dto.CustomResponseEntity;
import com.aidiary.user.dto.KakaoTokenDTO;
import com.aidiary.user.dto.KakaoUserDTO;
import com.aidiary.user.dto.MemberShipDTO;
import com.aidiary.user.dto.NaverUserDTO;
import com.aidiary.user.service.KakaoLoginService;
import com.aidiary.user.service.NaverLoginService;
import com.aidiary.user.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.UriComponentsBuilder;

@RequiredArgsConstructor
@Controller
@RequestMapping("/user")
public class UserController {

  private final UserService userService;
  private final Logger log = LoggerFactory.getLogger(UserController.class);
  private final KakaoLoginService kakaoLoginService;
  private final NaverLoginService naverLoginService;

  @Value("${kakao.client-id}")
  private String clientId;

  @Value("${kakao.redirect-uri}")
  private String redirectUri;

  @Value("${kakao.authorize-url}")
  private String authorizeUrl;

  @Value("${naver.client-id}")
  private String naverClientId;

  @Value("${naver.redirect-uri}")
  private String naverRedirectUrl;

  @Value("${naver.authorize-url}")
  private String naverAuthorizeUrl;

  // 로그인 시
  @PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<CustomResponseEntity> loginUser(@RequestBody Map<String, String> loginForm,
      HttpServletRequest request) {

    String loginId = loginForm.get("loginId");
    String passWord = loginForm.get("password");
    log.info("loginId:{}", loginId);
    // 로그인 검사
    boolean isLogin = false;

    try {
      MemberShipDTO member = userService.userByLoginIdAndPassword(loginId, passWord);
      isLogin = member != null;
      HttpStatus status = isLogin ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;

      String message = isLogin ? "Success" : "Fail";

      if (isLogin) {
        userService.loginSession(request, member);
      }
      return ResponseEntity.status(status).body(new CustomResponseEntity(message, status.value(), member, status));

    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(), status.value(),
          null, status);
      return ResponseEntity.status(status).body(customResponseEntity);
    }

  }

  // 회원가입 검증 및 성공 시 user insert
  @PostMapping(value = "/valMembership", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<CustomResponseEntity> valMembership(@RequestBody MemberShipDTO member, HttpSession session) {

    ResponseEntity<CustomResponseEntity> returnResponse = userService.verifyIdentification(member, session);

    // 회원가입 성공 시 member insert
    if (returnResponse.getStatusCode() == HttpStatus.OK) {
      boolean insertUser = false; // 유저 insert
      try {
        insertUser = userService.insertMember(member);
      } catch (Exception e) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        CustomResponseEntity customResponseEntity = new CustomResponseEntity(e.getMessage(), status.value(), null,
            status);
        throw new CustomException(customResponseEntity, status);
      }

      // 유저 insert 실패시 진행할 것
      HttpStatus badStatus = HttpStatus.INTERNAL_SERVER_ERROR;

      if (insertUser)
        return returnResponse;
      else
        return ResponseEntity.status(badStatus)
            .body(new CustomResponseEntity(badStatus.getReasonPhrase(), badStatus.value(), null, badStatus));
    }

    // 유저 insert 없이 응답만 반환
    return userService.verifyIdentification(member, session);

  }

  // 로그아웃
  @PostMapping(value = "/logOut")
  public ResponseEntity<CustomResponseEntity> logoutMember(HttpServletRequest request) {
    HttpSession session = request.getSession();

    try {
      String loginId = (String) session.getAttribute("loginId");
      session.invalidate();
      HttpStatus statusOK = HttpStatus.OK;
      return new ResponseEntity<>(
          new CustomResponseEntity(statusOK.getReasonPhrase(), statusOK.hashCode(), loginId, statusOK), statusOK);
    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      throw new CustomException(new CustomResponseEntity(status.getReasonPhrase(), status.hashCode(), null, status),
          status);
    }

    // (관리자)사용자 목록 가져오기

  }

  // 데모 유저(사용자) 로그인
  @PostMapping(value = "/demoUserLogin")
  public ResponseEntity<CustomResponseEntity> demoUserLogin(HttpServletRequest request) {
    MemberShipDTO member = new MemberShipDTO().builder()
        .loginId("demoUser111")
        .role("USER")
        .fullName("데모 유저")
        .defaultUrl("/diary/goHome")
        .build();

    try {
      userService.loginSession(request, member);
    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(), status.value(),
          null, status);
      return ResponseEntity.status(status).body(customResponseEntity);
    }

    return ResponseEntity.ok(new CustomResponseEntity("데모 유저 로그인 성공", 200, member, HttpStatus.OK));
  }

  // 데모 관리자 로그인
  @PostMapping(value = "/demoAdminLogin")
  public ResponseEntity<CustomResponseEntity> demoAdminLogin(HttpServletRequest request) {
    MemberShipDTO member = new MemberShipDTO().builder()
        .loginId("demoAdmin111")
        .role("ADMIN")
        .defaultUrl("/userAuth/userAuthAdmin")
        .fullName("데모 관리자")
        .build();

    try {
      userService.loginSession(request, member);
    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(), status.value(),
          null, status);
      return ResponseEntity.status(status).body(customResponseEntity);
    }

    return ResponseEntity.ok(new CustomResponseEntity("데모 관리자 로그인 성공", 200, member, HttpStatus.OK));
  }

  // 1. 카카오 로그인 요청
  @GetMapping("/kakao/login")
  public String kakaoLogin(HttpSession session) {

    String state = UUID.randomUUID().toString();

    session.setAttribute("kakaoState", state);

    session.setAttribute("kakaoStateTime", System.currentTimeMillis());

    String url = UriComponentsBuilder
        .fromUriString(authorizeUrl)
        .queryParam("client_id", clientId)
        .queryParam("redirect_uri", redirectUri)
        .queryParam("response_type", "code")
        .queryParam("state", state)
        .build()
        .encode()
        .toUriString();

    return "redirect:" + url;
  }

  // 2. 카카오 로그인 Callback
  @GetMapping("/kakao/callback")
  public String kakaoCallback(@RequestParam(required = false) String code,
      @RequestParam(required = false) String state, @RequestParam(required = false) String error,
      HttpServletRequest request) {

    HttpSession session = request.getSession();

    String savedState = (String) session.getAttribute("kakaoState");

    Long stateTime = (Long) session.getAttribute("kakaoStateTime");

    // state 재사용 방지
    session.removeAttribute("kakaoState");
    session.removeAttribute("kakaoStateTime");

    if (savedState == null
        || !savedState.equals(state)
        || stateTime == null
        || System.currentTimeMillis() - stateTime > 300_000) {

      return "redirect:" + "/" + "?error=invalidState";
    }

    // 사용자 로그인 취소 및 오류 처리
    if (error != null) {
      return "redirect:" + "/" + "?error=kakaoError";
    }

    if (code == null || code.isBlank()) {
      return "redirect:" + "/" + "?error=invalidCode";
    }

    // 1. 인가 코드로 Access Token 발급
    KakaoTokenDTO kakaoTokenDTO = kakaoLoginService.getAccessToken(code);

    // 카카오 사용자 정보 조회
    KakaoUserDTO userDto = kakaoLoginService.getUserInfo(kakaoTokenDTO.getAccessToken());

    // 유저 반환 성공 시, 로그인 또는 유저 insert
    kakaoLoginService.insertOrLogin(userDto, request);

    return "blank";
  }

  @GetMapping("/naver/login")
  public String naverLogin(HttpSession session) {

    String state = UUID.randomUUID().toString(); // 난수생성

    session.setAttribute("naverState", state);
    session.setAttribute("naverStateTime", System.currentTimeMillis());

    String url = UriComponentsBuilder
        .fromUriString(naverAuthorizeUrl)
        .queryParam("response_type", "code")
        .queryParam("client_id", naverClientId)
        .queryParam("redirect_uri", naverRedirectUrl)
        .queryParam("state", state)
        .build()
        .encode()
        .toUriString();

    return "redirect:" + url;
  }

  @GetMapping("/naver/callback")
  public String naverCallback(@RequestParam(required = false) String code,
      @RequestParam(required = false) String state,
      @RequestParam(required = false) String error,
      HttpSession session) {

    String savedState = (String) session.getAttribute("naverState");

    Long savedTime = (Long) session.getAttribute("naverStateTime");

    session.removeAttribute("naverState");
    session.removeAttribute("naverStateTime");

    if (savedState == null || !savedState.equals(state) || savedTime == null
        || System.currentTimeMillis() - savedTime > 300000) {
      return "redirect:/?error=invalidState";
    }

    if (error != null || code == null || code.isBlank()) {
      return "redirect:/?error=naver_login_failed";
    }

    // 1. Access Token 발급
    String accessToken = naverLoginService.getAccessToken(code, savedState);

    // 2. 네이버 사용자 정보 조회

    NaverUserDTO.Profile profile = naverLoginService.getUserInfo(accessToken);

    // 3. 기존 회원 조회 및 신규 회원 등록
    // 4. 로그인 세션 생성
    naverLoginService.insertOrLogin(profile, session);

    return "blank";
  }

}
