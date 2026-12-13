package ltd.newbee.mall.controller.admin;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.ShearCaptcha;
import com.alibaba.excel.EasyExcel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 商品列表筛选 + Excel 导出 的接口级集成测试（真实 Controller → Service → MyBatis → MySQL）。
 * <p>
 * 设计要点：真实登录要过人机验证码，无法脚本化识读；这里在测试会话里预置一个由测试自己生成的
 * {@link ShearCaptcha}，再拿它自己的 {@code getCode()} 去登录。走的是与浏览器完全相同的
 * {@code POST /admin/login} 链路，只是把验证码换成可控值，不修改任何业务代码。
 * <p>
 * 前置条件：本机 MySQL 3306 已启动且存在 newbee_mall_db；运行需设置环境变量 MYSQL_PASSWORD=root123。
 *
 * @author tianyl
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminGoodsExportApiTest {

    private static final Pattern TOTAL = Pattern.compile("\"totalCount\":(\\d+)");
    private static final Pattern CATEGORY = Pattern.compile("\"goodsCategoryId\":(\\d+)");

    @Autowired
    private MockMvc mockMvc;

    /** 用可控验证码走真实登录，返回已登录会话 */
    private MockHttpSession login() throws Exception {
        ShearCaptcha captcha = CaptchaUtil.createShearCaptcha(150, 30, 4, 2);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("verifyCode", captcha);
        mockMvc.perform(post("/admin/login").session(session)
                        .param("userName", "admin")
                        .param("password", "123456")
                        .param("verifyCode", captcha.getCode()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/index"));
        return session;
    }

    private String list(MockHttpSession session, String... kv) throws Exception {
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req =
                get("/admin/goods/list").session(session).param("page", "1").param("limit", "10");
        for (int i = 0; i + 1 < kv.length; i += 2) {
            req = req.param(kv[i], kv[i + 1]);
        }
        MvcResult r = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private int totalOf(String json) {
        Matcher m = TOTAL.matcher(json);
        assertTrue(m.find(), "列表响应缺少 totalCount：" + json.substring(0, Math.min(200, json.length())));
        return Integer.parseInt(m.group(1));
    }

    private int firstCategoryIdOf(String json) {
        Matcher m = CATEGORY.matcher(json);
        assertTrue(m.find(), "列表响应缺少 goodsCategoryId");
        return Integer.parseInt(m.group(1));
    }

    private List<Map<Integer, String>> exportRows(MockHttpSession session, String... kv) throws Exception {
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req =
                get("/admin/goods/export").session(session);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            req = req.param(kv[i], kv[i + 1]);
        }
        MvcResult r = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        byte[] bytes = r.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 1000, "导出文件过小：" + bytes.length + " 字节");
        String disposition = r.getResponse().getHeader("Content-Disposition");
        assertNotNull(disposition);
        assertTrue(disposition.contains(".xlsx"), "Content-Disposition 不是 xlsx：" + disposition);
        return EasyExcel.read(new ByteArrayInputStream(bytes)).sheet().headRowNumber(0).doReadSync();
    }

    @Test
    @DisplayName("未登录访问列表被重定向到登录页")
    void listRequiresLogin() throws Exception {
        // MockMvc 下 request.getServletPath() 为空，拦截器判定会失效，这里显式补上 servletPath
        mockMvc.perform(get("/admin/goods/list").servletPath("/admin/goods/list")
                        .param("page", "1").param("limit", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
    }

    @Test
    @DisplayName("登录 → 列表 → 状态筛选 → 分类筛选 → 导出，行数与列表口径一致")
    void listFilterAndExport() throws Exception {
        MockHttpSession session = login();

        String all = list(session);
        int allTotal = totalOf(all);
        int categoryId = firstCategoryIdOf(all);
        assertTrue(allTotal > 0, "商品总数为 0，数据库未导入");

        int upTotal = totalOf(list(session, "goodsSellStatus", "0"));
        int downTotal = totalOf(list(session, "goodsSellStatus", "1"));
        assertEquals(allTotal, upTotal + downTotal, "上架+下架 应等于全量");

        int catTotal = totalOf(list(session, "goodsCategoryId", String.valueOf(categoryId)));
        assertTrue(catTotal > 0 && catTotal < allTotal, "分类筛选未生效：catTotal=" + catTotal);

        int comboTotal = totalOf(list(session, "goodsSellStatus", "1",
                "goodsCategoryId", String.valueOf(categoryId)));
        assertTrue(comboTotal <= catTotal, "组合筛选结果不应大于单条件");

        // 导出：表头 7 列固定顺序
        List<Map<Integer, String>> downRows = exportRows(session, "goodsSellStatus", "1");
        assertEquals(7, downRows.get(0).size(), "导出行不是 7 列");
        assertEquals("商品编号", downRows.get(0).get(0));
        assertEquals("名称", downRows.get(0).get(1));
        assertEquals("分类", downRows.get(0).get(2));
        assertEquals("售价", downRows.get(0).get(3));
        assertEquals("库存", downRows.get(0).get(4));
        assertEquals("上架状态", downRows.get(0).get(5));
        assertEquals("创建时间", downRows.get(0).get(6));
        assertEquals(downTotal, downRows.size() - 1, "已下架导出行数与列表 totalCount 不一致");
        for (int i = 1; i < downRows.size(); i++) {
            assertEquals("已下架", downRows.get(i).get(5), "第 " + i + " 行状态列错误");
        }

        // 导出：分类筛选 + 组合筛选 口径
        List<Map<Integer, String>> catRows = exportRows(session, "goodsCategoryId", String.valueOf(categoryId));
        assertEquals(catTotal, catRows.size() - 1, "分类筛选导出行数与列表不一致");
        for (int i = 1; i < catRows.size(); i++) {
            String catName = catRows.get(i).get(2);
            assertTrue(catName != null && !catName.trim().isEmpty() && !"-".equals(catName),
                    "第 " + i + " 行分类为空");
        }

        List<Map<Integer, String>> comboRows = exportRows(session, "goodsSellStatus", "1",
                "goodsCategoryId", String.valueOf(categoryId));
        assertEquals(comboTotal, comboRows.size() - 1, "组合筛选导出行数与列表不一致");
    }

    @Test
    @DisplayName("默认开启验证码：不带 verifyCode 登录被拒")
    void loginRequiresCaptchaByDefault() throws Exception {
        MockHttpSession session = new MockHttpSession();
        MvcResult r = mockMvc.perform(post("/admin/login").session(session)
                        .param("userName", "admin").param("password", "123456"))
                .andExpect(status().isOk()).andReturn();
        String html = r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("验证码不能为空"), "默认配置下未拦截空验证码");
    }

    @Test
    @DisplayName("列表页渲染出筛选控件与导出按钮，前端脚本指向导出接口")
    void goodsPageRendersFilterAndExport() throws Exception {
        MockHttpSession session = login();
        MvcResult page = mockMvc.perform(get("/admin/goods").servletPath("/admin/goods").session(session))
                .andExpect(status().isOk()).andReturn();
        String html = page.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("id=\"goodsSellStatus\""), "页面缺少上架状态下拉框");
        assertTrue(html.contains("id=\"levelThree\""), "页面缺少三级分类下拉框");
        assertTrue(html.contains("exportGoods()"), "页面缺少导出按钮绑定");
        assertTrue(html.contains("导出 Excel"), "页面缺少导出按钮文案");

        MvcResult js = mockMvc.perform(get("/admin/dist/js/newbee_mall_goods.js").session(session))
                .andExpect(status().isOk()).andReturn();
        String script = js.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(script.contains("/admin/goods/export"), "前端脚本未指向导出接口");
        assertTrue(script.contains("goodsSellStatus"), "前端脚本未带状态筛选参数");
    }

    @Test
    @DisplayName("非法筛选参数返回参数异常而不是导出文件")
    void invalidStatusRejected() throws Exception {
        MockHttpSession session = login();
        MvcResult r = mockMvc.perform(get("/admin/goods/export").session(session)
                        .param("goodsSellStatus", "9"))
                .andExpect(status().isOk()).andReturn();
        String body = r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(body.contains("参数异常"), "非法状态未拦截：" + body);
    }
}