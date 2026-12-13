package ltd.newbee.mall.controller.admin;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 验证码开关的回归测试：admin.captcha.enabled=false 时（dev 环境）不带验证码也能登录，
 * 且登录页不再渲染验证码输入框；用于页面自动化回归，生产默认仍为 true。
 *
 * @author tianyl
 */
@SpringBootTest(properties = "admin.captcha.enabled=false")
@AutoConfigureMockMvc
class AdminLoginCaptchaSwitchTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("关闭验证码后：登录页不出验证码图，且不带 verifyCode 也能登录")
    void loginWithoutCaptcha() throws Exception {
        MvcResult page = mockMvc.perform(get("/admin/login")).andExpect(status().isOk()).andReturn();
        String html = page.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("验证码校验已关闭"), "登录页未提示验证码已关闭");
        assertTrue(!html.contains("/common/kaptcha"), "登录页仍然渲染了验证码图片");

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/admin/login").session(session)
                        .param("userName", "admin")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/index"));

        mockMvc.perform(get("/admin/goods/list").servletPath("/admin/goods/list").session(session)
                        .param("page", "1").param("limit", "5"))
                .andExpect(status().isOk());
    }
}