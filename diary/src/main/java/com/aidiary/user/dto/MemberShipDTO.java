package com.aidiary.user.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Setter 
public class MemberShipDTO {

  private int id;
  private int ser;
  private String loginId;
  private String password;
  private String verifyPassword;
  private String email;
  private String phone;
  private LocalDate birthday;
  private String fullName;
  private String role;
  private String state;
  private String management;

  private String defaultUrl;


}
