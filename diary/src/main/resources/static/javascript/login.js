//로그인
function login(loginId, password) {
  if (loginId == null || loginId.trim() == "") {
    Swal.fire({
      title: "로그인 실패",
      text: "아이디를 입력해주세요.",
      icon: "error",
    });
    return;
  }

  if (password == null || password.trim() == "") {
    Swal.fire({
      title: "로그인 실패",
      text: "비밀번호를 입력해주세요.",
      icon: "error",
    });
    return;
  }

  axios
    .post("/user/login", {
      loginId: loginId,
      password: password,
    })
    .then(function (response) {
      console.log(response);
      // alert("로그인 완료");
      if (response.status === 200) {
        Swal.fire({
          title: "로그인 완료",
          text: "다이어리 페이지로 이동합니다.",
          icon: "success",
        });

        setTimeout(function () {
          window.location.href = "/goHome";
        }, 1500);
      }
    })
    .catch(function (error) {
      console.log(error);
      Swal.fire({
        title: "로그인 실패",
        text: "다시 시도해주세요.",
        icon: "error",
      });
    });
  return null;
}

// 로그인 아이디 쿠키 세팅
function setCookie(cookieName, value, days) {
  let today = new Date();
  today.setDate(today.getDate() + days * 24 * 60 * 60 * 1000); //만료값 지정
  document.cookie = `${cookieName}=${value}; expires=${today.toUTCString()}`;
}

// 로그인 아이디 쿠키 제거
function deleteCookie(cookieName) {
  let expireDate = new Date();
  expireDate.setDate(expireDate.getDate() - 1); //// 어제 날짜를 쿠키 소멸 날짜로 지정
  document.cookie = `${cookieName}=; expires=${expireDate.toUTCString()}`;
}

//로그인 아이디 쿠키 가져오기
function getCookie(cookieName) {
  let value = document.cookie.split(";");
  for (let i = 0; i < value.length; i++) {
    let cookie = value[i].trim();
    if (cookie.split("=")[0] === cookieName) {
      return cookie.split("=")[1];
    }
  }
  return null;
}

function demoUserLogin() {
  window
    .fetch("/user/demoUserLogin", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
    })
    .then(function (response) {
      return response.json();
    })
    .then(function (result) {
      console.log("result", result);
      if (result.code === 200) {
        swal.fire({
          title: "데모 유저 로그인 완료",
          text: "다이어리 페이지로 이동합니다.",
          icon: "success",
        });
        setTimeout(function () {
          window.location.href = "/goHome";
        }, 1500);
      } else {
        swal.fire({
          title: "데모 유저 로그인 실패",
          text: "다시 시도해주세요.",
          icon: "error",
        });
      }
    })
    .catch(function (error) {
      swal.fire({
        title: "데모 유저 로그인 실패",
        text: "다시 시도해주세요.",
        icon: "error",
      });
    });
}

function demoAdminLogin() {
  window
    .fetch("/user/demoAdminLogin", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
    })
    .then(function (response) {
      return response.json();
    })
    .then(function (result) {
      console.log("result", result);
      if (result.code === 200) {
        swal.fire({
          title: "데모 관리자 로그인 완료",
          text: "사용자 관리 페이지로 이동합니다.",
          icon: "success",
        });
        setTimeout(function () {
          window.location.href = "/goHome";
        }, 1500);
      } else {
        swal.fire({
          title: "데모 관리자 로그인 실패",
          text: "다시 시도해주세요.",
          icon: "error",
        });
      }
    })
    .catch(function (error) {
      cwal.fire({
        title: "데모 관리자 로그인 실패",
        text: "다시 시도해주세요.",
        icon: "error",
      });
    });
}

document.addEventListener("DOMContentLoaded", function () {
  let loginBtn = document.getElementById("loginBtn");
  let loginId = document.getElementById("loginId");
  let password = document.getElementById("password");
  let userBtn = document.getElementById("userBtn");
  let adminBtn = document.getElementById("adminBtn");
  let rememberIdCheckbox = document.getElementById("rememberId");

  //로그인 아이디 쿠키 가져오기
  loginId.value = getCookie("loginId");

  // 로그인 아이디 쿠키가 존재하면 체크박스 체크
  getCookie("loginId") != null
    ? (rememberIdCheckbox.checked = true)
    : (rememberIdCheckbox.checked = false);

  loginBtn.addEventListener("click", function () {
    login(loginId.value, password.value);
  });

  userBtn.addEventListener("click", function (e) {
    e.preventDefault();
    demoUserLogin();
  });

  adminBtn.addEventListener("click", function (e) {
    e.preventDefault();
    demoAdminLogin();
  });

  // 로그인 아이디 쿠키 세팅 / 해제
  rememberIdCheckbox.addEventListener("change", function (e) {
    e.preventDefault();
    if (rememberIdCheckbox.checked) {
      setCookie("loginId", loginId.value, 7);
    } else {
      deleteCookie("loginId");
    }
  });
});
