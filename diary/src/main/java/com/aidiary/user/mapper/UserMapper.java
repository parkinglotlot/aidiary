package com.aidiary.user.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.aidiary.diary.dto.PageRequestDTO;
import com.aidiary.diary.dto.PageResponseDTO;
import com.aidiary.diary.dto.Pagination;

import com.aidiary.user.dto.MemberShipDTO;
import com.aidiary.user.jpa.SocialAccount;

@Mapper
public interface UserMapper {

    // 총 회원수를 조회
    @Select("select \n"
            + "count(id) \n "
            + "from user "
            + " where 1=1 "
            + " and (#{pageRequestDTO.filter} is null or trim(#{pageRequestDTO.filter}) = '' "
            + " or login_id like concat('%', #{pageRequestDTO.filter}, '%') "
            + " or full_name like concat('%', #{pageRequestDTO.filter}, '%') "
            + " or email like concat('%', #{pageRequestDTO.filter}, '%') )"
            + " and (#{pageRequestDTO.filter2} is null or trim(#{pageRequestDTO.filter2}) = '' or state = #{pageRequestDTO.filter2} )  ")
    int totalUserCount(@Param("pageRequestDTO") PageRequestDTO pageRequestDTO);

    // 회원을 조회 (페이지네이션 적용)
    @Select("select \n"
            + "id\n "
            + ", row_number()over(order by id) as ser\n "
            + ", login_id as loginId\n "
            + ", full_name as fullName\n "
            + ", phone\n "
            + ", email\n "
            + ", birthday\n "
            + ", state\n "
            + ", 'Management' as management \n "
            + ", role \n "
            + "from user "
            + " where 1=1 "
            + " and (#{pageRequestDTO.filter} is null or trim(#{pageRequestDTO.filter}) = '' "
            + " or login_id like concat('%', #{pageRequestDTO.filter}, '%') "
            + " or full_name like concat('%', #{pageRequestDTO.filter}, '%') "
            + " or email like concat('%', #{pageRequestDTO.filter}, '%') )"
            + " and (#{pageRequestDTO.filter2} is null or trim(#{pageRequestDTO.filter2}) = '' or state = #{pageRequestDTO.filter2} ) "
            + " order by id "
            + " limit #{pageRequestDTO.pageSize} offset #{pageRequestDTO.offset} ")
    List<MemberShipDTO> selectUserList(@Param("pageRequestDTO") PageRequestDTO pageRequestDTO);

    // 로그인 아이디로 회원 조회
    @Select("select"
            + " id\n "
            + ", role\n "
            + ", state\n "
            + ", birthday\n "
            + ", full_name as fullName\n "
            + ", login_id as loginId\n "
            + ", email\n "
            + " from user where login_id = #{loginId}\n "
            + " and state = 'ACTIVE'\n"
            + " limit 1")
    MemberShipDTO selectUserByLoginId(@Param("loginId") String loginId);

    // 관리자가 회원 상태 업데이트
    @Update("update user set state = #{membershipDTO.state} where id = #{membershipDTO.id}")
    int updateUserState(@Param("membershipDTO") MemberShipDTO membershipDTO);

    // (회원가입 시) 이메일 중복 검사
    @Select("select count(*) from user u where exists (select 1 from user u1  where u1.id = u.id and u1.email = #{email} and u1.state = 'ACTIVE') ")
    int checkEmailDuplicate(@Param("email") String email);

    // 이메일로 로그인 유저 조회
    @Select("select id, role, state, birthday, full_name as fullName, phone, login_id as loginId, email from user u where exists (select 1 from user u1  where u1.id = u.id and u1.email = #{email} and u1.state = 'ACTIVE') limit 1")
    MemberShipDTO selectUserByEmail(@Param("email") String email);

    // 프로바이더와 아이디로 sicial account 찾기
    @Select("select id, provider, provider_id, user_id from social_account where provider = #{provider} and user_id = #{id}")
    SocialAccount selectSocialAccount(@Param("provider") String provider, @Param("id") long id);

    // 프로바이더와 프로바이더 아이디로 sicial account 찾기
    @Select("select id, provider, provider_id, user_id from social_account where provider = #{provider} and provider_id = #{providerId}")
    SocialAccount selectSocialAccountByProviderId(@Param("provider") String provider,
            @Param("providerId") String providerId);
}
