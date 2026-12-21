package com.barezen.lab.web.servlet;

import com.barezen.lab.exception.ServiceException;
import com.barezen.lab.service.AuthService;
import com.barezen.lab.web.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** 登录：GET 显示登录页，POST 校验并写入 HttpSession */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 被登录过滤器拦截后会把原地址放在 back 参数上，回填到登录表单供登录成功后跳回
        request.setAttribute("back", WebUtil.safeBack(request, request.getParameter("back"), ""));
        request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String back = request.getParameter("back");
        try {
            com.barezen.lab.entity.User user =
                    authService.login(request.getParameter("username"), request.getParameter("password"));
            HttpSession session = request.getSession(true);
            session.setAttribute("user", user);
            // 会话固定防护：换发 Session ID
            request.changeSessionId();
            // back 必须是站内路径，避免被构造为跳转到外部站点
            String target = WebUtil.safeBack(request, back, "/equipment");
            response.sendRedirect(request.getContextPath() + target);
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("back", back);
            request.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(request, response);
        }
    }
}
