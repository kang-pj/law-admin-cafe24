<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>관리자 로그인</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }

        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif;
            background: #f1f3f5;
            color: #212529;
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 24px;
            -webkit-font-smoothing: antialiased;
        }

        .login-box {
            width: 100%;
            max-width: 380px;
            background: #fff;
            border: 1px solid #dee2e6;
            border-radius: 8px;
            padding: 40px 32px 32px;
        }

        .login-title {
            font-size: 22px;
            font-weight: 700;
            margin-bottom: 6px;
        }

        .login-desc {
            font-size: 14px;
            color: #6c757d;
            margin-bottom: 28px;
        }

        .error-message {
            font-size: 13px;
            color: #c92a2a;
            background: #fff5f5;
            border: 1px solid #ffc9c9;
            border-radius: 6px;
            padding: 10px 12px;
            margin-bottom: 20px;
        }

        .form-group { margin-bottom: 18px; }

        .form-group label {
            display: block;
            font-size: 13px;
            font-weight: 600;
            color: #495057;
            margin-bottom: 6px;
        }

        .form-group input {
            width: 100%;
            height: 44px;
            padding: 0 12px;
            font-size: 15px;
            color: #212529;
            background: #fff;
            border: 1px solid #ced4da;
            border-radius: 6px;
        }

        .form-group input::placeholder { color: #adb5bd; }

        .form-group input:focus {
            outline: none;
            border-color: #1971c2;
            box-shadow: 0 0 0 3px rgba(25, 113, 194, 0.15);
        }

        .remember-me {
            display: flex;
            align-items: center;
            gap: 8px;
            margin: 4px 0 24px;
            font-size: 14px;
            color: #495057;
        }

        .remember-me input {
            width: 16px;
            height: 16px;
            accent-color: #1971c2;
            cursor: pointer;
        }

        .remember-me label { cursor: pointer; user-select: none; }

        .login-btn {
            width: 100%;
            height: 46px;
            font-size: 15px;
            font-weight: 600;
            color: #fff;
            background: #1971c2;
            border: none;
            border-radius: 6px;
            cursor: pointer;
        }

        .login-btn:hover { background: #1864ab; }
        .login-btn:focus-visible { outline: 3px solid rgba(25, 113, 194, 0.35); outline-offset: 2px; }
    </style>
</head>
<body>
    <main class="login-box">
        <h1 class="login-title">관리자 로그인</h1>
        <p class="login-desc">등록된 관리자 계정으로 로그인하세요.</p>

        <% if (request.getParameter("error") != null) { %>
            <div class="error-message" role="alert">아이디 또는 비밀번호가 올바르지 않습니다.</div>
        <% } %>

        <form action="<%= request.getContextPath() %>/admin/login" method="post" id="loginForm">
            <div class="form-group">
                <label for="id">이메일</label>
                <input type="text" id="id" name="id" required autofocus autocomplete="username" placeholder="admin@example.com">
            </div>

            <div class="form-group">
                <label for="password">비밀번호</label>
                <input type="password" id="password" name="password" required autocomplete="current-password">
            </div>

            <div class="remember-me">
                <input type="checkbox" id="rememberMe" name="rememberMe">
                <label for="rememberMe">아이디 저장</label>
            </div>

            <button type="submit" class="login-btn">로그인</button>
        </form>
    </main>

    <script>
        // 저장된 아이디 불러오기
        window.addEventListener('DOMContentLoaded', function () {
            const savedId = localStorage.getItem('savedAdminId');
            if (savedId && localStorage.getItem('rememberMe') === 'true') {
                document.getElementById('id').value = savedId;
                document.getElementById('rememberMe').checked = true;
                document.getElementById('password').focus();
            }
        });

        // 제출 시 아이디 저장 처리
        document.getElementById('loginForm').addEventListener('submit', function () {
            const id = document.getElementById('id').value;
            if (document.getElementById('rememberMe').checked) {
                localStorage.setItem('savedAdminId', id);
                localStorage.setItem('rememberMe', 'true');
            } else {
                localStorage.removeItem('savedAdminId');
                localStorage.removeItem('rememberMe');
            }
        });
    </script>
</body>
</html>
