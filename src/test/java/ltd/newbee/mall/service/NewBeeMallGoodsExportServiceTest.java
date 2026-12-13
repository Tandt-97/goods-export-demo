package ltd.newbee.mall.service;

import ltd.newbee.mall.controller.vo.GoodsExportVO;
import ltd.newbee.mall.dao.GoodsCategoryMapper;
import ltd.newbee.mall.dao.NewBeeMallGoodsMapper;
import ltd.newbee.mall.entity.NewBeeMallGoods;
import ltd.newbee.mall.service.impl.NewBeeMallGoodsServiceImpl;
import ltd.newbee.mall.util.PageQueryUtil;
import ltd.newbee.mall.util.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 商品导出装配与列表分类名回填的 Service 层单元测试（Mock Mapper，不连数据库）。
 * <p>
 * 覆盖场景：状态 0/1 文案映射、分类名 NULL/缺失落为 "-"、创建时间东八区格式化、
 * 售价 Integer 原值、空结果返回空列表、列表脏数据分类 "-" 回填。
 * <p>
 * 说明：未编写连本地 MySQL 的 Mapper XML 集成测试——T5 将数据库口令改为环境变量注入、
 * 不再保留可用默认口令，自动化测试不得硬连开发库。组合 WHERE 与 count/导出口径一致性
 * 已由 T2 手工验收覆盖（同条件 list 总数、分页条数与导出行数一致，如 13=13；全量 575=575）。
 *
 * @author tianyl
 */
@ExtendWith(MockitoExtension.class)
class NewBeeMallGoodsExportServiceTest {

    @Mock
    private NewBeeMallGoodsMapper goodsMapper;

    @Mock
    private GoodsCategoryMapper goodsCategoryMapper;

    @InjectMocks
    private NewBeeMallGoodsServiceImpl goodsService;

    private Date fixedDate;

    @BeforeEach
    void setUp() {
        // 固定东八区 2020-10-14 10:32:55（对应 epoch 毫秒）
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        try {
            fixedDate = sdf.parse("2020-10-14 10:32:55");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private NewBeeMallGoods buildGoods(Long id, Byte status, String categoryName) {
        NewBeeMallGoods goods = new NewBeeMallGoods();
        goods.setGoodsId(id);
        goods.setGoodsName("测试商品" + id);
        goods.setGoodsCategoryId(47L);
        goods.setSellingPrice(8499);
        goods.setStockNum(2000);
        goods.setGoodsSellStatus(status);
        goods.setCreateTime(fixedDate);
        goods.setCategoryName(categoryName);
        return goods;
    }

    @Test
    @DisplayName("导出装配：状态0=销售中，状态1=已下架，分类名透传，时间格式化，售价原值")
    void testGetGoodsExportListMapping() {
        when(goodsMapper.findNewBeeMallGoodsListForExport(any(Map.class)))
                .thenReturn(Arrays.asList(buildGoods(1L, (byte) 0, "iPhone"),
                        buildGoods(2L, (byte) 1, "华为手机")));

        List<GoodsExportVO> result = goodsService.getGoodsExportList(new HashMap<>());

        assertEquals(2, result.size());
        GoodsExportVO up = result.get(0);
        assertEquals(1L, up.getGoodsId());
        assertEquals("测试商品1", up.getGoodsName());
        assertEquals("iPhone", up.getCategoryName());
        // 售价为 Integer 原值，不做小数格式化
        assertEquals(Integer.valueOf(8499), up.getSellingPrice());
        assertEquals(Integer.valueOf(2000), up.getStockNum());
        assertEquals("销售中", up.getGoodsSellStatus());
        assertEquals("2020-10-14 10:32:55", up.getCreateTime());
        assertEquals("已下架", result.get(1).getGoodsSellStatus());
    }

    @Test
    @DisplayName("脏分类：categoryName 为 NULL 或空串时导出落为 \"-\"，不报错不丢行")
    void testDirtyCategoryNameFallback() {
        when(goodsMapper.findNewBeeMallGoodsListForExport(any(Map.class)))
                .thenReturn(Arrays.asList(buildGoods(1L, (byte) 0, null),
                        buildGoods(2L, (byte) 0, "   ")));

        List<GoodsExportVO> result = goodsService.getGoodsExportList(new HashMap<>());

        assertEquals(2, result.size());
        assertEquals("-", result.get(0).getCategoryName());
        assertEquals("-", result.get(1).getCategoryName());
    }

    @Test
    @DisplayName("空结果集：返回空列表（写出文件仍含表头）")
    void testEmptyResultReturnsEmptyList() {
        when(goodsMapper.findNewBeeMallGoodsListForExport(any(Map.class)))
                .thenReturn(new ArrayList<>());

        List<GoodsExportVO> result = goodsService.getGoodsExportList(new HashMap<>());

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("创建时间为 null 时导出为空文本而非空指针")
    void testNullCreateTime() {
        NewBeeMallGoods goods = buildGoods(1L, (byte) 0, "iPhone");
        goods.setCreateTime(null);
        when(goodsMapper.findNewBeeMallGoodsListForExport(any(Map.class)))
                .thenReturn(Collections.singletonList(goods));

        List<GoodsExportVO> result = goodsService.getGoodsExportList(new HashMap<>());

        assertEquals("", result.get(0).getCreateTime());
    }

    @Test
    @DisplayName("列表分页：脏分类（SQL 关联为 NULL）回填 \"-\"，正常分类名保留")
    void testPageListCategoryNameFallback() {
        NewBeeMallGoods dirty = buildGoods(1L, (byte) 0, null);
        NewBeeMallGoods clean = buildGoods(2L, (byte) 0, "iPhone");
        Map<String, Object> params = new HashMap<>();
        params.put("page", "1");
        params.put("limit", "20");
        PageQueryUtil pageUtil = new PageQueryUtil(params);
        when(goodsMapper.findNewBeeMallGoodsList(pageUtil)).thenReturn(Arrays.asList(dirty, clean));
        when(goodsMapper.getTotalNewBeeMallGoods(pageUtil)).thenReturn(2);

        PageResult pageResult = goodsService.getNewBeeMallGoodsPage(pageUtil);

        @SuppressWarnings("unchecked")
        List<NewBeeMallGoods> list = (List<NewBeeMallGoods>) pageResult.getList();
        assertEquals(2, list.size());
        assertEquals("-", list.get(0).getCategoryName());
        assertEquals("iPhone", list.get(1).getCategoryName());
        // 空列表场景不报错
        when(goodsMapper.findNewBeeMallGoodsList(any())).thenReturn(null);
        when(goodsMapper.getTotalNewBeeMallGoods(any())).thenReturn(0);
        assertNull(goodsService.getNewBeeMallGoodsPage(pageUtil).getList());
    }
}
