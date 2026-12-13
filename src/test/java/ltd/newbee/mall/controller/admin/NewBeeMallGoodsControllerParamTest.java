package ltd.newbee.mall.controller.admin;

import ltd.newbee.mall.service.NewBeeMallCategoryService;
import ltd.newbee.mall.service.NewBeeMallGoodsService;
import ltd.newbee.mall.util.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品列表/导出接口的筛选参数校验测试（Mock Service，不启动 Spring 容器、不连数据库）。
 * <p>
 * 覆盖场景：goodsSellStatus 仅接受空/0/1，9 返回参数错误；
 * goodsCategoryId 非数字返回参数错误；空/0/1 正常放行。
 *
 * @author tianyl
 */
@ExtendWith(MockitoExtension.class)
class NewBeeMallGoodsControllerParamTest {

    @Mock
    private NewBeeMallGoodsService newBeeMallGoodsService;

    @Mock
    private NewBeeMallCategoryService newBeeMallCategoryService;

    @InjectMocks
    private NewBeeMallGoodsController controller;

    private Map<String, Object> baseParams;

    @BeforeEach
    void setUp() {
        baseParams = new HashMap<>();
        baseParams.put("page", "1");
        baseParams.put("limit", "20");
    }

    @Test
    @DisplayName("list：goodsSellStatus=9 返回参数错误，且不调用 Service")
    void testListInvalidStatus() {
        baseParams.put("goodsSellStatus", "9");
        Result result = controller.list(baseParams);
        assertEquals(500, result.getResultCode());
        assertEquals("参数异常！", result.getMessage());
        verify(newBeeMallGoodsService, never()).getNewBeeMallGoodsPage(any());
    }

    @Test
    @DisplayName("list：goodsCategoryId 非数字返回参数错误")
    void testListInvalidCategoryId() {
        baseParams.put("goodsCategoryId", "abc");
        Result result = controller.list(baseParams);
        assertEquals(500, result.getResultCode());
        verify(newBeeMallGoodsService, never()).getNewBeeMallGoodsPage(any());
    }

    @Test
    @DisplayName("list：缺分页参数返回参数错误")
    void testListMissingPage() {
        Map<String, Object> params = new HashMap<>();
        Result result = controller.list(params);
        assertEquals(500, result.getResultCode());
    }

    @Test
    @DisplayName("list：状态空/0/1、合法三级分类 id 均放行")
    void testListValidParamsPass() {
        when(newBeeMallGoodsService.getNewBeeMallGoodsPage(any())).thenReturn(null);

        // 空：不过滤
        controller.list(new HashMap<>(baseParams));
        // 0：销售中
        Map<String, Object> p0 = new HashMap<>(baseParams);
        p0.put("goodsSellStatus", "0");
        controller.list(p0);
        // 1：已下架 + 合法分类 id
        Map<String, Object> p1 = new HashMap<>(baseParams);
        p1.put("goodsSellStatus", "1");
        p1.put("goodsCategoryId", "47");
        controller.list(p1);

        verify(newBeeMallGoodsService, org.mockito.Mockito.times(3)).getNewBeeMallGoodsPage(any());
    }

    @Test
    @DisplayName("export：goodsSellStatus=9 时返回 JSON 参数错误而非文件流")
    void testExportInvalidStatus() throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("goodsSellStatus", "9");
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.export(params, response);

        assertTrue(response.getContentType().contains("application/json"));
        assertTrue(response.getContentAsString().contains("参数异常"));
        verify(newBeeMallGoodsService, never()).getGoodsExportList(any());
    }

    @Test
    @DisplayName("export：goodsCategoryId 非数字时返回 JSON 参数错误")
    void testExportInvalidCategoryId() throws Exception {
        Map<String, Object> params = new HashMap<>();
        params.put("goodsCategoryId", "xyz");
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.export(params, response);

        assertTrue(response.getContentType().contains("application/json"));
        assertTrue(response.getContentAsString().contains("参数异常"));
        verify(newBeeMallGoodsService, never()).getGoodsExportList(any());
    }
}
