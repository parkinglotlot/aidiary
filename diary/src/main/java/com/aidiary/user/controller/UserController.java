package com.aidiary.user.controller;

import com.aidiary.user.dto.CustomException;
import com.aidiary.user.dto.CustomResponseEntity;
import com.aidiary.user.dto.MemberShipDTO;

import com.aidiary.user.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;


import lombok.AllArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;


@AllArgsConstructor
@Controller
@RequestMapping("/user")
public class UserController {

  private final UserService userService;
  private final Logger log = LoggerFactory.getLogger(UserController.class);


  //메일 보내기
  private final JavaMailSender javamailSender;

  // 로그인 시
  @PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<CustomResponseEntity> loginUser(@RequestBody Map<String,String> loginForm , HttpServletRequest request){

    String loginId = loginForm.get("loginId");
    String passWord = loginForm.get("password");
    log.info("loginId:{}",loginId);
    //로그인 검사
    boolean isLogin = false;

    try {
      MemberShipDTO member = userService.userByLoginIdAndPassword(loginId,passWord);
      isLogin = member != null;
      HttpStatus status = isLogin ? HttpStatus.OK : HttpStatus.UNAUTHORIZED;

      String message = isLogin ? "Success" : "Fail";


      if(isLogin){
        userService.loginSession(request,member);
      }
      return ResponseEntity.status(status).body(new CustomResponseEntity(message,status.value(),member,status));

    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(),status.value(),null,status);
      return ResponseEntity.status(status).body(customResponseEntity);
    }




  }

  //회원가입 검증 및 성공 시 user insert
  @PostMapping(value = "/valMembership", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<CustomResponseEntity> valMembership(@RequestBody MemberShipDTO member,HttpSession session){

    ResponseEntity<CustomResponseEntity> returnResponse = userService.verifyIdentification(member,session);

    //회원가입 성공 시 member insert
    if (returnResponse.getStatusCode() == HttpStatus.OK) {
      boolean insertUser = false; // 유저 insert
      try {
        insertUser = userService.insertMember(member);
      } catch (Exception e) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        CustomResponseEntity customResponseEntity = new CustomResponseEntity(e.getMessage(),status.value(),null,status);
        throw new CustomException(customResponseEntity,status);
      }

      //유저 insert 실패시 진행할 것
      HttpStatus badStatus = HttpStatus.INTERNAL_SERVER_ERROR;

      if(insertUser) return returnResponse;
      else return ResponseEntity.status(badStatus).body(new CustomResponseEntity(badStatus.getReasonPhrase(),badStatus.value(),null,badStatus));
    }

    //유저 insert 없이 응답만 반환
    return userService.verifyIdentification(member,session);

  }

  //로그아웃
  @PostMapping(value = "/logOut")
  public ResponseEntity<CustomResponseEntity> logoutMember(HttpServletRequest request){
    HttpSession session = request.getSession();

    try {
      String loginId = (String)session.getAttribute("loginId");
      session.invalidate();
      HttpStatus statusOK = HttpStatus.OK;
      return new ResponseEntity<>(new CustomResponseEntity(statusOK.getReasonPhrase(),statusOK.hashCode(),loginId,statusOK),statusOK);
    } catch (Exception e) {
      HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
      throw new CustomException(new CustomResponseEntity(status.getReasonPhrase(),status.hashCode(),null,status),status);
    }

    // (관리자)사용자 목록 가져오기

  }


      // 데모 유저(사용자) 로그인
    @PostMapping (value =  "/demoUserLogin")
    public ResponseEntity<CustomResponseEntity> demoUserLogin(HttpServletRequest request){
      MemberShipDTO member = new MemberShipDTO().builder()
          .loginId("demoUser111")
          .role("USER")
          .fullName("데모 유저")
          .defaultUrl("/diary/goHome")
          .build();

         
          try{
            userService.loginSession(request,member);
          }catch(Exception e){
             HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
             CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(),status.value(),null,status);
            return ResponseEntity.status(status).body(customResponseEntity);
          }
      
      return ResponseEntity.ok(new CustomResponseEntity("데모 유저 로그인 성공", 200, member, HttpStatus.OK));
    }

        // 데모 관리자 로그인
    @PostMapping (value =  "/demoAdminLogin")
    public ResponseEntity<CustomResponseEntity> demoAdminLogin(HttpServletRequest request){
      MemberShipDTO member = new MemberShipDTO().builder()
          .loginId("demoAdmin111")
          .role("ADMIN")
          .defaultUrl("/userAuth/userAuthAdmin")
          .fullName("데모 관리자")
          .build();

       

          try{
            userService.loginSession(request,member); 
          }catch(Exception e){
             HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
             CustomResponseEntity customResponseEntity = new CustomResponseEntity(status.getReasonPhrase(),status.value(),null,status);
            return ResponseEntity.status(status).body(customResponseEntity);
          }
      
      return ResponseEntity.ok(new CustomResponseEntity("데모 관리자 로그인 성공", 200, member, HttpStatus.OK));
    }



}
