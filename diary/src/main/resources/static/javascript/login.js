//로그인
function login(loginId, password) {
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
      if(result.code === 200) {
        swal.fire({
        title: "데모 유저 로그인 완료",
        text: "다이어리 페이지로 이동합니다.",
        icon: "success",
      });
      setTimeout(function () {
        window.location.href = "/goHome";
      }, 1500);
      }else{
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
        if(result.code === 200) {
        swal.fire({
        title: "데모 관리자 로그인 완료",
        text: "사용자 관리 페이지로 이동합니다.",
        icon: "success",
      });
      setTimeout(function () {
        window.location.href = "/goHome";
      }, 1500);
      }else{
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
});
